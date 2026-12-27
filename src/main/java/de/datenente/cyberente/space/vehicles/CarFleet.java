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
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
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
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * All cars in the world: turns the item into a {@link Car} and back, builds the cars of loaded chunks and lets players
 * in. While cars are switched off only their roots are in the world: nobody sees them, and they are back when cars are
 * switched on again.
 */
public final class CarFleet {

    /** Until a car that lost its body or fell out of the world is built again. */
    static final long REBUILD_DELAY_TICKS = 100L;

    /** Further away from the car than this after getting out, a player was teleported by something else (blocks). */
    static final double MAX_EXIT_DISTANCE = 4;

    private static final BlockFace UP = BlockFace.UP;

    private final CarServices services;
    private final CarItem item;

    /** Whether there are cars at the moment. */
    private final BooleanSupplier enabled;

    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Cars by their root. Folia: they tick on different regions. */
    private final Map<UUID, Car> cars = new ConcurrentHashMap<>();

    /** Cars by everything players can touch: seats, hitboxes and the stand-in for Bedrock. */
    private final Map<UUID, Car> parts = new ConcurrentHashMap<>();

    /** Players being put on a seat right now, see {@link #isBoarding}. */
    private final Set<UUID> boarding = ConcurrentHashMap.newKeySet();

    public CarFleet(CarServices services, CarItem item, BooleanSupplier enabled) {
        this.services = services;
        this.item = item;
        this.enabled = enabled;
        this.scheduler = services.scheduler();
        this.messages = services.messages();
    }

    // region Registry
    /** The car this entity belongs to. */
    @Nullable Car of(Entity entity) {
        return this.parts.get(entity.getUniqueId());
    }

    /** The car this player drives. On their thread. */
    @Nullable Car drivenBy(Player player) {
        Entity vehicle = player.getVehicle();
        Car car = vehicle == null ? null : of(vehicle);
        return car == null || car.isPassengerSeat(vehicle) ? null : car;
    }

    void track(Entity part, Car car) {
        this.parts.put(part.getUniqueId(), car);
    }

    /** Seats and hitboxes come and go while the car stays. */
    void untrack(Entity part) {
        this.parts.remove(part.getUniqueId());
    }

    private void forget(Car car) {
        this.cars.remove(car.root().getUniqueId(), car);
        this.parts.values().removeIf(car::equals);
    }

    /** The pack was loaded or declined, or the client told about its mod: the player sees all cars anew. */
    void showTo(Player player) {
        for (Car car : this.cars.values()) {
            this.scheduler.runOn(car.seat(), () -> car.showTo(player), null);
        }
    }
    // endregion

    // region Loading
    /** Whether this entity is what is saved of a car. */
    boolean isRoot(Entity entity) {
        return entity instanceof Marker && this.services.tag().isCar(entity.getPersistentDataContainer());
    }

    /** Builds the car of a root, if it is not there yet. On the region of the root. */
    @Nullable Car load(Marker root) {
        if (!this.enabled.getAsBoolean() || !root.isValid()) return null;
        Car old = this.cars.get(root.getUniqueId());
        if (old != null) {
            if (old.seat().isValid() && old.root().isValid()) return old;
            dissolve(old);
        }
        Car car = Car.build(root, this.services, this);
        if (car == null) return null;
        this.cars.put(root.getUniqueId(), car);
        // Folia: switched off on another thread in the meantime
        if (!this.enabled.getAsBoolean()) hideAll();
        return car;
    }

    void loadLater(Entity root) {
        this.scheduler.runOn(root, () -> load((Marker) root), null);
    }

    /** Builds the cars of all loaded chunks: after the start and when cars are switched on. On the global region. */
    public void loadAll() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                Location place = new Location(world, chunk.getX() * 16.0, 0, chunk.getZ() * 16.0);
                this.scheduler.runAt(place, () -> loadChunk(chunk));
            }
        }
    }

    private void loadChunk(Chunk chunk) {
        if (!chunk.isLoaded() || !chunk.isEntitiesLoaded()) return;
        for (Entity entity : chunk.getEntities()) {
            if (isRoot(entity)) load((Marker) entity);
        }
    }

    /** The seat is gone: the chunk unloads, or something else removed it. Then the car is built again. */
    void lost(Car car) {
        if (car.isRemoved()) return;
        car.removeBodyLater();
        forget(car);
        this.scheduler.runOnLater(car.root(), () -> load(car.root()), null, REBUILD_DELAY_TICKS);
    }

    /** The car fell out of the world: it is back where it last stood. On its region. */
    void rebuild(Car car) {
        dissolve(car);
        this.scheduler.runOnLater(car.root(), () -> load(car.root()), null, REBUILD_DELAY_TICKS);
    }

    /** Removes everything but the root; whoever sits in the car gets out. On the region of the car. */
    void dissolve(Car car) {
        if (!car.isRemoved()) car.removeBody();
        forget(car);
    }

    /** Cars were switched off: only their roots stay in the world. */
    public void hideAll() {
        for (Car car : this.cars.values()) {
            this.scheduler.runOn(
                    car.seat(),
                    () -> {
                        car.riders().forEach(rider -> this.messages.send(rider, "vehicle.disabled"));
                        car.save();
                        dissolve(car);
                    },
                    null);
        }
    }

    /**
     * The plugin stops: driven cars save where they are. Folia: the cars belong to different regions and cannot be
     * touched from this thread; they have saved their place at most half a second ago.
     */
    public void clean() {
        if (!this.services.platform().supportsWorldEntityIteration()) return;
        for (Car car : Set.copyOf(this.cars.values())) {
            car.save();
            dissolve(car);
        }
    }
    // endregion

    // region Item
    /**
     * Places a car. On the player's thread, the block is next to them.
     *
     * @param spot where the driver's seat goes
     * @return whether the car stands there now; if not, the player knows why
     */
    boolean place(Player player, Block spot, CarData data) {
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(player, "vehicle.disabled");
            return false;
        }
        if (!spot.isPassable() || !spot.getRelative(UP).isPassable()) {
            this.messages.send(player, "vehicle.place.no-space");
            return false;
        }
        int max = this.services.settings().maxCarsPerChunk();
        if (carsIn(spot.getChunk()) >= max) {
            this.messages.send(player, "vehicle.place.chunk-full", max);
            return false;
        }
        Location location = spot.getLocation().add(0.5, 0, 0.5);
        location.setYaw(player.getYaw());
        Marker root = location.getWorld().spawn(location, Marker.class, marker -> {
            this.services.tag().write(marker.getPersistentDataContainer(), data);
            this.services.tag().writeOwner(marker.getPersistentDataContainer(), player.getUniqueId());
        });
        if (load(root) == null) {
            root.remove();
            this.messages.send(player, "vehicle.place.no-space");
            return false;
        }
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_PLACE, 1f, 1f);
        return true;
    }

    private long carsIn(Chunk chunk) {
        long count = 0;
        for (Entity entity : chunk.getEntities()) {
            if (isRoot(entity)) count++;
        }
        return count;
    }

    /** A player hits a car: after a few hits in a row it is an item again. On the region of the car. */
    void hit(Player player, Car car) {
        if (isInUse(player, car)) return;
        Location location = car.seat().getLocation();
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_HIT, 1f, 1f);
        if (player.getGameMode() == GameMode.CREATIVE || car.hit()) pickUp(player, car);
    }

    /** Turns an empty car into its item. On the region of the car: whoever comes second gets nothing. */
    void pickUp(Player player, Car car) {
        if (isInUse(player, car) || car.isRemoved() || !car.root().isValid()) return;
        Location location = car.seat().getLocation();
        ItemStack picked = this.item.create(car.data());
        dissolve(car);
        car.root().remove();
        location.getWorld().playSound(location, Sound.BLOCK_NETHERITE_BLOCK_BREAK, 1f, 1f);
        // Like with blocks: placing did not take the item away
        boolean hasOne = player.getGameMode() == GameMode.CREATIVE
                && player.getInventory().containsAtLeast(picked, 1);
        if (hasOne) return;
        player.getInventory()
                .addItem(picked)
                .values()
                .forEach(rest -> location.getWorld().dropItemNaturally(location, rest));
    }

    private boolean isInUse(Player player, Car car) {
        if (car.riders().isEmpty()) return false;
        this.messages.send(player, "vehicle.occupied");
        return true;
    }
    // endregion

    // region Getting in and out
    /** The first one in a car drives, others get a free seat. On the region of the car. */
    void enter(Player player, Car car) {
        if (player.isInsideVehicle() || car.isRemoved()) return;
        if (car.driver() == null) {
            if (!seat(player, car.seat())) return;
            car.start(player);
            this.messages.send(player, car.data().model().hasMouth() ? "vehicle.controls.bite" : "vehicle.controls");
            return;
        }
        Pig free = car.freeSeat();
        if (free == null) {
            boolean seats = !car.data().model().passengers().isEmpty();
            this.messages.send(player, seats ? "vehicle.full" : "vehicle.no-seats");
            return;
        }
        if (seat(player, free)) this.messages.send(player, "vehicle.boarded");
    }

    private boolean seat(Player player, Pig seat) {
        this.boarding.add(player.getUniqueId());
        try {
            return seat.addPassenger(player);
        } finally {
            this.boarding.remove(player.getUniqueId());
        }
    }

    /** Whether the fleet is seating this player right now: nobody else may get onto the seats. */
    boolean isBoarding(Entity entity) {
        return this.boarding.contains(entity.getUniqueId());
    }

    /** Somebody got out: they stand next to the car, not in the middle of it. On the region of the car. */
    void left(Player player, Car car, Entity seat) {
        if (car.isRemoved()) return;
        Location exit = car.exit(seat);
        if (exit == null) return;
        // After the dismount; not if they died or were teleported
        this.scheduler.runOn(
                player,
                () -> {
                    Location now = player.getLocation();
                    if (player.isDead() || player.isInsideVehicle() || now.getWorld() != exit.getWorld()) return;
                    if (now.distanceSquared(exit) > MAX_EXIT_DISTANCE * MAX_EXIT_DISTANCE) return;
                    exit.setYaw(now.getYaw());
                    exit.setPitch(now.getPitch());
                    player.teleportAsync(exit);
                },
                null);
    }
    // endregion
}
