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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.vehicles.UfoFlight.Controls;
import de.datenente.cyberente.space.vehicles.UfoTrip.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A flying saucer for up to four players. It stands in the world like a {@link Car}: only its root is saved. The pilot
 * flies it with W/S and A/D, with the jump key up and the sprint key down; it hovers without keys. Without a pilot it
 * sinks to the ground.
 *
 * <p>It also flies on its own to other worlds ({@link UfoTrip}): the pilot chooses one with the key for swapping hands,
 * or is asked above the sky. The {@link UfoFleet} knows where it goes and carries everybody to the other world, where
 * the UFO comes down by itself.
 *
 * <p>Runs on the seat's entity scheduler (Folia: the region owning the UFO), like a car.
 */
public final class Ufo implements Vehicle, Consumer<TaskHandle> {

    static final int STATUS_INTERVAL_TICKS = 4;
    static final int HUM_INTERVAL_TICKS = 40;
    static final int COUNTDOWN_INTERVAL_TICKS = 20;

    /** Without an answer where to fly after this many ticks, the start is called off. */
    static final int ROUTE_TIMEOUT_TICKS = 2 * UfoTrip.WARMUP_TICKS;

    /** The light below the UFO during the warm-up reaches this far down. */
    static final int BEAM_LENGTH = 6;

    /** From the feet of the seat to the top of the dome. */
    static final double HEIGHT = 2.5;

    /** A flying UFO saves its place this often. */
    static final int SAVE_INTERVAL_TICKS = 10;

    /** An empty UFO hovers this long over the void before it lands at the spawn. */
    private static final int VOID_WAIT_TICKS = 100;

    /** A UFO without pilot looks this often whether it still stands on something. */
    static final int STANDING_INTERVAL_TICKS = 20;

    /** This long without moving, and the UFO can be clicked everywhere. */
    static final int SETTLE_TICKS = 5;

    /** Places to get out (x to the left, z to the front), outside of the saucer. */
    static final float[][] EXITS = {{3.2f, 0}, {-3.2f, 0}, {0, -3.2f}, {0, 3.2f}};

    private static final Vector DOWN = new Vector(0, -1, 0);

    private final VehicleRoot root;
    private final UfoBody body;
    private final UfoServices services;
    private final UfoFleet fleet;
    private final UfoFlight flight;
    private final UfoBeam beam;
    private final CarHits hits = new CarHits();

    /** The pilot plays Bedrock and steers with the view, see {@link Car}. */
    private boolean steerByView;

    private TaskHandle task = TaskHandle.NONE;
    private Phase phase = Phase.MANUAL;
    private int phaseTicks;
    private int ticks;

    /** The angle of the underside. */
    private float spin;

    /** Where the trip goes, once the fleet has found it. */
    private @Nullable Location destination;

    /** The pilot was asked above the sky; again only after the UFO was below. */
    private boolean askedUpThere;

    /** Where the UFO was in the last tick, and for how many ticks it has not moved. */
    private Location lastPlace;

    private int stillTicks;

    /** The height in the last tick of the ascent, and for how many ticks the UFO has not risen. */
    private double lastHeight;

    private int blockedTicks;

    /** The tick since which the UFO hovers empty over the void, 0 if it does not. */
    private int overVoidSince;

    private @Nullable UUID lastPilot;

    private volatile boolean removed;

    // region Building
    private Ufo(Marker root, UfoServices services, UfoFleet fleet) {
        this.root = new VehicleRoot(root, services.platform().isFolia());
        this.services = services;
        this.fleet = fleet;
        this.beam = new UfoBeam(fleet::fallSafely);
        Location place = this.root.place();
        place.setPitch(0f);
        this.lastPlace = place;
        this.flight = new UfoFlight(place.getYaw());
        this.body = new UfoBody(place, this, fleet);
    }

    /**
     * Builds the UFO around its root. On the region of the root.
     *
     * @return the UFO, or null if another plugin did not let it spawn (nothing but the root is left)
     */
    static @Nullable Ufo build(Marker root, UfoServices services, UfoFleet fleet) {
        Ufo ufo = new Ufo(root, services, fleet);
        TaskHandle task = services.scheduler().runOnTimer(ufo.body.seat, ufo, () -> fleet.lost(ufo), 1L, 1L);
        if (task == null || !ufo.body.seat.isValid()) {
            fleet.dissolve(ufo);
            return null;
        }
        ufo.task = task;
        for (Player online : services.plugin().getServer().getOnlinePlayers()) ufo.showTo(online);
        return ufo;
    }

    @Override
    public void showTo(Player viewer) {
        if (this.removed) return;
        this.body.showTo(viewer, this.services.viewers().ufoViewOf(viewer), this.services.plugin());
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

    List<Player> passengers() {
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
    public @Nullable Location exit(Entity seat) {
        return CarExit.find(this.body.seat.getLocation(), this.flight.yaw(), EXITS);
    }

    /** Also in the air: a UFO that loads there sinks to the ground. */
    @Override
    public boolean save() {
        if (!this.body.seat.isValid()) return false;
        Location place = this.body.seat.getLocation();
        place.setYaw(this.flight.yaw());
        place.setPitch(0f);
        return this.root.moveTo(place);
    }

    /** The pilot has just got in. */
    void start(Player pilot) {
        this.steerByView = this.services.viewers().isBedrock(pilot);
        this.lastPilot = pilot.getUniqueId();
        this.beam.stop();
        sound(Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.5f);
    }

    /** Whether there is nothing below, only the void. */
    private boolean isOverVoid() {
        Location location = this.body.seat.getLocation();
        World world = location.getWorld();
        return world.getHighestBlockYAt(location.getBlockX(), location.getBlockZ()) < world.getMinHeight();
    }

    /** Whether the UFO touches the ground or water. */
    private boolean isStanding() {
        return this.body.seat.isOnGround() || gap() <= 0;
    }

    /** Blocks between the UFO and the ground below it. */
    double gap() {
        Location location = this.body.seat.getLocation();
        World world = location.getWorld();
        double open = location.getY() - (world.getHighestBlockYAt(location.getBlockX(), location.getBlockZ()) + 1);
        if (open >= 0) return open;
        // Below a roof, in a cave or under a tree: look for the floor
        double depth = location.getY() - world.getMinHeight();
        if (depth <= 0) return 0;
        RayTraceResult floor = world.rayTraceBlocks(location, DOWN, depth, FluidCollisionMode.ALWAYS, true);
        return floor == null ? depth : location.getY() - floor.getHitPosition().getY();
    }

    /** Whether there is room for the dome, this far further up. */
    private boolean freeAbove(double climb) {
        return this.body.seat.getLocation().add(0, HEIGHT + climb, 0).getBlock().isPassable();
    }

    private int leaveHeight() {
        return this.body.seat.getWorld().getMaxHeight() + UfoTrip.LEAVE_ABOVE_TOP;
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
        this.phaseTicks++;
        Player pilot = driver();
        this.body.grip(pilot, this.services.plugin());
        // Nobody in it and on the ground: only look now and then whether the ground is still there
        boolean parked = this.body.isClickable() && this.phase == Phase.MANUAL && riders().isEmpty();
        if (parked && this.ticks % STANDING_INTERVAL_TICKS > 1) return;
        if (pilot == null && this.phase != Phase.DESCENT) rest();
        else {
            switch (this.phase) {
                case MANUAL -> manual(pilot);
                case WARMUP -> warmUp(pilot);
                case ASCENT -> {
                    if (ascend(pilot)) return;
                }
                case DESCENT -> descend(pilot);
            }
        }
        move();
        settle();
        if (parked) return;
        turnUnderside();
        effects();
        if (pilot != null) {
            Consumer<Player> aboard = freeSeat() == null ? null : player -> this.fleet.pullAboard(player, this);
            this.beam.tick(pilot, this.body.seat.getLocation(), gap(), this.ticks, aboard);
        }
        if (this.ticks % SAVE_INTERVAL_TICKS == 0) save();
    }

    /** Nobody flies: down to the ground. Over the void the UFO hovers, and empty it soon lands at the spawn. */
    private void rest() {
        if (this.phase != Phase.MANUAL) enter(Phase.MANUAL);
        if (isOverVoid()) {
            this.flight.stop();
            waitOverVoid();
            return;
        }
        this.overVoidSince = 0;
        if (!isStanding()) this.flight.autopilot(UfoTrip.descent(gap()));
        // Pushes against the ground: if that is gone, the UFO is no longer standing in the next tick
        else if (this.ticks % STANDING_INTERVAL_TICKS == 0) this.flight.autopilot(-UfoTrip.MIN_DESCENT);
        else this.flight.stop();
    }

    private void waitOverVoid() {
        if (this.overVoidSince == 0 || !riders().isEmpty()) this.overVoidSince = this.ticks;
        if (this.ticks - this.overVoidSince < VOID_WAIT_TICKS) return;
        this.overVoidSince = this.ticks;
        Player last = this.lastPilot == null ? null : Bukkit.getPlayer(this.lastPilot);
        this.fleet.bringHome(
                this,
                () -> !this.removed && riders().isEmpty() && isOverVoid(),
                last == null ? List.of() : List.of(last));
    }

    /** Has the UFO stopped, it gets its hitbox; does it move, the clicks reach the blocks around it again. */
    private void settle() {
        Location place = this.body.seat.getLocation();
        boolean moved = place.distanceSquared(this.lastPlace) > 1.0E-6;
        this.lastPlace = place;
        if (moved) {
            this.stillTicks = 0;
            this.body.lift();
            return;
        }
        this.stillTicks++;
        if (this.body.isClickable() || this.stillTicks < SETTLE_TICKS) return;
        // A pilot can hover anywhere, passengers get in where the UFO has landed
        if (driver() != null && !this.body.seat.isOnGround() && gap() > UfoTrip.LANDED_GAP) return;
        this.body.stand();
        save();
    }

    private void manual(Player pilot) {
        Input input = pilot.getCurrentInput();
        boolean byKeys = !this.steerByView;
        this.flight.steer(
                new Controls(
                        input.isForward(),
                        input.isBackward(),
                        byKeys && input.isLeft(),
                        byKeys && input.isRight(),
                        input.isJump(),
                        input.isSprint()),
                -UfoTrip.descent(gap()));
        if (this.steerByView) this.flight.steerTowards(pilot.getYaw());

        boolean aboveSky = this.body.seat.getLocation().getY() >= leaveHeight();
        if (aboveSky) {
            this.flight.ceiling();
            if (!this.askedUpThere) this.fleet.choose(this, pilot);
        }
        this.askedUpThere = aboveSky;
        if (this.ticks % STATUS_INTERVAL_TICKS == 0) status(pilot);
    }

    private void warmUp(Player pilot) {
        this.flight.autopilot(UfoTrip.WARMUP_CLIMB);
        if (this.phaseTicks % COUNTDOWN_INTERVAL_TICKS == 1) {
            pilot.sendActionBar(
                    this.services.messages().text("ufo.trip.countdown", UfoTrip.secondsLeft(this.phaseTicks)));
        }
        if (this.phaseTicks < UfoTrip.WARMUP_TICKS) return;
        if (this.destination != null) {
            enter(Phase.ASCENT);
            this.lastHeight = this.body.seat.getLocation().getY();
            this.blockedTicks = 0;
            sound(Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.5f, 0.6f);
        } else if (this.phaseTicks > ROUTE_TIMEOUT_TICKS) {
            callOff(pilot, "ufo.trip.failed");
        }
    }

    /**
     * @return whether the UFO left this world
     */
    private boolean ascend(Player pilot) {
        double height = this.body.seat.getLocation().getY();
        if (height >= leaveHeight()) {
            // Folia: the root must have arrived here before it can go on
            if (this.root.isMoving() || this.destination == null) return false;
            this.fleet.depart(this, this.destination);
            return true;
        }
        // A roof or a cave ceiling: the UFO would push against it forever
        this.blockedTicks = height - this.lastHeight < UfoTrip.BLOCKED_CLIMB ? this.blockedTicks + 1 : 0;
        this.lastHeight = height;
        if (this.blockedTicks > UfoTrip.BLOCKED_TICKS) {
            callOff(pilot, "ufo.trip.blocked");
            return false;
        }
        this.flight.autopilot(UfoTrip.ascent(this.flight.climb()));
        return false;
    }

    private void descend(@Nullable Player pilot) {
        double gap = gap();
        if (!this.body.seat.isOnGround() && gap > UfoTrip.LANDED_GAP) {
            this.flight.autopilot(UfoTrip.descent(gap));
            return;
        }
        enter(Phase.MANUAL);
        this.flight.stop();
        Location location = this.body.seat.getLocation();
        location.getWorld().spawnParticle(Particle.POOF, location, 40, 1.5, 0.1, 1.5, 0.05);
        sound(Sound.BLOCK_BEACON_DEACTIVATE, 1.2f, 1.2f);
        if (pilot != null) this.services.messages().send(pilot, "ufo.trip.landed");
    }

    private void move() {
        Location place = this.body.seat.getLocation();
        // Not into the void
        if (this.flight.climb() < 0 && place.getY() <= place.getWorld().getMinHeight()) this.flight.stop();
        // Only the small seat collides: without this the riders would be pushed into the ceiling
        if (this.flight.climb() > 0 && !freeAbove(this.flight.climb())) this.flight.ceiling();
        float yaw = this.flight.yaw();
        double radians = Math.toRadians(yaw);
        Vector velocity = new Vector(
                -Math.sin(radians) * this.flight.speed(), this.flight.climb(), Math.cos(radians) * this.flight.speed());
        this.body.seat.setVelocity(velocity);
        this.body.seat.setRotation(yaw, 0f);
        this.body.moveSeats(velocity, yaw);
        this.body.pose(yaw, this.flight.tilt());
    }

    private void turnUnderside() {
        float perTick = switch (this.phase) {
            case MANUAL -> this.flight.spin();
            case WARMUP -> UfoTrip.warmupSpin(this.phaseTicks);
            case ASCENT, DESCENT -> UfoTrip.TRIP_SPIN;
        };
        this.spin = Car.wrap(this.spin + perTick);
        if (this.ticks % UfoModel.INTERPOLATION_TICKS == 0) this.body.spin(this.spin);
    }

    private void enter(Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
    }
    // endregion

    // region Trip
    /** The pilot pressed the key for trips: asks where to go, or calls the start off as long as the UFO is here. */
    void chooseOrCallOff(Player pilot) {
        switch (this.phase) {
            case MANUAL -> this.fleet.choose(this, pilot);
            case WARMUP, ASCENT -> callOff(pilot, "ufo.trip.aborted");
            case DESCENT -> {}
        }
    }

    /** Back to flying by hand; the UFO hovers where it is. */
    private void callOff(Player pilot, String messageKey) {
        enter(Phase.MANUAL);
        this.flight.stop();
        this.askedUpThere = true;
        this.services.messages().send(pilot, messageKey);
    }

    /** @return whether the UFO starts; not if it is on a trip already */
    boolean startTrip() {
        if (this.phase != Phase.MANUAL) return false;
        enter(Phase.WARMUP);
        this.destination = null;
        this.beam.stop();
        sound(Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.4f);
        return true;
    }

    /** The fleet found the way. */
    void cleared(Location target) {
        if (this.phase == Phase.WARMUP) this.destination = target;
    }

    /** The UFO has just arrived high above another world. */
    void land() {
        enter(Phase.DESCENT);
    }
    // endregion

    // region Beam
    /** The pilot clicks left. */
    void strike(Player pilot) {
        if (this.phase != Phase.MANUAL || !this.beam.strike(this.ticks)) return;
        Location place = this.body.seat.getLocation();
        UfoBeam.flash(place, gap());
        UfoBeam.hurt(pilot, place);
    }

    boolean isGrip(Entity entity) {
        return this.body.isGrip(entity);
    }

    /** The pilot clicks right. */
    void switchBeam() {
        if (this.phase != Phase.MANUAL || !this.beam.press(this.ticks)) return;
        boolean on = this.beam.mode() != UfoBeam.Mode.OFF;
        sound(on ? Sound.BLOCK_BEACON_ACTIVATE : Sound.BLOCK_BEACON_DEACTIVATE, 0.7f, 1.8f);
    }
    // endregion

    // region Effects
    private void effects() {
        Location below = this.body.seat.getLocation().add(0, 0.2, 0);
        World world = below.getWorld();
        switch (this.phase) {
            case MANUAL -> {
                if (this.ticks % HUM_INTERVAL_TICKS == 0 && driver() != null)
                    sound(Sound.BLOCK_BEACON_AMBIENT, 0.6f, 1.6f);
            }
            case WARMUP -> {
                // A beam of light that grows towards the ground
                int length = Math.max(1, BEAM_LENGTH * this.phaseTicks / UfoTrip.WARMUP_TICKS);
                for (int step = 0; step < length; step++) {
                    world.spawnParticle(Particle.END_ROD, below.clone().subtract(0, step, 0), 2, 0.5, 0.2, 0.5, 0);
                }
            }
            case ASCENT -> {
                world.spawnParticle(Particle.FIREWORK, below, 12, 0.8, 0.3, 0.8, 0.05);
                world.spawnParticle(Particle.END_ROD, below, 4, 0.6, 0.6, 0.6, 0.02);
            }
            case DESCENT -> world.spawnParticle(Particle.END_ROD, below, 3, 0.9, 0.1, 0.9, 0.01);
        }
    }

    private void sound(Sound sound, float volume, float pitch) {
        Location location = this.body.seat.getLocation();
        location.getWorld().playSound(location, sound, volume, pitch);
    }

    private void status(Player pilot) {
        long kmh = Math.round(Math.abs(this.flight.speed()) * Car.BLOCKS_PER_TICK_TO_KMH);
        long height = Math.max(0, Math.round(gap()));
        String key = switch (this.beam.mode()) {
            case OFF -> "ufo.status";
            case BOARD -> "ufo.status-board";
            case HOLD -> "ufo.status-hold";
        };
        pilot.sendActionBar(this.services.messages().text(key, kmh, height));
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
        this.task.cancel();
        this.body.remove();
    }

    @Override
    public void removeBodyLater() {
        this.removed = true;
        this.task.cancel();
        this.body.removeLater(this.services.scheduler());
    }
    // endregion
}
