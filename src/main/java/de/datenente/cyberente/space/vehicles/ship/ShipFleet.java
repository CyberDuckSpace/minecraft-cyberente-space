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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.Fleet;
import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue.Berth;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations.Destination;
import de.datenente.cyberente.space.worlds.Parachutes;
import de.datenente.cyberente.space.worlds.SafeFall;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * All spaceships of one switch in the world ({@link Fleet}) and their trips to other worlds.
 *
 * <p>The root of a ship is always in exactly one world. On a trip the pilot goes first and the root follows
 * ({@link #depart}): whatever goes wrong on the way, the ship still stands somewhere.
 */
public final class ShipFleet extends Fleet<Ship> {

    /** Higher above the ground than this, getting out would hurt. */
    static final double SAFE_GAP = 3;

    /** More than this does not fit into an item (bytes): the client gets it with every look into an inventory. */
    static final int MAX_PACKED_LOAD = 32 * 1024;

    /** After a trip only riders this close to the ship get in again. */
    private static final double MAX_BOARDING_DISTANCE = 32;

    private static final int MAX_PER_CHUNK = 4;

    private final ShipServices services;
    private final Feature feature;
    private final ShipTexts shipTexts;
    private final ShipItems items;
    private final ShipDestinations destinations;
    private final Parachutes parachutes;
    private final ShipLanding landing;

    /** Roots between two worlds: they get no body until they have arrived. */
    private final Set<UUID> travelling = ConcurrentHashMap.newKeySet();

    /**
     * @param feature the switch of the kinds in this fleet
     * @param enabled whether it is on
     */
    ShipFleet(
            ShipServices services,
            Feature feature,
            BooleanSupplier enabled,
            ShipTexts texts,
            ShipItems items,
            ShipDestinations destinations) {
        super(
                services.platform(),
                services.scheduler(),
                services.messages(),
                services.parking(),
                enabled,
                texts.fleet(),
                services.vehicle());
        this.services = services;
        this.feature = feature;
        this.shipTexts = texts;
        this.items = items;
        this.destinations = destinations;
        this.parachutes = new Parachutes(
                services.plugin(), services.scheduler(), services.vehicle().viewers()::isBedrock);
        this.landing = new ShipLanding(services.scheduler(), services.traffic(), services.queue());
    }

    ShipLanding landing() {
        return this.landing;
    }

    ShipTexts shipTexts() {
        return this.shipTexts;
    }

    // region Kind of vehicle
    @Override
    protected boolean isRoot(Marker marker) {
        return data(marker).isPresent();
    }

    private Optional<ShipData> data(Marker root) {
        return ShipTag.read(root.getPersistentDataContainer()).filter(this::isMine);
    }

    private boolean isMine(ShipData ship) {
        return ship.kind().feature() == this.feature;
    }

    @Override
    protected @Nullable Ship build(Marker root) {
        if (this.travelling.contains(root.getUniqueId())) return null;
        return data(root)
                .map(ship -> Ship.build(root, ship, this.services, this))
                .orElse(null);
    }

    /** Whether this is a ship of this fleet as an item. */
    public boolean isItem(@Nullable ItemStack item) {
        return ShipItems.read(item).filter(this::isMine).isPresent();
    }

    @Override
    protected Optional<Placement> readItem(@Nullable ItemStack used) {
        return ShipItems.read(used).filter(this::isMine).map(ship -> {
            // The item in the hand may be gone when the root is there
            ItemStack item = used.clone();
            VehicleShape shape = this.services.models().of(ship.kind()).shape();
            return new Placement(
                    root -> {
                        ShipTag.write(root, ship);
                        ShipTag.copyLoad(item.getPersistentDataContainer(), root);
                    },
                    shape);
        });
    }

    @Override
    protected ItemStack createItem(Ship ship) {
        // Everything it holds is in the root then, and nobody can reach into it any more
        ship.ability().close();
        // The boxes stay in the database, the item only knows under which name
        ShipTag.writeCargo(
                ship.root().getPersistentDataContainer(),
                ship.cargoId(),
                this.services.cargo().count(ship));
        return this.items.create(ship.data(), ship.root().getPersistentDataContainer());
    }

    @Override
    protected boolean isLoaded(ItemStack item) {
        return ShipItems.isLoaded(item);
    }

    @Override
    protected boolean canPack(Player player, Ship ship) {
        ship.ability().close();
        if (ShipTag.size(ship.root().getPersistentDataContainer()) <= MAX_PACKED_LOAD) return true;
        this.messages.send(player, "ship.too-full-to-pack");
        return false;
    }

    /** Whoever still looks into the hold has no business there any more. */
    @Override
    protected void claimed(Ship ship) {
        ship.ability().close();
    }

    @Override
    protected boolean isLow(Ship ship) {
        return ship.gap() <= SAFE_GAP;
    }

    @Override
    protected List<Location> home(World world) {
        return this.destinations.home(world);
    }

    @Override
    protected int maxPerChunk() {
        return MAX_PER_CHUNK;
    }

    @Override
    protected void started(Player pilot, Ship ship) {
        ship.start(pilot);
        boolean bedrock = this.services.viewers().isBedrock(pilot);
        this.messages.send(pilot, bedrock ? this.shipTexts.controlsBedrock() : this.shipTexts.controlsJava());
        ShipKind kind = ship.data().kind();
        String hint = kind.isPlane() ? this.services.planes().start().of(pilot).hintKey() : kind.hintKey();
        if (hint != null) this.messages.send(pilot, hint);
    }
    // endregion

    // region Getting out
    /** The ship stays; high in the air its rider is caught before the ground, like the ship itself. */
    @Override
    protected void left(Player player, Ship ship, Entity seat) {
        if (!ship.isRemoved()) ship.save();
        if (ship.isRemoved() || isLow(ship)) {
            super.left(player, ship, seat);
            return;
        }
        ship.tools().letGo(player);
        dive(player);
    }

    @Override
    public void dissolve(Ship ship) {
        List<Player> riders = ship.isRemoved() ? List.of() : ship.riders();
        boolean high = !riders.isEmpty() && !isLow(ship);
        super.dissolve(ship);
        if (high) riders.forEach(this::dive);
    }

    private void dive(Player player) {
        SafeFall.dive(this.scheduler, player, this.parachutes::open);
    }

    /** Also on the moon: its own slow falling is missing where the world change is not noticed (Folia). */
    public void fallSafely(Player player) {
        SafeFall.start(this.scheduler, player);
    }
    // endregion

    // region Choosing where to go
    /** Shows the pilot where they can fly. */
    void choose(Ship ship, Player pilot) {
        if (drivenBy(pilot) == ship) this.services.vehicle().menus().travel(pilot);
    }

    /** The pilot has chosen. On their thread, which is the region of the ship as long as they sit in it. */
    public void fly(Ship ship, Player pilot, Destination destination) {
        if (drivenBy(pilot) != ship || !ship.startTrip()) return;
        this.messages.send(pilot, "ufo.trip.heading", this.messages.raw(destination.nameKey()));
        int trip = ship.autopilot().trip();
        this.landing.reserve(
                ship.root().getUniqueId(),
                destination.spots(),
                ship.model().ground(),
                berth -> runOn(ship.seat(), () -> ship.autopilot().cleared(trip, berth), berth::release));
    }

    /**
     * Looks for free ground for an empty ship that hovers above others.
     *
     * @param places the landing places where it is, if it came on a trip
     * @param found on the region of the ship, with null if there is none
     */
    void findRefuge(Ship ship, List<Location> places, Consumer<@Nullable Berth> found) {
        Location ground = ship.place().subtract(0, ship.gap(), 0);
        List<Location> spots = new ArrayList<>(ShipLanding.around(ground));
        places.stream().filter(place -> isNear(place, ground)).forEach(spots::add);
        this.landing.reserveFree(
                ship.root().getUniqueId(),
                spots,
                ship.model().ground(),
                berth -> runOn(ship.seat(), () -> found.accept(berth), () -> {
                    if (berth != null) berth.release();
                }));
    }

    private static boolean isNear(Location place, Location other) {
        return place.getWorld().equals(other.getWorld())
                && place.distanceSquared(other) < MAX_BOARDING_DISTANCE * MAX_BOARDING_DISTANCE;
    }
    // endregion

    // region Trip
    /**
     * The ship is above the sky. Entities with riders cannot change the world: the body disappears, the pilot goes to
     * the other world (which loads the chunks there), the root follows and gets a new body, and everybody gets in
     * again. If the pilot does not arrive, the root stays here. On the region of the ship.
     *
     * @param crew everybody in the ship, in the dark
     */
    void depart(Ship ship, Player pilot, Location destination, ShipDeparture crew) {
        List<Player> passengers = ship.passengers().stream()
                .filter(passenger -> !crew.isStaying(passenger))
                .toList();
        Marker root = ship.root();
        Location from = ship.seat().getLocation();
        World world = from.getWorld();
        Location target = destination.clone();
        target.setYaw(from.getYaw());
        world.spawnParticle(Particle.END_ROD, from, 120, 1.5, 1.5, 1.5, 0.3);
        world.playSound(from, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 0.6f);

        Location rootPlace = root.getLocation();
        int chunkX = rootPlace.getBlockX() >> 4;
        int chunkZ = rootPlace.getBlockZ() >> 4;
        // Without the pilot the chunk would unload, and the root with it
        world.addPluginChunkTicket(chunkX, chunkZ, this.services.plugin());
        this.travelling.add(root.getUniqueId());
        Berth berth = ship.autopilot().handOver();
        dissolve(ship);

        Runnable release = () -> {
            this.travelling.remove(root.getUniqueId());
            this.scheduler.runAt(
                    rootPlace, () -> world.removePluginChunkTicket(chunkX, chunkZ, this.services.plugin()));
        };
        Runnable arrive = () -> {
            release.run();
            arrive(root, pilot, passengers, crew, berth);
        };
        Runnable lost = () -> {
            release.run();
            crew.cancel();
            if (berth != null) berth.release();
        };
        pilot.teleportAsync(target).whenComplete((arrived, problem) -> {
            crew.finish(pilot, Boolean.TRUE.equals(arrived));
            Runnable follow =
                    () -> root.teleportAsync(target).whenComplete((moved, trouble) -> runOn(root, arrive, lost));
            runOn(root, Boolean.TRUE.equals(arrived) ? follow : arrive, lost);
        });
    }

    /** @param otherwise if the entity is gone */
    void runOn(Entity entity, Runnable task, Runnable otherwise) {
        if (this.scheduler.runOn(entity, task, otherwise) == null) otherwise.run();
    }

    /** The root is where it stays, in the other world if everything went well. On its region. */
    private void arrive(Marker root, Player pilot, List<Player> passengers, ShipDeparture crew, @Nullable Berth berth) {
        Ship ship = load(root);
        Location place = root.getLocation();
        boolean isThere =
                ship != null && berth != null && berth.place().getWorld().equals(place.getWorld());
        if (berth != null && !isThere) berth.release();
        if (ship != null) {
            ship.autopilot().land(isThere ? berth : null);
            place.getWorld().playSound(place, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 0.9f);
            boardPilot(pilot, ship, place);
        }
        for (Player passenger : passengers) {
            passenger.teleportAsync(place).whenComplete((followed, problem) -> {
                crew.finish(passenger, Boolean.TRUE.equals(followed));
                // Switched off on the way: they sink on their own, but where the pilot is
                if (ship != null) boardPassenger(passenger, ship, place);
            });
        }
    }

    /**
     * The beam has brought a player up to the UFO. On the region of the ship.
     *
     * @return false if there is no free seat
     */
    public boolean pullAboard(Player player, Ship ship) {
        Pig seat = ship.freeSeat();
        if (seat == null || !this.boarding.seat(player, seat)) return false;
        this.messages.send(player, "ship.beamed-up");
        Player pilot = ship.driver();
        if (pilot != null) this.messages.send(pilot, "ship.beamed-up-pilot", player.getName());
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.6f);
        return true;
    }

    private void boardPilot(Player pilot, Ship ship, Location place) {
        board(pilot, ship, place, () -> ship.driver() == null ? ship.seat() : ship.freeSeat());
    }

    private void boardPassenger(Player passenger, Ship ship, Location place) {
        board(passenger, ship, place, ship::freeSeat);
    }

    /**
     * Puts a rider back into the ship.
     *
     * @param free looks for their seat, null if there is none left
     */
    private void board(Player rider, Ship ship, Location place, Supplier<@Nullable Pig> free) {
        this.scheduler.runOn(
                rider,
                () -> {
                    fallSafely(rider);
                    Location now = rider.getLocation();
                    boolean near = isNear(now, place);
                    if (!near || rider.isInsideVehicle() || rider.isDead() || ship.isRemoved()) return;
                    Pig seat = free.get();
                    if (seat != null && this.boarding.seat(rider, seat) && seat == ship.seat()) ship.start(rider);
                },
                null);
    }
    // endregion
}
