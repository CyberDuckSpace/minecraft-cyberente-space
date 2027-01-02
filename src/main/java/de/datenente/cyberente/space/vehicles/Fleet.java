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
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.vehicles.backup.VehicleBackups;
import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.ShipLanding;
import de.datenente.cyberente.space.waiting.WaitingItems;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * All vehicles of one kind in the world: turns the item into a {@link Vehicle} and back, builds the vehicles of loaded
 * chunks and lets players in. While they are switched off only their roots are in the world: nobody sees them, and
 * they are back when they are switched on again.
 *
 * @param <V> the kind of vehicle
 */
public abstract class Fleet<V extends Vehicle> {

    /** Until a vehicle that lost its body or fell out of the world is built again. */
    static final long REBUILD_DELAY_TICKS = 100L;

    /** The keys of the messages every kind of vehicle has. */
    public record Texts(
            String disabled, String occupied, String full, String boarded, String noSpace, String chunkFull) {}

    /**
     * What an item becomes.
     *
     * @param data writes what the root saves
     * @param shape the room it needs
     */
    public record Placement(Consumer<PersistentDataContainer> data, VehicleShape shape) {

        /** The same with something more on the root. */
        Placement marked(Consumer<PersistentDataContainer> mark) {
            return new Placement(this.data.andThen(mark), this.shape);
        }
    }

    private final ServerPlatform platform;
    private final BooleanSupplier enabled;
    private final Texts texts;

    protected final TaskScheduler scheduler;
    private final ParkingSpace parking;
    private final HomeGround homeGround;
    protected final Messages messages;
    private final VehicleMenus menus;
    final Owners owners;
    private final VehicleBackups backups;

    /** Vehicles by their root. Folia: they tick on different regions. */
    private final Map<UUID, V> vehicles = new ConcurrentHashMap<>();

    /** Vehicles by everything players can touch: seats, hitboxes and the stand-in for Bedrock. */
    private final Map<UUID, V> parts = new ConcurrentHashMap<>();

    public final Boarding boarding;

    /**
     * @param enabled whether there are such vehicles at the moment
     * @param vehicle what is the same for all vehicles
     */
    protected Fleet(
            ServerPlatform platform,
            TaskScheduler scheduler,
            Messages messages,
            ParkingSpace parking,
            BooleanSupplier enabled,
            Texts texts,
            VehicleServices vehicle) {
        this.platform = platform;
        this.scheduler = scheduler;
        this.boarding = new Boarding(scheduler);
        this.homeGround = new HomeGround(scheduler, parking::isVehicle);
        this.parking = parking;
        this.messages = messages;
        this.enabled = enabled;
        this.texts = texts;
        this.menus = vehicle.menus();
        this.owners = vehicle.owners();
        this.backups = vehicle.backups();
    }

    // region Kind of vehicle
    /** Whether something is saved as such a vehicle. */
    protected abstract boolean isRoot(Marker marker);

    /** @return the vehicle, or null if another plugin did not let it spawn (nothing but the root is left) */
    protected abstract @Nullable V build(Marker root);

    /** Empty if this item is no such vehicle. */
    protected abstract Optional<Placement> readItem(@Nullable ItemStack item);

    /** Whether this item is a vehicle that belongs on water. */
    protected boolean floats(@Nullable ItemStack item) {
        return false;
    }

    /** Whether vehicles of this kind are switched on, by what the root saves. */
    protected boolean isAllowed(PersistentDataContainerView root) {
        return true;
    }

    protected abstract ItemStack createItem(V vehicle);

    /** Whether this item has something in it: then even creative players have it only once. */
    protected boolean isLoaded(ItemStack item) {
        return false;
    }

    /** Whether this vehicle can become an item now; if not, the player knows why. */
    protected boolean canPack(Player player, V vehicle) {
        return true;
    }

    /** A player next to the vehicle clicks it while sneaking. On the region of the vehicle. */
    void clickSneaking(Player player, V vehicle) {
        if (!vehicle.isRemoved() && !isRefused(player, vehicle)) this.menus.outside(player, vehicle);
    }

    /** Whether it belongs to somebody else; the player knows then. */
    private boolean isRefused(Player player, V vehicle) {
        if (this.owners.mayUse(player, vehicle)) return false;
        this.owners.refuse(player, vehicle);
        return true;
    }

    /** It was free and has a new owner. */
    protected void claimed(V vehicle) {}

    /** Free places at the spawn, the best first: there a vehicle lands that fell out of the world. On the global region. */
    protected List<Location> home(World world) {
        return ShipLanding.around(world.getSpawnLocation());
    }

    protected abstract int maxPerChunk();

    /** Somebody has just sat down as driver. */
    protected abstract void started(Player driver, V vehicle);

    /** The message for somebody who finds no seat. */
    protected String fullKey(V vehicle) {
        return this.texts.full();
    }
    // endregion

    // region Registry
    /** The vehicle this entity belongs to. */
    public @Nullable V of(Entity entity) {
        return this.parts.get(entity.getUniqueId());
    }

    /** The vehicle this player drives. On their thread. */
    public @Nullable V drivenBy(Player player) {
        Entity seat = player.getVehicle();
        V vehicle = seat == null ? null : of(seat);
        return vehicle == null || vehicle.isPassengerSeat(seat) ? null : vehicle;
    }

    public void track(Entity part, V vehicle) {
        this.parts.put(part.getUniqueId(), vehicle);
    }

    /** Seats and hitboxes come and go while the vehicle stays. */
    public void untrack(Entity part) {
        this.parts.remove(part.getUniqueId());
    }

    private void forget(V vehicle) {
        this.vehicles.remove(vehicle.root().getUniqueId(), vehicle);
        this.parts.values().removeIf(vehicle::equals);
    }

    /** The pack was loaded or declined, or the client told about its mod: the player sees all vehicles anew. */
    void showTo(Player player) {
        for (V vehicle : this.vehicles.values()) {
            this.scheduler.runOn(vehicle.seat(), () -> vehicle.showTo(player), null);
        }
    }
    // endregion

    // region Loading
    /** Whether this entity is what is saved of a vehicle. */
    boolean isRoot(Entity entity) {
        return entity instanceof Marker marker && isRoot(marker);
    }

    /** Builds the vehicle of a root, if it is not there yet. On the region of the root. */
    public @Nullable V load(Marker root) {
        if (!isOn(root) || !root.isValid()) return null;
        V old = this.vehicles.get(root.getUniqueId());
        if (old != null) {
            if (old.seat().isValid() && old.root().isValid()) return old;
            dissolve(old);
        }
        V vehicle = build(root);
        if (vehicle == null) return null;
        this.vehicles.put(root.getUniqueId(), vehicle);
        this.owners.loaded(vehicle);
        // Folia: switched off on another thread in the meantime
        if (!isOn(root)) hideDisabled();
        return vehicle;
    }

    private boolean isOn(Marker root) {
        return this.enabled.getAsBoolean() && isAllowed(root.getPersistentDataContainer());
    }

    void loadLater(Entity root) {
        this.scheduler.runOn(root, () -> load((Marker) root), null);
    }

    /** Builds the vehicles of all loaded chunks: after the start and when switched on. On the global region. */
    public void loadAll() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) loadLater(chunk);
        }
    }

    void loadLater(Chunk chunk) {
        Location place = new Location(chunk.getWorld(), chunk.getX() * 16.0, 0, chunk.getZ() * 16.0);
        this.scheduler.runAt(place, () -> loadChunk(chunk));
    }

    private void loadChunk(Chunk chunk) {
        if (!chunk.isLoaded() || !chunk.isEntitiesLoaded()) return;
        for (Entity entity : chunk.getEntities()) {
            if (isRoot(entity)) load((Marker) entity);
        }
    }

    /** The seat is gone: the chunk unloads, or something else removed it. Then the vehicle is built again. */
    public void lost(V vehicle) {
        if (vehicle.isRemoved()) return;
        vehicle.removeBodyLater();
        forget(vehicle);
        loadAgain(vehicle.root());
    }

    /** The vehicle fell out of the world: it lands at the spawn. On its region. */
    public void fellOut(V vehicle) {
        List<Player> riders = vehicle.riders();
        dissolve(vehicle);
        bringHome(vehicle, () -> true, riders);
    }

    /**
     * Puts a vehicle on a free place at the spawn of its world; without ground there it stays where it last stood. On
     * its region.
     *
     * @param still asked before it leaves, on its region: whether it still has to
     * @param owners who gets to know where it is now
     */
    public void bringHome(V vehicle, BooleanSupplier still, List<Player> owners) {
        Marker root = vehicle.root();
        World world = root.getWorld();
        // The world spawn is world data, on Folia it belongs to the global region
        this.scheduler.runGlobal(() -> {
            Location spawn = world.getSpawnLocation().add(0.5, 0, 0.5);
            List<Location> spots = home(world).stream()
                    .filter(spot -> spot.distanceSquared(spawn) > 1)
                    .toList();
            this.homeGround.find(
                    spots,
                    spawn,
                    ground -> this.scheduler.runOn(
                            root,
                            () -> {
                                if (!still.getAsBoolean()) return;
                                ground.ifPresentOrElse(place -> moveHome(vehicle, place, owners), () -> {
                                    if (vehicle.isRemoved()) loadAgain(root);
                                });
                            },
                            null));
        });
    }

    private void moveHome(V vehicle, Location place, List<Player> owners) {
        Marker root = vehicle.root();
        dissolve(vehicle);
        place.setYaw(root.getYaw());
        root.teleportAsync(place).whenComplete((moved, problem) -> {
            loadAgain(root);
            if (Boolean.TRUE.equals(moved)) owners.forEach(owner -> this.messages.send(owner, "vehicle.back-at-spawn"));
        });
    }

    private void loadAgain(Marker root) {
        this.scheduler.runOnLater(root, () -> load(root), null, REBUILD_DELAY_TICKS);
    }

    /** Removes everything but the root; whoever sits in the vehicle gets out. On the region of the vehicle. */
    public void dissolve(V vehicle) {
        if (!vehicle.isRemoved()) {
            vehicle.riders().forEach(vehicle.tools()::letGo);
            vehicle.removeBody();
        }
        forget(vehicle);
    }

    /** Removes a root for good, with the vehicle that was built from it. On its region. */
    public void take(Marker root) {
        V vehicle = this.vehicles.get(root.getUniqueId());
        if (vehicle != null) dissolve(vehicle);
        root.remove();
    }

    /** Vehicles of a kind that is off: only their roots stay in the world. */
    public void hideDisabled() {
        for (V vehicle : this.vehicles.values()) {
            this.scheduler.runOn(
                    vehicle.seat(),
                    () -> {
                        if (isOn(vehicle.root())) return;
                        vehicle.riders().forEach(rider -> this.messages.send(rider, this.texts.disabled()));
                        vehicle.save();
                        dissolve(vehicle);
                    },
                    null);
        }
    }

    /**
     * The plugin stops: driven vehicles save where they are. Folia: they belong to different regions and cannot be
     * touched from this thread; they have saved their place at most half a second ago.
     */
    public void clean() {
        if (!this.platform.supportsWorldEntityIteration()) return;
        for (V vehicle : Set.copyOf(this.vehicles.values())) {
            vehicle.save();
            dissolve(vehicle);
        }
    }
    // endregion

    // region Item
    /**
     * Places a vehicle, beside another one if that is in the way. On the player's thread, the block is next to them.
     *
     * @param wanted where the driver's seat goes
     * @return whether the vehicle stands there now; if not, the player knows why
     */
    boolean place(Player player, Block wanted, Placement placement) {
        Location spot = spot(player, wanted, placement.shape());
        return spot != null && placeAt(player, spot, wanted, placement) != null;
    }

    /**
     * The same for an item that is used up. A crash right afterwards does not take the vehicle away
     * ({@link VehicleBackups}). On the player's thread, the block is next to them.
     */
    void placeFrom(Player player, EquipmentSlot hand, Block wanted, Placement placement) {
        Location spot = spot(player, wanted, placement.shape());
        if (spot == null) return;
        ItemStack item = player.getInventory().getItem(hand).clone();
        this.backups.place(player, item, spot, mark -> {
            // Something can have taken the place or the item meanwhile
            ItemStack held = player.getInventory().getItem(hand);
            if (!held.isSimilar(item)) return null;
            Location still = spot(player, wanted, placement.shape());
            if (still == null) return null;
            if (!still.getBlock().equals(spot.getBlock())) {
                this.messages.send(player, this.texts.noSpace());
                return null;
            }
            Marker root = placeAt(player, spot, wanted, placement.marked(mark));
            if (root != null) held.subtract();
            return root;
        });
    }

    /** Where the vehicle would stand, looking like the player; null if it cannot, then the player knows why. */
    private @Nullable Location spot(Player player, Block wanted, VehicleShape shape) {
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(player, this.texts.disabled());
            return null;
        }
        Block spot = hasRoom(wanted, shape.height())
                ? this.parking.near(wanted, player.getYaw(), shape).orElse(null)
                : null;
        if (spot == null) {
            this.messages.send(player, this.texts.noSpace());
            return null;
        }
        int max = maxPerChunk();
        if (rootsIn(spot.getChunk()) >= max) {
            this.messages.send(player, this.texts.chunkFull(), max);
            return null;
        }
        Location location = spot.getLocation().add(0.5, 0, 0.5);
        location.setYaw(player.getYaw());
        return location;
    }

    /** @return its root, null if it is not there: then the player knows why */
    private @Nullable Marker placeAt(Player player, Location location, Block wanted, Placement placement) {
        Marker root = spawn(location, placement);
        if (!isOn(root)) {
            root.remove();
            this.messages.send(player, this.texts.disabled());
            return null;
        }
        V vehicle = load(root);
        if (vehicle == null) {
            root.remove();
            this.messages.send(player, this.texts.noSpace());
            return null;
        }
        this.owners.give(player.getUniqueId(), vehicle);
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_PLACE, 1f, 1f);
        if (!location.getBlock().equals(wanted)) this.messages.send(player, "vehicle.place.beside");
        return root;
    }

    private static Marker spawn(Location location, Placement placement) {
        return location.getWorld().spawn(location, Marker.class, marker -> {
            VehicleRoot.turn(marker, location);
            placement.data().accept(marker.getPersistentDataContainer());
        });
    }

    /**
     * Puts a vehicle back that a crash took away. On the region of the place.
     *
     * @return its root; empty if the item is of another kind or the kind is off
     */
    public Optional<Marker> restore(
            Location place, ItemStack item, UUID owner, Consumer<PersistentDataContainer> mark) {
        Optional<Placement> placement = readItem(item);
        if (placement.isEmpty() || !this.enabled.getAsBoolean()) return Optional.empty();
        Marker root = spawn(place, placement.get().marked(mark));
        V vehicle = load(root);
        if (vehicle == null) {
            root.remove();
            return Optional.empty();
        }
        this.owners.give(owner, vehicle);
        return Optional.of(root);
    }

    private static boolean hasRoom(Block spot, double height) {
        for (int up = 0; up < height; up++) {
            if (!spot.getRelative(BlockFace.UP, up).isPassable()) return false;
        }
        return true;
    }

    private long rootsIn(Chunk chunk) {
        long count = 0;
        for (Entity entity : chunk.getEntities()) {
            if (isRoot(entity)) count++;
        }
        return count;
    }

    /**
     * A player hits a vehicle: after some hits in a row it lies there as an item, like a block. On the region of the
     * vehicle.
     */
    void hit(Player player, V vehicle) {
        // Riders reach the hitbox of their own vehicle
        if (vehicle.riders().contains(player) || isRefused(player, vehicle) || isInUse(player, vehicle)) return;
        Location location = vehicle.seat().getLocation();
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_HIT, 1f, 1f);
        if (player.getGameMode() == GameMode.CREATIVE || vehicle.hit()) {
            Optional<ItemStack> item = remove(player, vehicle);
            if (!vehicle.root().isValid()) this.backups.broken(vehicle.root());
            item.ifPresent(dropped -> location.getWorld().dropItemNaturally(location, dropped));
        } else {
            // Holding the button counts only once, unlike with blocks
            int left = vehicle.hitsLeft();
            player.sendActionBar(
                    left == 1
                            ? this.messages.text("vehicle.break-hint")
                            : this.messages.text("vehicle.break-hint-more", left));
        }
    }

    /** Whether its driver can get out here without falling. */
    protected boolean isLow(V vehicle) {
        return true;
    }

    /** From the menu: the driver gets out first. On the region of the vehicle. */
    public void pack(Player player, V vehicle) {
        if (isRefused(player, vehicle)) return;
        List<Player> riders = vehicle.riders();
        if (riders.contains(player) && riders.size() == 1) {
            if (!isLow(vehicle)) {
                this.messages.send(player, "vehicle.menu.land-first");
                return;
            }
            if (!canPack(player, vehicle)) return;
            player.leaveVehicle();
        }
        pickUp(player, vehicle);
    }

    /** Puts an empty vehicle into the inventory. On the region of the vehicle. */
    private void pickUp(Player player, V vehicle) {
        if (isInUse(player, vehicle)) return;
        Location location = vehicle.seat().getLocation();
        Optional<ItemStack> item = remove(player, vehicle);
        item.ifPresent(packed -> WaitingItems.addTo(player, List.of(packed))
                .forEach(rest -> location.getWorld().dropItemNaturally(location, rest)));
        if (!vehicle.root().isValid()) this.backups.packed(player, vehicle.root());
    }

    /**
     * Turns an empty vehicle into its item.
     *
     * @return empty for whoever comes second, if it cannot become an item now, and in creative mode if they have one:
     *     placing did not take it away
     */
    private Optional<ItemStack> remove(Player player, V vehicle) {
        if (vehicle.isRemoved() || !vehicle.root().isValid() || !canPack(player, vehicle)) return Optional.empty();
        Location location = vehicle.seat().getLocation();
        ItemStack item = createItem(vehicle);
        dissolve(vehicle);
        vehicle.root().remove();
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_BREAK, 1f, 1f);
        boolean hasOne = !isLoaded(item)
                && player.getGameMode() == GameMode.CREATIVE
                && player.getInventory().containsAtLeast(item, 1);
        return hasOne ? Optional.empty() : Optional.of(item);
    }

    private boolean isInUse(Player player, V vehicle) {
        if (vehicle.riders().isEmpty()) return false;
        this.messages.send(player, this.texts.occupied());
        return true;
    }
    // endregion

    // region Getting in and out
    /** The first one who may drive does, others get a free seat. On the region of the vehicle. */
    void enter(Player player, V vehicle) {
        if (player.isInsideVehicle() || vehicle.isRemoved()) return;
        boolean isDriven = vehicle.driver() != null;
        if (!isDriven && this.owners.mayUse(player, vehicle)) {
            drive(player, vehicle);
            return;
        }
        Pig free = vehicle.freeSeat();
        // Without a driver it is the owner who is missing, not the seat
        if (!this.owners.mayRide(player, vehicle) || !isDriven && free == null) {
            this.owners.refuse(player, vehicle);
            return;
        }
        if (free == null) {
            this.messages.send(player, fullKey(vehicle));
            return;
        }
        if (this.boarding.seat(player, free)) this.messages.send(player, this.texts.boarded());
    }

    private void drive(Player player, V vehicle) {
        if (!this.boarding.seat(player, vehicle.seat())) return;
        if (this.owners.claim(player, vehicle)) {
            claimed(vehicle);
            this.messages.send(player, "vehicle.owner.yours");
        }
        started(player, vehicle);
    }

    /** Somebody got out: they stand next to the vehicle, not in the middle of it. On the region of the vehicle. */
    protected void left(Player player, V vehicle, Entity seat) {
        vehicle.tools().letGo(player);
        if (vehicle.isRemoved()) return;
        Location exit = vehicle.exit(seat);
        if (exit != null) this.boarding.standAt(player, exit);
    }
    // endregion
}
