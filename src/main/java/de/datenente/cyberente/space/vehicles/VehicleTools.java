/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.vehicles;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Everything one vehicle can do, and how its driver does it: with keys and the hotbar on Java, with the places of the hotbar
 * on Bedrock ({@link VehicleSlot}), with the menu and with {@code /vehicle}. The horn is always there. On the region of the
 * vehicle.
 */
final class VehicleTools {

    /** Who keeps the button down while getting in does not use a tool with it (ticks). */
    static final int BOARDING_PAUSE = 10;

    /** So long the line above the hotbar shows the tools (ticks). */
    static final int SHOW_TICKS = 60;

    private static final int HOTBAR = 9;

    private final Vehicle vehicle;
    private final VehicleServices services;
    private final Horn horn;
    private final VehicleControls controls;
    /** Sorted by their places on Bedrock. */
    private final List<VehicleTool> tools;

    private int chosen;
    /** Who has the tools, and the slot they had before. */
    private @Nullable UUID driver;

    private int ownSlot;
    /** When the driver got in, and when they last took another tool. */
    private int since;

    private int changed;

    /**
     * @param tune what the horn sounds like if this player presses it
     * @param controls gets the horn, which every vehicle has, and says where everything is
     */
    VehicleTools(
            Vehicle vehicle,
            VehicleServices services,
            Function<Player, HornTune> tune,
            Function<VehicleTool, VehicleControls> controls) {
        this.vehicle = vehicle;
        this.services = services;
        this.horn = new Horn(services.hornSpeaker());
        VehicleTool hornTool = VehicleTool.of(VehicleAction.HORN, player -> this.horn.press(tune.apply(player)));
        this.controls = controls.apply(hornTool);
        Set<VehicleTool> all = new LinkedHashSet<>(this.controls.hotbar());
        all.addAll(this.controls.keys().values());
        all.add(hornTool);
        this.tools = all.stream()
                .sorted(Comparator.comparing(tool -> tool.action().slot()))
                .toList();
    }

    /** Every tick in which the horn can sound. */
    void tick() {
        this.horn.tick(this.vehicle.seat());
    }

    // region What there is
    private List<VehicleTool> present() {
        return this.tools.stream().filter(tool -> tool.isOn().getAsBoolean()).toList();
    }

    private List<VehicleTool> hotbar() {
        return this.controls.hotbar().stream()
                .filter(tool -> tool.isOn().getAsBoolean())
                .toList();
    }

    private boolean takesHotbar() {
        return !this.controls.hotbar().isEmpty();
    }

    /** The tool in the hand. Fewer than before if one was switched off. */
    private VehicleTool chosenTool() {
        List<VehicleTool> hotbar = hotbar();
        return hotbar.get(Math.min(this.chosen, hotbar.size() - 1));
    }

    /** The tools with a place on Bedrock: players there have the jump key, but no others. */
    private List<VehicleTool> placed() {
        VehicleTool onJump = this.controls.keys().get(VehicleKey.JUMP);
        return present().stream().filter(tool -> tool != onJump).toList();
    }

    /** What the driver can do now. */
    List<VehicleTool> usable() {
        return present().stream()
                .filter(tool -> this.vehicle.canUse(tool.action()))
                .toList();
    }

    /** @param word of {@code /vehicle} */
    Optional<VehicleTool> find(String word) {
        return present().stream()
                .filter(tool -> tool.action().word().equals(word))
                .findFirst();
    }

    private Set<String> words() {
        return present().stream().map(tool -> tool.action().word()).collect(Collectors.toSet());
    }
    // endregion

    // region Choosing
    /**
     * The mouse wheel goes round within the tools; other slots change nothing.
     *
     * @param before the tool so far
     * @param slot where the driver went
     * @param count how many tools there are
     */
    static int choose(int before, int slot, int count) {
        if (slot < count) return slot;
        if (before == count - 1 && slot == count) return 0;
        if (before == 0 && slot == HOTBAR - 1) return count - 1;
        return before;
    }

    /**
     * The driver goes to another slot: with the mouse wheel, a number key or a tap on Bedrock.
     *
     * @param before where they were
     * @return the slot where they are now
     */
    int turn(Player player, int before, int slot) {
        if (isBedrock(player)) return tap(player, before, slot);
        if (!takesHotbar()) return slot;
        List<VehicleTool> hotbar = hotbar();
        VehicleTool old = chosenTool();
        this.chosen = choose(hotbar.indexOf(old), slot, hotbar.size());
        if (chosenTool() != old) {
            old.putAway().run();
            player.playSound(player, Sound.UI_BUTTON_CLICK, 0.3f, 1.8f);
        }
        show(player);
        return this.chosen;
    }

    /** A place without a tool stays a slot like any other, if the driver keeps their hotbar. */
    private int tap(Player player, int before, int slot) {
        VehicleSlot place = VehicleSlot.of(slot);
        Optional<VehicleTool> tool =
                placed().stream().filter(each -> each.action().slot() == place).findFirst();
        tool.filter(each -> !hasJustGotIn() && this.vehicle.canUse(each.action()))
                .ifPresent(each -> useOnce(player, each));
        if (takesHotbar()) return VehicleSlot.REST.ordinal();
        return tool.isPresent() ? before : slot;
    }

    private boolean isBedrock(Player player) {
        return this.services.viewers().isBedrock(player);
    }

    private boolean hasJustGotIn() {
        return this.vehicle.ticks() - this.since < BOARDING_PAUSE;
    }
    // endregion

    // region Using
    /** @return whether this input belongs to the vehicle; if not, it does what it always does */
    boolean press(Player player, VehicleKey key) {
        boolean byHotbar = key == VehicleKey.RIGHT_CLICK && takesHotbar();
        VehicleTool tool = byHotbar ? chosenTool() : this.controls.keys().get(key);
        if (tool == null || !tool.isOn().getAsBoolean()) return false;
        // A Bedrock driver has no tool in the hand
        boolean waits = byHotbar && (hasJustGotIn() || isBedrock(player));
        if (!waits && this.vehicle.canUse(tool.action())) tool.click().accept(player);
        return true;
    }

    /** @param tool one of {@link #usable} */
    void useOnce(Player player, VehicleTool tool) {
        tool.once().accept(player);
        if (takesHotbar()) show(player);
    }
    // endregion

    // region Driver
    /** The driver has just got in. */
    void take(Player player) {
        this.driver = player.getUniqueId();
        this.since = this.vehicle.ticks();
        this.services.words().got(player, words());
        if (!takesHotbar()) return;
        this.ownSlot = player.getInventory().getHeldItemSlot();
        this.chosen = 0;
        player.getInventory().setHeldItemSlot(0);
        show(player);
    }

    /** Somebody got out: the driver has their own slot again. */
    void letGo(Player player) {
        if (!player.getUniqueId().equals(this.driver)) return;
        this.driver = null;
        this.services.words().lost(player);
        if (!takesHotbar()) return;
        chosenTool().putAway().run();
        player.getInventory().setHeldItemSlot(this.ownSlot);
    }
    // endregion

    // region Line above the hotbar
    /** Whether the line shows the tools at the moment. */
    boolean isShown() {
        return this.vehicle.ticks() - this.changed < SHOW_TICKS;
    }

    private void show(Player player) {
        this.changed = this.vehicle.ticks();
        player.sendActionBar(line(player));
    }

    Component line(Player player) {
        List<Component> names = new ArrayList<>();
        if (isBedrock(player)) {
            placed().forEach(tool ->
                    names.add(entry("ship.tools.other", tool.action().slot().number(), tool)));
        } else {
            VehicleTool inHand = chosenTool();
            List<VehicleTool> hotbar = hotbar();
            for (int slot = 0; slot < hotbar.size(); slot++) {
                VehicleTool tool = hotbar.get(slot);
                names.add(entry(tool == inHand ? "ship.tools.chosen" : "ship.tools.other", slot + 1, tool));
            }
        }
        return Component.join(JoinConfiguration.separator(Component.text("   ")), names);
    }

    private Component entry(String key, int number, VehicleTool tool) {
        Component name = this.services
                .messages()
                .text(tool.action().nameKey(), tool.count().getAsInt());
        return this.services.messages().text(key, number, name);
    }
    // endregion
}
