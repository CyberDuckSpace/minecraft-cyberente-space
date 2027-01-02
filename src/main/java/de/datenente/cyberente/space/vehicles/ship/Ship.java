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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.VehicleRoot;
import de.datenente.cyberente.space.vehicles.VehicleTools;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockSignal;
import de.datenente.cyberente.space.vehicles.car.Car;
import de.datenente.cyberente.space.vehicles.car.CarBody;
import de.datenente.cyberente.space.vehicles.car.CarExit;
import de.datenente.cyberente.space.vehicles.car.CarHits;
import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.engine.Engine;
import de.datenente.cyberente.space.vehicles.engine.EngineKind;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import de.datenente.cyberente.space.vehicles.weapons.ArmedVehicle;
import de.datenente.cyberente.space.vehicles.weapons.GunServices;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A spaceship or plane of any {@link ShipKind}: its shape comes from {@link ShipModels}, what only this kind can do is its
 * {@link ShipAbility}. It stands in the world like a {@link Car}: only its root is saved. The pilot flies it with W/S and
 * A/D, with the jump key up and the sprint key down; it hovers without keys. Without a pilot it sinks to the ground.
 *
 * <p>It also flies on its own to other worlds ({@link ShipAutopilot}): the pilot chooses one with the key for swapping
 * hands, or is asked above the sky. The {@link ShipFleet} knows where it goes and carries everybody to the other world,
 * where the ship comes down by itself.
 *
 * <p>Runs on the seat's entity scheduler (Folia: the region owning the ship), like a car.
 */
public final class Ship implements ArmedVehicle, Consumer<TaskHandle> {

    /** A flying ship saves its place this often. */
    static final int SAVE_INTERVAL_TICKS = 10;

    /** This long without moving, and the ship can be clicked everywhere. */
    static final int SETTLE_TICKS = 5;

    private final VehicleRoot root;
    private final ShipModel model;
    private final ShipBody body;
    private final ShipServices services;
    private final ShipFleet fleet;
    private final ShipFlight flight;
    private final ShipGround ground;
    private final ShipEffects effects;
    private final ShipAutopilot autopilot;
    private final ShipAbility ability;
    private final ShipHelm helm;
    private final ShipParking parking;
    private final VehicleTools tools;
    private final Engine engine;
    private final BedrockSignal bedrockSignal;
    private final CarHits hits = new CarHits(CarHits.USUAL);

    private ShipData data;

    private TaskHandle task = TaskHandle.NONE;
    private int ticks;

    /** Only while the ship is above the sky and everybody in it goes dark. */
    private @Nullable ShipDeparture leaving;

    /** The angle of the underside. */
    private float spin;

    /** Where the ship was in the last tick, and for how many ticks it has not moved. */
    private Location lastPlace;

    private int stillTicks;

    private volatile boolean removed;

    // region Building
    private Ship(Marker root, ShipData data, ShipServices services, ShipFleet fleet) {
        this.root = new VehicleRoot(root, services.platform().isFolia());
        this.data = data;
        boolean isPlane = data.kind().isPlane();
        this.model = services.models().of(data.kind());
        this.services = services;
        this.fleet = fleet;
        Location place = this.root.place();
        place.setPitch(0f);
        this.lastPlace = place;
        this.flight = new ShipFlight(place.getYaw(), data.kind().pace());
        this.body = new ShipBody(place, this, fleet);
        this.bedrockSignal = new BedrockSignal(this.body.bedrockBody);
        this.ground = new ShipGround(this.body.seat, this.model.height());
        this.effects = new ShipEffects(this.body.seat, this.model.engines(), isPlane);
        this.autopilot = new ShipAutopilot(this, this.flight, this.ground, this.effects);
        this.ability = data.kind().ability(this);
        this.helm = new ShipHelm(this, this.flight, this.ground);
        this.parking = new ShipParking(this, this.flight, this.ground);
        this.tools = new VehicleTools(
                this,
                services.vehicle(),
                isPlane ? ControlGroup.PLANE : ControlGroup.SHIP,
                isPlane ? HornGroup.PLANE : HornGroup.SHIP,
                actions());
        this.engine = new Engine(
                isPlane ? EngineKind.PLANE : EngineKind.SHIP, services.vehicle().engines());
    }

    /** Every ship can travel and knows where to land; planes stay in their world and have their runways. */
    private List<VehicleTool> actions() {
        List<VehicleTool> actions = new ArrayList<>(this.ability.tools());
        if (this.data.kind().isPlane()) return actions;
        actions.add(VehicleTool.of(VehicleAction.FLY, this::chooseOrCallOff));
        actions.add(VehicleTool.of(VehicleAction.PARK, this.parking::confirm).when(this.parking::isOffered));
        return actions;
    }

    /**
     * Builds the ship around its root. On the region of the root.
     *
     * @return the ship, or null if another plugin did not let it spawn (nothing but the root is left)
     */
    static @Nullable Ship build(Marker root, ShipData data, ShipServices services, ShipFleet fleet) {
        Ship ship = new Ship(root, data, services, fleet);
        TaskHandle task = services.scheduler().runOnTimer(ship.body.seat, ship, () -> fleet.lost(ship), 1L, 1L);
        if (task == null || !ship.body.seat.isValid()) {
            fleet.dissolve(ship);
            return null;
        }
        ship.task = task;
        for (Player online : services.plugin().getServer().getOnlinePlayers()) ship.showTo(online);
        return ship;
    }

    @Override
    public void showTo(Player viewer) {
        if (this.removed) return;
        this.body.showTo(viewer, this.services.viewers().shipViewOf(viewer), this.services.plugin());
    }

    @Override
    public void setColor(String color) {
        this.data = this.data.withColor(color);
        ShipTag.write(root().getPersistentDataContainer(), this.data);
        this.body.paint(this.data);
    }

    @Override
    public @Nullable String color() {
        return this.data.color();
    }

    @Override
    public @Nullable UUID owner() {
        return ShipTag.owner(root().getPersistentDataContainer());
    }

    @Override
    public void setOwner(UUID owner) {
        ShipTag.writeOwner(root().getPersistentDataContainer(), owner);
    }

    @Override
    public void pack(Player player) {
        this.fleet.pack(player, this);
    }

    @Override
    public Optional<Consumer<Player>> hold() {
        return this.ability.hold();
    }
    // endregion

    // region Who and where
    @Override
    public Marker root() {
        return this.root.marker();
    }

    @Override
    public Pig seat() {
        return this.body.seat;
    }

    public ShipData data() {
        return this.data;
    }

    ShipModel model() {
        return this.model;
    }

    public ShipServices services() {
        return this.services;
    }

    @Override
    public GunServices guns() {
        return this.services.guns();
    }

    public ShipFleet fleet() {
        return this.fleet;
    }

    public ShipAbility ability() {
        return this.ability;
    }

    @Override
    public int ticks() {
        return this.ticks;
    }

    @Override
    public Location place() {
        Location place = this.body.seat.getLocation();
        place.setYaw(this.flight.yaw());
        place.setPitch(0f);
        return place;
    }

    @Override
    public Vector forward() {
        return CarBody.offset(this.flight.yaw(), 0f, 1f);
    }

    /** What its cargo boxes are saved with in the database: stays the same when it is packed with boxes in it. */
    public UUID cargoId() {
        return ShipTag.cargo(root().getPersistentDataContainer()).orElseGet(() -> root().getUniqueId());
    }

    /** How many cargo boxes were in it when somebody last knew, see {@link ShipCargo#count}. */
    public int savedCargo() {
        return ShipTag.cargoCount(root().getPersistentDataContainer());
    }

    public void saveCargo(int count) {
        if (count != savedCargo()) ShipTag.writeCargo(root().getPersistentDataContainer(), cargoId(), count);
    }

    /** How strong its tractor beam is, and how much it takes in. */
    public BeamPower beam() {
        return this.data.kind().beam().with(this.services.beamLevels().at(this.data.beam()));
    }

    /** The levels of its beam; none as well while they do not count. */
    public Levels beamLevels() {
        return this.services.beamLevels().isOn() ? this.data.beam() : Levels.NONE;
    }

    /** The ground behind it, where it opens for cargo; the yaw points forward. Null if it only takes it from below. */
    public @Nullable Location stern() {
        Float behind = this.data.kind().stern();
        Location place = place();
        return behind == null ? null : place.add(CarBody.offset(place.getYaw(), 0f, behind));
    }

    /** How many animals and passengers are in it. */
    public int creatures() {
        return ShipTag.boxes(root().getPersistentDataContainer()).size()
                + passengers().size();
    }

    /** Whether it has landed and does not move. */
    public boolean isStanding() {
        return !this.removed && this.body.isClickable();
    }

    /** Blocks between the ship and the ground below it. */
    public double gap() {
        return this.ground.gap();
    }

    @Override
    public boolean isPassengerSeat(Entity entity) {
        return this.body.passengerSeats.contains(entity);
    }

    @Override
    public @Nullable Pig freeSeat() {
        return this.body.freeSeat();
    }

    @Override
    public @Nullable Player driver() {
        return this.body.pilot();
    }

    /** Who flew last, if they are online. */
    Optional<Player> lastPilot() {
        return Optional.ofNullable(this.tools.lastDriver()).map(Bukkit::getPlayer);
    }

    public List<Player> passengers() {
        return this.body.passengers();
    }

    @Override
    public List<Player> riders() {
        List<Player> riders = new ArrayList<>(passengers());
        Player pilot = driver();
        if (pilot != null) riders.add(pilot);
        return riders;
    }

    @Override
    public boolean hit() {
        return this.hits.hit(this.ticks);
    }

    @Override
    public int hitsLeft() {
        return this.hits.left();
    }

    @Override
    public @Nullable Location exit(Entity seat) {
        return CarExit.find(this.body.seat.getLocation(), this.flight.yaw(), this.model.exits());
    }

    /** Also in the air: a ship that loads there sinks to the ground. */
    @Override
    public boolean save() {
        return this.body.seat.isValid() && this.root.moveTo(place());
    }

    public void sound(Sound sound, float volume, float pitch) {
        this.effects.sound(sound, volume, pitch);
    }

    /** The pilot has just got in. */
    void start(Player pilot) {
        this.helm.takeOver(pilot);
        if (this.autopilot.isManual()) this.autopilot.takeOver();
        this.ability.stop();
        this.tools.take(pilot);
        this.effects.start();
    }
    // endregion

    // region Flying
    @Override
    public void accept(TaskHandle handle) {
        if (this.removed) {
            handle.cancel();
            return;
        }
        if (this.root.isGone()) {
            this.fleet.dissolve(this);
            return;
        }
        this.ticks++;
        this.services.vehicle().owners().tick(this);
        this.services.vehicle().backups().tick(this);
        this.autopilot.count();
        this.ability.watch();
        this.services.cargo().tick(this);
        this.tools.tick();
        Player pilot = driver();
        this.engine.tick(this, pilot, this.flight.effort());
        this.bedrockSignal.show(pilot == null ? BedrockSignal.NOBODY : BedrockSignal.DRIVEN);
        this.body.grip.hold(this.tools.isOwnItemInHand() ? null : pilot, this.services.plugin());
        // Nobody in it and on the ground: only look now and then whether the ground is still there
        boolean parked = this.body.isClickable() && this.autopilot.isManual() && riders().isEmpty();
        if (parked && this.ticks % ShipRest.STANDING_INTERVAL_TICKS > 1) return;
        if (steer(pilot)) return;
        move();
        settle();
        if (parked) return;
        this.spin = Car.wrap(this.spin + this.autopilot.spin());
        if (this.ticks % ShipModel.INTERPOLATION_TICKS == 0) this.body.spin(this.spin);
        this.effects.show(this.autopilot.phase(), this.autopilot.phaseTicks(), this.ticks, pilot != null, this.flight);
        if (pilot != null) this.ability.tick(pilot);
        if (this.ticks % SAVE_INTERVAL_TICKS == 0) save();
    }

    /**
     * Pilot or autopilot say where to fly.
     *
     * @return whether the ship left this world
     */
    private boolean steer(@Nullable Player pilot) {
        if (pilot == null || this.autopilot.departure() == null) stayHere();
        boolean isByHand = pilot != null && this.autopilot.isManual();
        if (!isByHand) this.parking.close();
        else if (!this.data.kind().isPlane()) this.parking.tick();
        if (pilot == null && !this.autopilot.isOnItsWayDown()) {
            this.autopilot.rest();
            return false;
        }
        if (pilot != null && this.autopilot.yieldsToKeys() && this.helm.isTakingOver(pilot)) this.autopilot.takeOver();
        if (this.autopilot.isManual()) {
            this.helm.steer(pilot);
            return false;
        }
        this.helm.letGo();
        Location destination = this.autopilot.departure();
        if (pilot != null && destination != null && isReadyToLeave(destination)) return leave(pilot, destination);
        this.autopilot.fly(pilot, this.body.seat.getLocation().getY());
        return false;
    }

    private boolean isReadyToLeave(Location destination) {
        if (this.leaving == null) {
            this.leaving = new ShipDeparture(this.services.fade(), riders(), destination);
        }
        // Folia: the root must have arrived here before it can go on
        return this.leaving.isReady() && !this.root.isMoving();
    }

    private boolean leave(Player pilot, Location destination) {
        ShipDeparture crew = this.leaving;
        if (crew.isStaying(pilot)) {
            stayHere();
            this.autopilot.callOff(pilot, "ufo.trip.aborted");
            return false;
        }
        this.leaving = null;
        crew.leaveWith(riders());
        this.fleet.depart(this, pilot, destination, crew);
        return true;
    }

    /** It does not leave this world, or not yet. */
    private void stayHere() {
        if (this.leaving == null) return;
        this.leaving.cancel();
        this.leaving = null;
    }

    private void move() {
        // Not into the void
        if (this.flight.climb() < 0 && this.ground.isAtBottom())
            this.flight.bottom(this.data.kind().isPlane());
        // Only the small seat collides: without this the riders would be pushed into the ceiling
        if (this.flight.climb() > 0 && !this.ground.freeAbove(this.flight.climb())) this.flight.ceiling();
        float yaw = this.flight.yaw();
        Vector velocity =
                forward().multiply(this.flight.speed()).add(this.flight.drift()).setY(this.flight.climb());
        if (this.data.kind().isPlane()) this.helm.keepInside(velocity);
        this.body.seat.setVelocity(velocity);
        this.body.seat.setRotation(yaw, 0f);
        this.body.moveSeats(velocity, yaw);
        this.body.pose(yaw, this.flight.tilt());
    }

    /** Has the ship stopped, it gets its hitbox; does it move, the clicks reach the blocks around it again. */
    private void settle() {
        Location place = place();
        boolean turned = this.model.turnsClicks() && place.getYaw() != this.lastPlace.getYaw();
        boolean moved = turned || place.distanceSquared(this.lastPlace) > 1.0E-6;
        this.lastPlace = place;
        if (moved) {
            this.stillTicks = 0;
            this.body.lift();
            return;
        }
        this.stillTicks++;
        if (this.body.isClickable() || this.stillTicks < SETTLE_TICKS) return;
        // A pilot can hover anywhere, passengers get in where the ship has landed
        if (driver() != null && !this.ground.isLanded()) return;
        this.body.stand();
        save();
    }
    // endregion

    // region Trip
    /** The pilot pressed the key for trips: asks where to go, or calls the start off as long as the ship is here. */
    void chooseOrCallOff(Player pilot) {
        switch (this.autopilot.phase()) {
            case MANUAL -> this.fleet.choose(this, pilot);
            case WARMUP, ASCENT -> this.autopilot.callOff(pilot, "ufo.trip.aborted");
            case PARKING, DESCENT, WAITING -> {
                if (!this.autopilot.yieldsToKeys()) return;
                this.autopilot.takeOver();
                this.fleet.choose(this, pilot);
            }
        }
    }

    /** @return whether the ship starts; not if it is on a trip already */
    boolean startTrip() {
        if (!this.autopilot.start()) return false;
        this.ability.stop();
        return true;
    }

    /** The pilot has confirmed it: from here on the ship lands by itself, until they press another key. */
    void park(Player pilot, LandingQueue.Berth berth) {
        this.ability.stop();
        this.helm.handOver(pilot);
        this.autopilot.park(berth);
        sound(Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.7f);
    }

    ShipParking parking() {
        return this.parking;
    }

    public ShipAutopilot autopilot() {
        return this.autopilot;
    }
    // endregion

    // region Tools of the pilot
    /** On a trip they can only call it off. */
    @Override
    public boolean canUse(VehicleAction action) {
        return action == VehicleAction.FLY || action == VehicleAction.MENU || this.autopilot.isInHand();
    }

    @Override
    public boolean isGrip(Entity entity) {
        return this.body.grip.is(entity);
    }

    @Override
    public VehicleTools tools() {
        return this.tools;
    }
    // endregion

    // region Removal
    @Override
    public boolean isRemoved() {
        return this.removed;
    }

    @Override
    public void removeBody() {
        this.removed = true;
        this.ability.close();
        this.services.cargo().gone(this);
        this.autopilot.close();
        stayHere();
        this.task.cancel();
        this.body.remove();
    }

    @Override
    public void removeBodyLater() {
        this.removed = true;
        this.ability.close();
        this.services.cargo().gone(this);
        this.autopilot.close();
        stayHere();
        this.task.cancel();
        this.body.removeLater(this.services.scheduler());
    }
    // endregion
}
