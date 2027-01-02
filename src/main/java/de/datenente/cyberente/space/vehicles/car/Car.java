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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.vehicles.VehicleRoot;
import de.datenente.cyberente.space.vehicles.VehicleTools;
import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleInput;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.engine.Engine;
import de.datenente.cyberente.space.vehicles.engine.EngineKind;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.model.BitePose;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarView;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.model.TurretPose;
import de.datenente.cyberente.space.vehicles.weapons.ArmedVehicle;
import de.datenente.cyberente.space.vehicles.weapons.GunServices;
import de.datenente.cyberente.space.vehicles.weapons.GunSight;
import de.datenente.cyberente.space.vehicles.weapons.RocketLauncher;
import de.datenente.cyberente.space.vehicles.weapons.VehicleLaser;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * A car or a boat in the world, standing or driven.
 *
 * <p>Only its root is saved: a {@link Marker} (players and mobs never notice it) with the {@link CarData}. Everything
 * else, the {@link CarBody}, is built anew when the root loads. The root is never part of the body, so no saved player
 * and no saved chunk can contain a second car; it follows the car while that has ground below it. A car that falls out
 * of the world lands at the spawn.
 *
 * <p>The body is an invisible, AI-less baby pig (the seat, it does the physics: gravity, block
 * collision and driving up single blocks via the step height) with the {@link CarModel} block
 * displays and the driver as passengers. Passengers are positioned by the client relative to the
 * seat, so the model never lags behind the driver.
 *
 * <p>The pig is not saddled, so the client never takes control of it: the server reads the
 * driver's keys ({@link Player#getCurrentInput()}) every tick and sets speed, direction and
 * rotation. Controls: W accelerate, S brake / reverse, A/D steer, space horn, shift get out. What
 * else it can do is in its {@link VehicleTools}: in a car with a mouth space bites, and the horn is on another key.
 *
 * <p>A boat is a car that floats ({@link BoatFloat}): it has its top speed on water and crawls on land.
 *
 * <p>Bedrock drivers steer with their view instead of A/D: with touch or a controller, Geyser sets
 * left/right as soon as the stick is off center at all (no dead zone), the car would always turn.
 * The car turns towards the direction the driver looks, as fast as A/D would turn it.
 *
 * <p>Java players with the resource pack see one item display with the whole car ({@code cyberente:car_<color>})
 * instead of the block displays. Bedrock players (Geyser) cannot see displays. For them an invisible armor stand rides
 * along, wearing the item {@code cyberente:car_<color>} (base item paper) on its head. Geyser maps it
 * to a Bedrock item with an attachable from the resource pack, which draws the 3D car ({@link CarView}).
 *
 * <p>Runs on the seat's entity scheduler (Folia: the region owning the car; driver and displays
 * are passengers, so they are in the same region).
 */
public final class Car implements ArmedVehicle, Consumer<TaskHandle> {

    // Physics, per tick (20 ticks = 1 second)
    // Top speeds come from vehicle.json (CarSettings), default 0.6 = 12 blocks/s ≈ 43 km/h
    static final double ACCELERATION = 0.015;
    static final double REVERSE_ACCELERATION = 0.01;
    static final double BRAKE = 0.04;
    static final double ROLL_FRICTION = 0.008;
    /** Turning degrees per tick at full steering. */
    static final float MAX_TURN = 5f;
    /** Below this speed the steering is weaker (a standing car cannot turn). */
    static final double FULL_STEERING_SPEED = 0.15;
    /** Bedrock drivers: the car keeps its course while the view is less than this many degrees off. */
    public static final float VIEW_DEAD_ZONE = 3f;
    /** Faster than this and (almost) stopped by a wall: crash. */
    static final double CRASH_SPEED = 0.3;
    /** Moved less than this part of the expected distance in one tick: hit a wall. */
    static final double CRASH_DISTANCE_RATIO = 0.25;
    /** Below this the car counts as standing (gear N). */
    static final double STANDSTILL_SPEED = 0.001;
    /** Exhaust pipe at the rear of the model ({@link CarModel#rear()}), this high. */
    static final double EXHAUST_HEIGHT = 0.35;
    /** Blocks per tick → km/h: 20 ticks per second, 1 block = 1 m, 3.6 km/h per m/s. */
    public static final double BLOCKS_PER_TICK_TO_KMH = 20 * 3.6;

    static final int SPEEDOMETER_INTERVAL_TICKS = 4;

    /** Top speed of a boat on land: enough to get back into the water. */
    static final double BOAT_LAND_SPEED = 0.05;

    /** The brake of a car without driver. */
    static final double PARKING_BRAKE = 0.1;

    /** A driven car saves its place this often. */
    static final int SAVE_INTERVAL_TICKS = 10;

    /** A standing car looks this often whether it still stands at the same place. */
    static final int STANDING_INTERVAL_TICKS = 20;

    /** This far below the world the car is lost. */
    static final int VOID_DEPTH = 10;

    private final VehicleRoot root;
    private final CarBody body;
    private final CarServices services;
    private final CarFleet fleet;
    private final Messages messages;
    private final CarSettings settings;
    private final CarHits hits;
    private final CarLights lights;

    /** Only for models with a mouth. */
    private final @Nullable CarWeapon weapon;

    /** Only for armoured cars. */
    private final @Nullable CarTurret turret;

    /** Top speed forward on land in blocks per tick: of the model, in this world. */
    private final double topSpeed;

    private volatile CarData data;

    private TaskHandle task = TaskHandle.NONE;

    /** The driver plays Bedrock and steers with the view, see the class comment. */
    private boolean steerByView;

    private boolean standing;
    private double speed;
    private float yaw;
    private int ticks;
    private final VehicleTools tools;
    private final Engine engine;

    private @Nullable Location lastLocation;

    private double lastSpeed;

    private volatile boolean removed;

    /** Stands still whatever its driver does, see {@link LentCar#hold}. */
    private volatile boolean isHeld;

    // region Building
    private Car(Marker root, CarServices services, CarFleet fleet) {
        this.root = new VehicleRoot(root, services.platform().isFolia());
        this.services = services;
        this.fleet = fleet;
        this.messages = services.messages();
        this.settings = services.settings();
        this.data = services.tag().read(root.getPersistentDataContainer());
        Location place = this.root.place();
        this.yaw = place.getYaw();
        CarModel model = this.data.model();
        this.hits = new CarHits(model.isArmored() ? services.armored().hits() : CarHits.USUAL);
        this.weapon = model.hasMouth() ? new CarWeapon() : null;
        this.turret = model.turret() == null ? null : new CarTurret(model.turret());
        this.topSpeed = this.data.hasOwnSpeed()
                ? CarSettings.toBlocksPerTick(this.data.maxKmh())
                : this.settings.maxSpeed(model.id(), services.spaceWorld().test(root.getWorld()));
        this.body = new CarBody(place, this, services, fleet);
        this.tools = new VehicleTools(
                this,
                services.vehicle(),
                isBoat() ? ControlGroup.BOAT : ControlGroup.CAR,
                HornGroup.of(model),
                actions());
        this.engine = new Engine(
                isBoat() ? EngineKind.BOAT : EngineKind.CAR, services.vehicle().engines());
        this.lights = new CarLights(this::brightness, this.body::signal);
    }

    private List<VehicleTool> actions() {
        CarWeapon mouth = this.weapon;
        if (mouth != null) return List.of(VehicleTool.of(VehicleAction.BITE, driver -> bite(mouth)));
        CarTurret guns = this.turret;
        if (guns == null) return List.of();
        GunSight sight = new GunSight(this);
        return List.of(
                new VehicleLaser(
                                this,
                                sight,
                                VehicleLaser.Strength.ofTurret(
                                        this.services.armored().laserDamage(), guns.muzzle()))
                        .tool(),
                new RocketLauncher(this, sight, guns.rockets()).tool());
    }

    /**
     * Builds the car around its root. On the region of the root.
     *
     * @return the car, or null if another plugin did not let it spawn (nothing but the root is left)
     */
    static @Nullable Car build(Marker root, CarServices services, CarFleet fleet) {
        Car car = new Car(root, services, fleet);
        TaskHandle task = services.scheduler().runOnTimer(car.body.seat, car, () -> fleet.lost(car), 1L, 1L);
        if (task == null || !car.body.seat.isValid()) {
            fleet.dissolve(car);
            return null;
        }
        car.task = task;
        for (Player online : services.plugin().getServer().getOnlinePlayers()) car.showTo(online);
        return car;
    }
    // endregion

    // region State
    @Override
    public Marker root() {
        return this.root.marker();
    }

    @Override
    public Pig seat() {
        return this.body.seat;
    }

    public CarData data() {
        return this.data;
    }

    @Override
    public boolean isRemoved() {
        return this.removed;
    }

    /** Everybody in the car, the driver first. */
    @Override
    public List<Player> riders() {
        return this.body.riders();
    }

    @Override
    public boolean isPassengerSeat(Entity entity) {
        return this.body.isPassengerSeat(entity);
    }

    /** A free passenger seat, or null if the car is full (or has none). */
    @Override
    public @Nullable Pig freeSeat() {
        return this.body.freeSeat();
    }

    /** The first player riding the seat. */
    @Override
    public @Nullable Player driver() {
        for (Entity passenger : this.body.seat.getPassengers()) {
            if (passenger instanceof Player player) return player;
        }
        return null;
    }

    /**
     * Shows a player the look they can see ({@link CarViewers#viewOf}). On the car's region: hiding touches the tracker
     * of the hidden entity.
     */
    @Override
    public void showTo(Player viewer) {
        if (!this.removed) this.body.showTo(viewer, this.services.viewers().viewOf(viewer, this.data.model()));
    }

    /** A player hits the car; true if it falls apart now. */
    @Override
    public boolean hit() {
        return this.hits.hit(this.ticks);
    }

    @Override
    public int hitsLeft() {
        return this.hits.left();
    }

    @Override
    public Location place() {
        Location place = this.body.center();
        place.setYaw(this.yaw);
        place.setPitch(0f);
        return place;
    }

    @Override
    public Vector forward() {
        return CarBody.offset(this.yaw, 0f, 1f);
    }

    /** The turret of an armoured car aims all around, but it needs its time to turn. */
    @Override
    public Vector aim(Vector view) {
        return this.turret == null ? ArmedVehicle.super.aim(view) : this.turret.direction(this.yaw);
    }

    @Override
    public Location mount(Vector point) {
        return this.turret == null ? ArmedVehicle.super.mount(point) : this.turret.mount(place(), point);
    }

    private TurretPose turretPose() {
        return this.turret == null ? TurretPose.REST : this.turret.pose();
    }

    @Override
    public GunServices guns() {
        return this.services.guns();
    }

    /** Where somebody who sits here gets out, if there is a free place next to the car. */
    @Override
    public @Nullable Location exit(Entity seat) {
        return CarExit.find(
                this.body.center(), this.yaw, CarExit.places(this.body.model.length(), this.body.isLeft(seat)));
    }

    @Override
    public int ticks() {
        return this.ticks;
    }

    @Override
    public boolean isGrip(Entity entity) {
        return this.body.grip.is(entity);
    }

    @Override
    public VehicleTools tools() {
        return this.tools;
    }

    void hold(boolean isHeld) {
        this.isHeld = isHeld;
    }

    /** The driver has just got in. */
    void start(Player driver) {
        this.tools.take(driver);
        this.steerByView = this.services.viewers().isBedrock(driver);
        this.standing = false;
        this.body.drive();
        Location location = this.body.seat.getLocation();
        Sound sound = isBoat() ? Sound.ENTITY_BOAT_PADDLE_WATER : Sound.BLOCK_IRON_DOOR_CLOSE;
        location.getWorld().playSound(location, sound, 1f, 1.2f);
    }
    // endregion

    // region Standing
    /** Nobody drives and the car does not roll: it only has to notice when the ground below it is gone. */
    private void stand() {
        if (!this.standing) {
            this.standing = true;
            this.lastSpeed = 0;
            this.lastLocation = null;
            this.body.turn(this.yaw, BitePose.REST, turretPose(), 0);
            this.body.stand();
            save();
        }
        Vector velocity = this.body.seat.getVelocity();
        double vertical = verticalSpeed();
        if (velocity.getX() != 0 || velocity.getZ() != 0 || velocity.getY() != vertical) {
            this.body.seat.setVelocity(new Vector(0, vertical, 0));
        }
        if (this.ticks % STANDING_INTERVAL_TICKS != 0) return;
        this.body.removeEmptySeats();
        // Fallen, or pushed by a piston
        if (save()) this.body.stand();
    }

    /**
     * Moves the root to the car, but never into the air: from there it would be lost.
     *
     * @return whether the car has moved since the last time
     */
    @Override
    public boolean save() {
        Pig seat = this.body.seat;
        if (!seat.isValid() || !(seat.isOnGround() || seat.isInWater())) return false;
        Location place = seat.getLocation();
        place.setYaw(this.yaw);
        place.setPitch(0f);
        return this.root.moveTo(place);
    }
    // endregion

    // region Driving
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
        if (this.body.seat.getY() < this.root.marker().getWorld().getMinHeight() - VOID_DEPTH) {
            this.fleet.fellOut(this);
            return;
        }
        Player driver = driver();
        this.body.grip.hold(this.tools.isOwnItemInHand() ? null : driver, this.services.plugin());
        this.engine.tick(this, driver, this.speed / this.topSpeed);
        if (driver == null) this.lights.off();
        if (driver == null && this.speed == 0) {
            stand();
            return;
        }
        drive(driver);
    }

    private void drive(@Nullable Player driver) {
        Input input = driver == null ? null : driver.getCurrentInput();
        boolean forward = input != null && input.isForward();
        boolean backward = input != null && input.isBackward();
        boolean left = input != null && input.isLeft();
        boolean right = input != null && input.isRight();
        boolean jumping = input != null && input.isJump();

        Vector movement = detectCrash();
        if (driver != null) this.lights.drive(isBraking(this.speed, forward, backward));
        if (this.isHeld) this.speed = 0;
        else if (driver == null) this.speed = roll(this.speed, PARKING_BRAKE);
        else accelerate(forward, backward);
        if (this.steerByView && driver != null) {
            this.yaw = steerTowards(this.yaw, driver.getYaw(), this.speed);
        } else {
            steer(left, right);
        }
        if (this.turret != null && driver != null) this.turret.follow(driver, this.yaw);
        move();

        if (jumping) this.tools.press(driver, VehicleInput.JUMP);
        this.tools.tick();
        if (this.weapon != null && driver != null) fight(this.weapon, driver, movement);
        if (forward && hasGrip() && this.ticks % 2 == 0) exhaust();
        if (this.ticks % SAVE_INTERVAL_TICKS == 0) save();
        if (driver != null && this.ticks % SPEEDOMETER_INTERVAL_TICKS == 0) speedometer(driver);
    }

    private void fight(CarWeapon used, Player driver, Vector movement) {
        Vector forward = CarBody.offset(this.yaw, 0f, 1f);
        Location center = this.body.center();
        if (used.snaps(this.ticks)) used.bite(driver, center, forward);
        used.hitWhileDriving(driver, center, forward, movement);
    }

    private void bite(CarWeapon used) {
        if (!used.open(this.ticks)) return;
        Location center = this.body.center();
        center.getWorld().playSound(center, Sound.BLOCK_PISTON_EXTEND, 1f, 0.9f);
    }

    /** The speed after one tick without gas. */
    static double roll(double speed, double friction) {
        return speed > 0 ? Math.max(0, speed - friction) : Math.min(0, speed + friction);
    }

    /** Whether the driver slows the car down, instead of letting it roll. */
    static boolean isBraking(double speed, boolean forward, boolean backward) {
        return forward != backward && (forward ? speed < 0 : speed > 0);
    }

    void accelerate(boolean forward, boolean backward) {
        boolean hasGrip = hasGrip();
        // Every model reaches its top speed in the same time: faster models pull away faster
        double acceleration = ACCELERATION * this.topSpeed / CarSettings.DEFAULT.maxSpeed();

        if (forward && !backward) {
            if (this.speed < 0) this.speed = Math.min(0, this.speed + BRAKE);
            else if (hasGrip) this.speed += acceleration;
        } else if (backward && !forward) {
            if (this.speed > 0) this.speed = Math.max(0, this.speed - BRAKE);
            else if (hasGrip) this.speed -= REVERSE_ACCELERATION;
        } else {
            this.speed = roll(this.speed, ROLL_FRICTION);
        }

        double max = Math.min(this.topSpeed, isInElement() ? this.topSpeed : speedOutside());
        this.speed = Math.clamp(this.speed, -Math.min(max, this.settings.maxReverseSpeed()), max);
    }

    private boolean isBoat() {
        return this.data.model().isBoat();
    }

    /** Whether it is where it can drive fast: a boat in the water, a car outside of it. */
    private boolean isInElement() {
        return this.body.seat.isInWater() == isBoat();
    }

    private double speedOutside() {
        return isBoat() ? BOAT_LAND_SPEED : this.settings.maxWaterSpeed();
    }

    /** Whether the engine can push it. */
    private boolean hasGrip() {
        return this.body.seat.isOnGround() || isBoat() && this.body.seat.isInWater();
    }

    /** Gravity as always, but water carries a boat. */
    private double verticalSpeed() {
        Pig seat = this.body.seat;
        double falling = seat.getVelocity().getY();
        if (!isBoat()) return falling;
        Double surface = BoatFloat.surface(seat.getLocation());
        return surface == null ? falling : BoatFloat.rise(surface, seat.getY());
    }

    /** Like a real car: a standing car cannot turn, reversing turns the other way round. */
    void steer(boolean left, boolean right) {
        int direction = (right ? 1 : 0) - (left ? 1 : 0);
        if (direction == 0) return;
        double factor = Math.clamp(this.speed / FULL_STEERING_SPEED, -1.0, 1.0);
        this.yaw = wrap(this.yaw + direction * MAX_TURN * (float) factor);
    }

    /**
     * Turns the car towards the driver's view by at most the A/D turn of this speed, also when
     * reversing. A standing car does not turn; inside the dead zone the car keeps its course.
     */
    static float steerTowards(float yaw, float view, double speed) {
        float difference = wrap(view - yaw);
        if (Math.abs(difference) < VIEW_DEAD_ZONE) return yaw;
        float maxTurn = MAX_TURN * (float) Math.min(1.0, Math.abs(speed) / FULL_STEERING_SPEED);
        return wrap(yaw + Math.clamp(difference, -maxTurn, maxTurn));
    }

    void move() {
        double radians = Math.toRadians(this.yaw);
        Vector velocity = new Vector(-Math.sin(radians) * this.speed, verticalSpeed(), Math.cos(radians) * this.speed);
        this.body.seat.setVelocity(velocity);
        this.body.seat.setRotation(this.yaw, 0f);
        this.body.moveSeats(velocity, this.yaw);
        BitePose bite = this.weapon == null ? BitePose.REST : this.weapon.pose(this.ticks);
        this.body.turn(this.yaw, bite, turretPose(), this.speed);
    }

    /**
     * Compares the distance driven since the last tick with the speed: a wall stops the car.
     *
     * @return how far the car moved since the last tick
     */
    Vector detectCrash() {
        Location now = this.body.seat.getLocation();
        Location last = this.lastLocation;
        if (last != null && Math.abs(this.lastSpeed) > CRASH_SPEED) {
            double dx = now.getX() - last.getX();
            double dz = now.getZ() - last.getZ();
            double moved = Math.sqrt(dx * dx + dz * dz);
            if (moved < Math.abs(this.lastSpeed) * CRASH_DISTANCE_RATIO) {
                this.speed = 0;
                World world = now.getWorld();
                world.playSound(now, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 0.8f, 0.8f);
                world.spawnParticle(Particle.POOF, now.clone().add(0, 0.6, 0), 8, 0.4, 0.3, 0.4, 0.02);
            }
        }
        this.lastLocation = now;
        this.lastSpeed = this.speed;
        return last == null || last.getWorld() != now.getWorld()
                ? new Vector()
                : now.toVector().subtract(last.toVector());
    }
    // endregion

    // region Effects
    @Override
    public void setColor(String color) {
        this.data = this.data.withColor(color);
        this.services.tag().writeColor(this.root.marker().getPersistentDataContainer(), color);
        this.body.setColor(color);
    }

    @Override
    public String color() {
        return this.data.color();
    }

    @Override
    public @Nullable HornKind ownHorn() {
        return this.data.hasOwnHorn() ? this.data.horn() : null;
    }

    @Override
    public void dropOwnHorn() {
        if (!this.data.hasOwnHorn()) return;
        this.data = this.data.withHorn(CarData.USUAL_HORN);
        this.services.tag().writeHorn(this.root.marker().getPersistentDataContainer(), CarData.USUAL_HORN);
    }

    @Override
    public @Nullable UUID owner() {
        return this.services.tag().owner(this.root.marker().getPersistentDataContainer());
    }

    @Override
    public void setOwner(UUID owner) {
        this.services.tag().writeOwner(this.root.marker().getPersistentDataContainer(), owner);
    }

    @Override
    public void pack(Player player) {
        this.fleet.pack(player, this);
    }

    void exhaust() {
        Vector2f exhaust = this.body.model.exhaust();
        Location rear = this.body
                .seat
                .getLocation()
                .add(CarBody.offset(this.yaw, exhaust.x, exhaust.y))
                .add(0, EXHAUST_HEIGHT, 0);
        if (isBoat()) rear.getWorld().spawnParticle(Particle.SPLASH, rear, 6, 0.3, 0.05, 0.2, 0.1);
        else rear.getWorld().spawnParticle(Particle.SMOKE, rear, 1, 0.05, 0.05, 0.05, 0.01);
    }

    /** One block up: a car can stand in a slab or in snow. */
    private int brightness() {
        return this.body.seat.getLocation().add(0, 1, 0).getBlock().getLightLevel();
    }

    void speedometer(Player driver) {
        long kmh = Math.round(Math.abs(this.speed) * BLOCKS_PER_TICK_TO_KMH);
        String gear = this.speed < -STANDSTILL_SPEED ? "R" : this.speed > STANDSTILL_SPEED ? "D" : "N";
        driver.sendActionBar(this.messages.text("vehicle.speedometer", gear, kmh));
    }

    public static float wrap(float yaw) {
        float wrapped = yaw % 360f;
        if (wrapped >= 180f) wrapped -= 360f;
        if (wrapped < -180f) wrapped += 360f;
        return wrapped;
    }
    // endregion

    // region Removal
    /**
     * Removes the body; everybody in it is ejected. The root stays. On the car's region. Called by the fleet
     * ({@link CarFleet#dissolve}).
     */
    @Override
    public void removeBody() {
        this.removed = true;
        this.task.cancel();
        this.body.remove();
    }

    /** Like {@link #removeBody} while the chunk of the car unloads. */
    @Override
    public void removeBodyLater() {
        this.removed = true;
        this.task.cancel();
        this.body.removeLater(this.services.scheduler());
    }
    // endregion
}
