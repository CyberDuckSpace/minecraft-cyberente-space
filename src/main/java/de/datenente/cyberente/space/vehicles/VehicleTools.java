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

import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.ControlLayout;
import de.datenente.cyberente.space.vehicles.controls.HeldButton;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleBar;
import de.datenente.cyberente.space.vehicles.controls.VehicleInput;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.horn.Horn;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornTune;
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
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Everything one vehicle can do, and how its driver does it. The vehicle only names its {@link VehicleTool}s, this is the
 * same for all: the {@link ControlLayout} of the driver says which key or slot does what, the {@link VehicleBar} shows it,
 * and there are the menu and {@code /vehicle}. The horn and the menu are always there. On the region of the vehicle.
 *
 * <ul>
 *   <li>Java: a slot chooses the tool, a right click uses it.
 *   <li>Bedrock tells nobody about a click into the air with an empty hand, but always about another slot. So a tap on a
 *       slot uses the tool at once, and the driver goes back to the empty first one, to be able to tap it again.
 * </ul>
 */
public final class VehicleTools {

    /** Who keeps the button down while getting in does not use a tool with it (ticks). */
    static final int BOARDING_PAUSE = 10;

    /** So long the line above the hotbar shows the tools, if there is no bar (ticks). */
    static final int SHOW_TICKS = 60;

    /** The client gets the real item when something changes in the inventory; so often the pictures come back (ticks). */
    static final int REFRESH_TICKS = 20;

    /** So often the names can change, for example how many hang in the beam (ticks). */
    private static final int LOOK_TICKS = 5;

    /** The slot with the own item of the driver. */
    static final int OWN_SLOT = VehicleBar.SLOTS;

    /**
     * What is only offered for a moment has the last place of the bar. Its key or a tap uses it at once, and the mouse wheel does
     * not get there: it stays within the others.
     */
    private static final int OFFER_SLOT = VehicleBar.SLOTS - 1;

    /** Where Bedrock drivers rest. */
    private static final int REST_SLOT = 0;

    private final Vehicle vehicle;
    private final VehicleServices services;
    private final ControlGroup group;
    private final HornGroup horns;
    private final Horn horn;
    private final Map<VehicleAction, VehicleTool> tools = new EnumMap<>(VehicleAction.class);
    private final HeldButton windowButton = new HeldButton();

    private ControlLayout layout;

    private int chosen;
    /** The driver has their own item in the hand. */
    private boolean ownItem;
    /** Who has the tools, and the slot they had before. */
    private @Nullable UUID driver;

    private @Nullable UUID lastDriver;

    private boolean bedrock;
    private int slotBefore;
    /** When the driver got in, and when they last took another tool. */
    private int since;

    private int changed;
    private boolean withoutBar;
    /** What the driver sees. */
    private List<VehicleBar.@Nullable Picture> drawn = List.of();

    /**
     * @param horns which ones the driver can choose from
     * @param own what this vehicle can do besides the horn and the menu
     */
    public VehicleTools(
            Vehicle vehicle, VehicleServices services, ControlGroup group, HornGroup horns, List<VehicleTool> own) {
        this.vehicle = vehicle;
        this.services = services;
        this.group = group;
        this.horns = horns;
        this.layout = group.usual();
        this.horn = new Horn(services.horns().speaker());
        own.forEach(tool -> this.tools.put(tool.action(), tool));
        add(VehicleTool.of(VehicleAction.HORN, player -> this.horn.press(tune(player))));
        add(VehicleTool.of(VehicleAction.MENU, services.menus()::aboard));
        // Whatever flies has its own compass
        if (!this.tools.containsKey(VehicleAction.FLY)) {
            add(VehicleTool.of(VehicleAction.WAY, services.menus()::travel).when(this::hasWay));
        }
        add(VehicleTool.of(VehicleAction.NEXT, this::takeNext).when(() -> !this.bedrock));
    }

    private void add(VehicleTool tool) {
        this.tools.put(tool.action(), tool);
    }

    private HornTune tune(Player player) {
        return this.services.horns().tune(player, this.horns, this.vehicle.ownHorn());
    }

    private boolean hasWay() {
        Player player = this.vehicle.driver();
        return player != null && this.services.compass().needle(player).isPresent();
    }

    ControlGroup group() {
        return this.group;
    }

    public HornGroup horns() {
        return this.horns;
    }

    /** Whoever drives or drove it last. */
    public @Nullable UUID lastDriver() {
        return this.lastDriver;
    }

    /** Every tick with a driver. */
    public void tick() {
        this.horn.tick(this.vehicle);
        int riding = this.vehicle.ticks() - this.since;
        if (riding % REFRESH_TICKS == 0) this.drawn = List.of();
        if (riding % LOOK_TICKS == 0) look();
    }

    // region What there is
    private boolean has(VehicleAction action) {
        VehicleTool tool = this.tools.get(action);
        return tool != null && tool.isOn().getAsBoolean();
    }

    private Stream<VehicleTool> present() {
        return this.tools.values().stream().filter(tool -> has(tool.action()));
    }

    /** What is on the slots of a Java driver, from left to right. */
    private List<VehicleTool> slots() {
        return this.layout.slots(this::has).stream().map(this.tools::get).toList();
    }

    /** The same on Bedrock, with what Java has on keys that do not exist there. */
    private List<VehicleTool> places() {
        List<VehicleAction> places = new ArrayList<>(this.layout.slots(this::has));
        Stream.of(VehicleInput.RIGHT_CLICK, VehicleInput.LEFT_CLICK, VehicleInput.SWAP_HANDS)
                .flatMap(key -> this.layout.on(key, this::has).stream())
                .filter(action -> !places.contains(action))
                .forEach(action -> places.add(Math.min(1, places.size()), action));
        return places.stream().limit(VehicleBar.SLOTS - 1L).map(this.tools::get).toList();
    }

    /**
     * What is offered at the moment, if its slot is free. The one before has to be empty for Java, or the wheel would use it on the
     * way to the own item.
     */
    private Optional<VehicleTool> offer() {
        return hasOfferSlot() && has(VehicleAction.PARK)
                ? Optional.of(this.tools.get(VehicleAction.PARK))
                : Optional.empty();
    }

    /** Whether the driver can use an offer with a single key; if not, it is only in the menu. */
    public boolean hasOfferSlot() {
        return (this.bedrock ? places() : slots()).size() < OFFER_SLOT;
    }

    /** @return whether this slot was an offer and not one of the others */
    private boolean takeOffer(Player player, int slot) {
        // From the own item the wheel gets there as well
        if (slot != OFFER_SLOT || this.ownItem || hasJustGotIn()) return false;
        Optional<VehicleTool> offer = offer();
        offer.ifPresent(tool -> use(player, tool, true));
        return offer.isPresent();
    }

    /** The tool in the hand. Fewer than before if one was switched off. */
    private @Nullable VehicleTool chosenTool() {
        List<VehicleTool> slots = slots();
        return this.ownItem || slots.isEmpty() ? null : slots.get(Math.min(this.chosen, slots.size() - 1));
    }

    /** What the driver can do now. */
    List<VehicleTool> usable() {
        return present()
                .filter(tool -> tool.action() != VehicleAction.MENU && tool.action() != VehicleAction.NEXT)
                .filter(tool -> this.vehicle.canUse(tool.action()))
                .toList();
    }

    /**
     * What the menu lists of it: the way has its own button there, and what already is on a key or in the bar would only be in the
     * way, except for the hold.
     *
     * @param all also what is on a key
     */
    List<VehicleTool> listed(boolean all) {
        return usable().stream()
                .filter(tool -> !tool.action().isCompass())
                .filter(tool -> all || tool.action() == VehicleAction.HOLD || !isBound(tool.action()))
                .toList();
    }

    private boolean isBound(VehicleAction action) {
        return this.layout.actions().keySet().stream()
                .anyMatch(input ->
                        this.layout.on(input, this::has).filter(action::equals).isPresent());
    }

    /** @param word of {@code /vehicle} */
    Optional<VehicleTool> find(String word) {
        return present().filter(tool -> tool.action().word().equals(word)).findFirst();
    }

    /** Whether this word does something when somebody hangs in the beam. */
    boolean waitsFor(String word) {
        return has(VehicleAction.BEAM)
                && this.tools.keySet().stream()
                        .anyMatch(
                                action -> action.isForHanging() && action.word().equals(word));
    }

    /** The driver is told once, so also what is only there at times. */
    private Set<String> words() {
        return this.tools.keySet().stream()
                .filter(action -> has(action) || waitsFor(action.word()))
                .map(VehicleAction::word)
                .filter(VehicleAction.words()::contains)
                .collect(Collectors.toSet());
    }
    // endregion

    // region Choosing
    /**
     * The mouse wheel goes round within the tools and the own item; empty slots change nothing.
     *
     * @param before the slot so far
     * @param slot where the driver went
     * @param count how many tools there are
     */
    static int choose(int before, int slot, int count) {
        if (slot < count || slot == OWN_SLOT) return slot;
        // With the wheel from the last tool on, or back from the own item
        if (before == count - 1 && slot == count) return OWN_SLOT;
        if (before == OWN_SLOT && slot == OWN_SLOT - 1) return Math.max(0, count - 1);
        return before;
    }

    /**
     * The driver goes to another slot: with the mouse wheel, a number key or a tap on Bedrock.
     *
     * @return the slot where they are now
     */
    int turn(Player player, int slot) {
        if (takeOffer(player, slot)) return isBedrock(player) ? REST_SLOT : this.chosen;
        if (isBedrock(player)) return tap(player, slot);
        VehicleTool old = chosenTool();
        int before = this.ownItem ? OWN_SLOT : this.chosen;
        int now = choose(before, slot, slots().size());
        this.ownItem = now == OWN_SLOT;
        if (!this.ownItem) this.chosen = now;
        if (chosenTool() != old) {
            if (old != null) old.putAway().run();
            this.services.bar().click(player);
        }
        show(player);
        return now;
    }

    private void takeNext(Player player) {
        int count = slots().size();
        if (count == 0) return;
        int next = this.ownItem ? 0 : (this.chosen + 1) % count;
        player.getInventory().setHeldItemSlot(turn(player, next));
    }

    private int tap(Player player, int slot) {
        this.ownItem = slot == OWN_SLOT;
        if (this.ownItem) return slot;
        List<VehicleTool> places = places();
        int place = slot - REST_SLOT - 1;
        if (place >= 0 && place < places.size() && !hasJustGotIn()) use(player, places.get(place), true);
        return REST_SLOT;
    }

    private boolean isBedrock(Player player) {
        return this.services.viewers().isBedrock(player);
    }

    private boolean hasJustGotIn() {
        return this.vehicle.ticks() - this.since < BOARDING_PAUSE;
    }

    /** With their own item in the hand drivers click like everybody else. */
    public boolean isOwnItemInHand() {
        return this.ownItem;
    }
    // endregion

    // region Using
    /** @return whether this input belongs to the vehicle; if not, it does what it always does */
    public boolean press(Player player, VehicleInput input) {
        if (this.ownItem && input != VehicleInput.JUMP && input != VehicleInput.SWAP_HANDS) return false;
        Optional<VehicleTool> bound = this.layout.on(input, this::has).map(this.tools::get);
        if (bound.isPresent()) {
            use(player, bound.get(), false);
            return true;
        }
        if (input == VehicleInput.RIGHT_CLICK) {
            VehicleTool tool = chosenTool();
            // A Bedrock driver has no tool in the hand
            if (tool != null && !hasJustGotIn() && !isBedrock(player)) use(player, tool, false);
        }
        // What the driver sees in the hand is not what they have there
        return !this.ownItem && (input == VehicleInput.RIGHT_CLICK || input == VehicleInput.SWAP_HANDS);
    }

    private void use(Player player, VehicleTool tool, boolean once) {
        if (!this.vehicle.canUse(tool.action())) return;
        // A held button would open a window again and again
        if (!once && tool.action().isOncePerPress() && !this.windowButton.press(this.vehicle.ticks())) return;
        if (once) useOnce(player, tool);
        else tool.click().accept(player);
    }

    /** @param tool one of {@link #usable} */
    void useOnce(Player player, VehicleTool tool) {
        tool.once().accept(player);
        show(player);
    }
    // endregion

    // region Driver
    /** The driver has just got in. */
    public void take(Player player) {
        this.driver = player.getUniqueId();
        this.lastDriver = this.driver;
        this.services.compass().board(player);
        this.since = this.vehicle.ticks();
        this.bedrock = isBedrock(player);
        this.layout = this.services.controls().of(player, this.group);
        this.services.words().got(player, words());
        this.slotBefore = player.getInventory().getHeldItemSlot();
        this.chosen = 0;
        this.ownItem = false;
        player.getInventory().setHeldItemSlot(0);
        show(player);
    }

    /** The driver has chosen other controls. */
    private void adopt(Player player, ControlLayout wanted) {
        VehicleTool old = chosenTool();
        if (old != null) old.putAway().run();
        this.layout = wanted;
        this.chosen = 0;
        if (!this.ownItem) player.getInventory().setHeldItemSlot(0);
        show(player);
    }

    /** Somebody got out: the driver has their own slot and items again. */
    public void letGo(Player player) {
        if (!player.getUniqueId().equals(this.driver)) return;
        this.driver = null;
        this.services.compass().leaveBoard(player);
        this.services.words().lost(player);
        VehicleTool tool = chosenTool();
        if (tool != null) tool.putAway().run();
        player.getInventory().setHeldItemSlot(this.slotBefore);
        this.services.bar().hide(player);
    }
    // endregion

    // region Bar
    /** The pictures again, if somebody drives. */
    void refresh() {
        this.drawn = List.of();
        look();
    }

    /** Only if something has changed. */
    private void look() {
        Player player = this.vehicle.driver();
        if (player == null || !player.getUniqueId().equals(this.driver)) return;
        ControlLayout wanted = this.services.controls().of(player, this.group);
        if (wanted.equals(this.layout)) drawBar(player);
        else adopt(player, wanted);
    }

    private void show(Player player) {
        this.changed = this.vehicle.ticks();
        this.drawn = List.of();
        drawBar(player);
        if (this.withoutBar) player.sendActionBar(line(player));
    }

    private void drawBar(Player player) {
        List<VehicleBar.@Nullable Picture> pictures = new ArrayList<>();
        boolean bedrock = isBedrock(player);
        if (bedrock) pictures.add(null);
        for (VehicleTool tool : bedrock ? places() : slots()) {
            pictures.add(new VehicleBar.Picture(tool.action().icon(), name(tool), needle(player, tool)));
        }
        offer().ifPresent(tool -> {
            while (pictures.size() < OFFER_SLOT) pictures.add(null);
            pictures.add(new VehicleBar.Picture(tool.action().icon(), name(tool), null));
        });
        if (pictures.equals(this.drawn)) return;
        this.drawn = pictures;
        this.withoutBar = !this.services.bar().show(player, pictures, bedrock);
    }

    private @Nullable Location needle(Player player, VehicleTool tool) {
        if (!tool.action().isCompass()) return null;
        return this.services.compass().needle(player).orElse(null);
    }

    private Component name(VehicleTool tool) {
        return this.services.messages().text(tool.label().get(), tool.count().getAsInt());
    }

    /** Whether the line above the hotbar has to show the tools at the moment, because there is no bar. */
    public boolean isShown() {
        return this.withoutBar && this.vehicle.ticks() - this.changed < SHOW_TICKS;
    }

    public Component line(Player player) {
        boolean bedrock = isBedrock(player);
        VehicleTool inHand = bedrock ? null : chosenTool();
        List<Component> names = new ArrayList<>();
        int number = bedrock ? 2 : 1;
        for (VehicleTool tool : bedrock ? places() : slots()) {
            String key = tool == inHand ? "ship.tools.chosen" : "ship.tools.other";
            names.add(this.services.messages().text(key, number++, name(tool)));
        }
        offer().ifPresent(tool ->
                names.add(this.services.messages().text("ship.tools.other", OFFER_SLOT + 1, name(tool))));
        return Component.join(JoinConfiguration.separator(Component.text("   ")), names);
    }
    // endregion
}
