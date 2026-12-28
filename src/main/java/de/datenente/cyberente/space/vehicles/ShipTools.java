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

import de.datenente.cyberente.messages.Messages;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The tools of one ship. On Java they are the first slots of the hotbar as long as somebody flies it, on Bedrock every tool
 * has its {@link ShipSlot}.
 */
final class ShipTools {

    /** Who keeps the button down while getting in does not use a tool with it (ticks). */
    static final int BOARDING_PAUSE = 10;

    /** So long the line above the hotbar shows the tools (ticks). */
    static final int SHOW_TICKS = 60;

    private static final int HOTBAR = 9;

    private final Ship ship;
    private final List<ShipTool> tools;
    private final Map<ShipSlot, ShipTool> places = new EnumMap<>(ShipSlot.class);
    private int chosen;

    /** Who has the tools, and the slot they had before. */
    private @Nullable UUID pilot;

    private int ownSlot;

    /** When the pilot got in, and when they last took another tool. */
    private int since;

    private int changed;

    /** @param horn every ship has one, the last tool */
    ShipTools(Ship ship, ShipAbility ability, ShipTool horn) {
        this.ship = ship;
        this.tools = Stream.concat(ability.tools().stream(), Stream.of(horn)).toList();
        this.tools.forEach(this::place);
        ability.weapon().ifPresent(this::place);
        place(new ShipTool(
                ShipAction.FLY,
                () -> "ship.menu.fly",
                () -> 0,
                ship::chooseOrCallOff,
                ship::chooseOrCallOff,
                () -> {}));
    }

    private void place(ShipTool tool) {
        this.places.put(tool.action().slot(), tool);
    }

    // region Choosing
    /**
     * The mouse wheel goes round within the tools; other slots change nothing.
     *
     * @param before the tool so far
     * @param slot where the pilot went
     * @param count how many tools there are
     */
    static int choose(int before, int slot, int count) {
        if (slot < count) return slot;
        if (before == count - 1 && slot == count) return 0;
        if (before == 0 && slot == HOTBAR - 1) return count - 1;
        return before;
    }

    /**
     * The pilot goes to another slot: with the mouse wheel, a number key or a tap on Bedrock.
     *
     * @return the slot where they are now
     */
    int turn(Player player, int slot) {
        if (isBedrock(player)) {
            tap(player, ShipSlot.of(slot));
            return ShipSlot.REST.ordinal();
        }
        int next = choose(this.chosen, slot, this.tools.size());
        if (next != this.chosen) {
            this.tools.get(this.chosen).putAway().run();
            this.chosen = next;
            player.playSound(player, Sound.UI_BUTTON_CLICK, 0.3f, 1.8f);
        }
        show(player);
        return next;
    }

    private void tap(Player player, ShipSlot slot) {
        ShipTool tool = this.places.get(slot);
        if (tool != null && !hasJustGotIn() && usable().contains(tool)) useOnce(player, tool);
    }

    private boolean isBedrock(Player player) {
        return this.ship.services().viewers().isBedrock(player);
    }

    private boolean hasJustGotIn() {
        return this.ship.ticks() - this.since < BOARDING_PAUSE;
    }

    /** The pilot clicks right; a Bedrock pilot has no tool in the hand. */
    void use(Player player) {
        if (hasJustGotIn() || isBedrock(player)) return;
        this.tools.get(this.chosen).click().accept(player);
    }
    // endregion

    // region Without a button
    /** What the pilot can do now; on a trip they can only call it off. */
    List<ShipTool> usable() {
        boolean inHand = this.ship.autopilot().isInHand();
        return this.places.values().stream()
                .filter(tool -> inHand || tool.action() == ShipAction.FLY)
                .toList();
    }

    /** @param word of {@code /vehicle} */
    Optional<ShipTool> find(String word) {
        return this.places.values().stream()
                .filter(tool -> tool.action().word().equals(word))
                .findFirst();
    }

    /** @param tool one of {@link #usable} */
    void useOnce(Player player, ShipTool tool) {
        tool.once().accept(player);
        show(player);
    }

    private Set<String> words() {
        return this.places.values().stream().map(tool -> tool.action().word()).collect(Collectors.toSet());
    }
    // endregion

    // region Pilot
    /** The pilot has just got in. */
    void take(Player player) {
        this.pilot = player.getUniqueId();
        this.ownSlot = player.getInventory().getHeldItemSlot();
        this.since = this.ship.ticks();
        this.chosen = 0;
        player.getInventory().setHeldItemSlot(0);
        this.ship.services().words().got(player, words());
        show(player);
    }

    /** Somebody got out: the pilot has their own slot again. */
    void letGo(Player player) {
        if (!player.getUniqueId().equals(this.pilot)) return;
        this.pilot = null;
        this.ship.services().words().lost(player);
        this.tools.get(this.chosen).putAway().run();
        player.getInventory().setHeldItemSlot(this.ownSlot);
    }
    // endregion

    // region Line above the hotbar
    /** Whether the line shows the tools at the moment. */
    boolean isShown() {
        return this.ship.ticks() - this.changed < SHOW_TICKS;
    }

    private void show(Player player) {
        this.changed = this.ship.ticks();
        player.sendActionBar(line(player));
    }

    Component line(Player player) {
        List<Component> names = new ArrayList<>();
        if (isBedrock(player)) {
            this.places.forEach((slot, tool) -> names.add(entry("ship.tools.other", slot.number(), tool)));
        } else {
            for (int slot = 0; slot < this.tools.size(); slot++) {
                String key = slot == this.chosen ? "ship.tools.chosen" : "ship.tools.other";
                names.add(entry(key, slot + 1, this.tools.get(slot)));
            }
        }
        return Component.join(JoinConfiguration.separator(Component.text("   ")), names);
    }

    private Component entry(String key, int number, ShipTool tool) {
        Messages messages = this.ship.services().messages();
        return messages.text(
                key, number, messages.text(tool.action().nameKey(), tool.count().getAsInt()));
    }
    // endregion
}
