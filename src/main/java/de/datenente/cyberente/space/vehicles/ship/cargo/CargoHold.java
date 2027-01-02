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
package de.datenente.cyberente.space.vehicles.ship.cargo;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.space.vehicles.controls.HeldButton;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.CargoDoor;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipAbility;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.ShipTag;
import de.datenente.cyberente.space.vehicles.ship.animals.AnimalBoxes;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueBeam;
import de.datenente.cyberente.space.vehicles.weapons.GunSight;
import de.datenente.cyberente.space.vehicles.weapons.VehicleLaser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * The hold of the freighter and the cargo plane. Its items are saved in the root of the ship ({@link ShipTag}) and nowhere else; packing the
 * ship moves them to its item. The inventory players see is made of them when somebody opens it, and every change goes
 * back into the root in the same tick: nothing is lost if the chunk unloads or the server stops. When the ship goes,
 * the inventory is closed first.
 */
public final class CargoHold implements ShipAbility, InventoryHolder {

    static final int SLOTS = 54;

    /** Whoever is further away from the ship cannot reach into it. */
    public static final double REACH = 10;

    private final Ship ship;
    private final HeldButton button = new HeldButton();
    private final AnimalBoxes animals;
    private final RescueBeam beam;
    /** To defend itself; planes for freight have none. */
    private final List<VehicleTool> weapons;

    /** Only while somebody looks into it, and until the next one does. */
    private @Nullable Inventory inventory;

    /** What the root has. */
    private @Nullable ItemStack[] saved = new ItemStack[SLOTS];

    public CargoHold(Ship ship) {
        this(ship, List.of());
    }

    private CargoHold(Ship ship, List<VehicleTool> weapons) {
        this.ship = ship;
        this.animals = new AnimalBoxes(
                ship, () -> ship.beam().animals(ship.passengers().size()));
        this.beam = new RescueBeam(ship, this.animals);
        this.weapons = weapons;
    }

    /** With the laser of the freighter. */
    public static CargoHold armed(Ship ship) {
        return new CargoHold(ship, List.of(new VehicleLaser(ship, new GunSight(ship), VehicleLaser.FREIGHTER).tool()));
    }

    // region Opening
    @Override
    public List<VehicleTool> tools() {
        List<VehicleTool> tools = new ArrayList<>(this.beam.tools());
        tools.add(VehicleTool.of(VehicleAction.HOLD, this::load, this::use)
                .labelled(() -> isTakeOnly() ? CargoDoor.LABEL : VehicleAction.HOLD.nameKey()));
        tools.addAll(this.weapons);
        return tools;
    }

    private void use(Player pilot) {
        if (this.button.press(this.ship.ticks())) show(pilot);
    }

    @Override
    public Optional<Consumer<Player>> hold() {
        return Optional.of(this::show);
    }

    @Override
    public void tick(Player pilot) {
        this.beam.tick(pilot);
    }

    @Override
    public void stop() {
        this.beam.stop();
    }

    @Override
    public Optional<AnimalBoxes> animals() {
        return Optional.of(this.animals);
    }

    /** Since there are cargo boxes nothing loose comes in any more; what is there can be taken out. */
    boolean isTakeOnly() {
        return cargo().isOn();
    }

    private ShipCargo cargo() {
        return this.ship.services().cargo();
    }

    /** The cargo boxes, or what lies in here loose. On the region of the ship. */
    public void show(Player player) {
        if (!cargo().isOn() && cargo().count(this.ship) == 0) {
            showLoose(player);
            return;
        }
        int stacks = ShipTag.stacks(container());
        MenuEntry loose = MenuEntry.of(
                this.ship.services().messages().text("ship.hold.loose", stacks), Material.CHEST, this::showLoose);
        cargo().show(player, this.ship, stacks > 0 ? List.of(loose) : List.of(), null);
    }

    /** Only for whoever may use the ship. */
    private void showLoose(Player player) {
        if (!canReach(player)) return;
        Owners owners = this.ship.services().vehicle().owners();
        if (!owners.mayUse(player, this.ship)) {
            owners.refuse(player, this.ship);
            return;
        }
        if (this.inventory == null) this.inventory = read();
        if (this.inventory == null) {
            this.ship.services().messages().send(player, "ship.hold.broken");
            return;
        }
        player.openInventory(this.inventory);
        this.ship.sound(Sound.BLOCK_BARREL_OPEN, 0.7f, 0.8f);
    }

    /** Somebody has closed it. Not heard when the ship is gone. */
    void closed(HumanEntity player) {
        if (canReach(player)) this.ship.sound(Sound.BLOCK_BARREL_CLOSE, 0.7f, 0.8f);
    }

    /** Also asked for every click: the ship may be gone while the player still sees the inventory. */
    boolean canReach(HumanEntity player) {
        if (this.ship.isRemoved() || !Bukkit.isOwnedByCurrentRegion(this.ship.seat())) return false;
        Location place = this.ship.place();
        Location viewer = player.getLocation();
        return viewer.getWorld() == place.getWorld() && viewer.distanceSquared(place) <= REACH * REACH;
    }

    @Override
    public Inventory getInventory() {
        if (this.inventory == null) throw new IllegalStateException("Nobody has opened the hold");
        return this.inventory;
    }
    // endregion

    // region Saving
    /** @return null if the items cannot be read: they stay as they are in the root */
    private @Nullable Inventory read() {
        byte[] items = ShipTag.hold(container());
        try {
            ItemStack[] contents = items.length == 0 ? new ItemStack[0] : ItemStack.deserializeItemsFromBytes(items);
            Inventory hold = OwnWindow.create(
                    this, SLOTS, this.ship.services().messages().text("ship.hold.title"));
            // Throws if there are more items than places
            hold.setContents(contents);
            this.saved = copy(hold);
            return hold;
        } catch (RuntimeException problem) {
            this.ship
                    .services()
                    .plugin()
                    .getLogger()
                    .log(Level.SEVERE, "Cannot read the hold of the ship " + this.ship.root(), problem);
            return null;
        }
    }

    private static @Nullable ItemStack[] copy(Inventory hold) {
        return Arrays.stream(hold.getContents())
                .map(item -> item == null ? null : item.clone())
                .toArray(ItemStack[]::new);
    }

    /** Writes the items into the root if they have changed. */
    private void save() {
        if (this.inventory == null || Arrays.equals(this.inventory.getContents(), this.saved)) return;
        ItemStack[] contents = copy(this.inventory);
        int stacks = stacks(contents);
        ShipTag.writeHold(container(), stacks == 0 ? new byte[0] : ItemStack.serializeItemsAsBytes(contents), stacks);
        this.saved = contents;
    }

    private static int stacks(@Nullable ItemStack[] items) {
        return (int) Arrays.stream(items)
                .filter(item -> item != null && !item.isEmpty())
                .count();
    }

    private PersistentDataContainer container() {
        return this.ship.root().getPersistentDataContainer();
    }

    @Override
    public void watch() {
        if (this.inventory == null) return;
        for (HumanEntity viewer : List.copyOf(this.inventory.getViewers())) {
            if (!canReach(viewer)) close(viewer);
        }
        save();
        if (this.inventory.getViewers().isEmpty()) this.inventory = null;
    }

    @Override
    public void close() {
        if (this.inventory == null) return;
        save();
        List.copyOf(this.inventory.getViewers()).forEach(this::close);
        // Closing may have put something back
        save();
        this.inventory = null;
    }

    private void close(HumanEntity viewer) {
        if (Bukkit.isOwnedByCurrentRegion(viewer)) viewer.closeInventory();
        else this.ship.services().scheduler().runOn(viewer, viewer::closeInventory, null);
    }
    // endregion

    @Override
    public int load() {
        return ShipTag.stacks(container()) + Math.max(0, cargo().count(this.ship));
    }
}
