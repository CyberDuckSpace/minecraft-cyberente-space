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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.utils.CustomItem;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * Everything of a {@link Car} that can be seen or touched: the seat (does the physics), the displays, the stand-in for
 * Bedrock players, the passenger seats and the hitboxes. None of it is saved, a car builds it anew each time its chunk
 * loads. Only touched on the car's region.
 */
final class CarBody {

    /** Height of the passenger seat of a baby pig: vanilla pig 0.86875 × baby scale 0.5. */
    static final double BABY_PIG_PASSENGER_HEIGHT = 0.86875 * 0.5;
    /**
     * The driver sits this much higher than on a plain baby pig. Done by scaling the seat pig, the
     * passenger seat grows with it; the model is moved down by the same amount.
     */
    static final double SEAT_RAISE = 0.2;

    static final double SEAT_SCALE = 1.0 + SEAT_RAISE / BABY_PIG_PASSENGER_HEIGHT;
    /**
     * Passenger height of the scaled seat: the displays ride there, the model is moved down by it
     * so its wheels touch the ground. Computed, not measured: right after mounting, the server
     * still reports the spawn position of the displays, a measurement gave 0 and lifted the
     * model by the whole seat height (the car floated, the driver sat too low in it).
     */
    static final double PASSENGER_HEIGHT = BABY_PIG_PASSENGER_HEIGHT * SEAT_SCALE;

    /** Drives up single blocks without jumping, like a horse. */
    static final double STEP_HEIGHT = 1.0;

    /** A boat stays in the water instead of driving up the shore. */
    static final double BOAT_STEP_HEIGHT = 0.0;

    /** A passenger seat further than this from its place is teleported there (blocks). */
    static final double MAX_SEAT_GAP = 3.0;

    /** Two square hitboxes, one for the front and one for the rear, cover a standing car. */
    static final float HITBOX_WIDTH = 1.7f;

    static final float HITBOX_HEIGHT = 1.5f;

    private final CarServices services;

    private final Car car;

    /** Knows every entity of the car that can be touched, see {@link CarFleet#of}. */
    private final CarFleet fleet;

    final Pig seat;
    final DriverGrip grip;
    final CarModel model;
    final List<BlockDisplay> parts;

    /** The displays of the body, repainted by {@link #setColor}. */
    final List<BlockDisplay> bodyParts;

    /** Seats for passengers, moved along with the car every tick; a place without a seat is null. */
    private final @Nullable Pig[] passengerSeats;

    /** Where players click a standing car. */
    private final List<Interaction> hitboxes = new ArrayList<>();

    /** The whole car as one item model for Java players with the resource pack, hidden from everyone else. */
    final ItemDisplay packBody;

    /** Next to {@link #packBody}, only for armoured cars. */
    private final @Nullable PackTurret packTurret;

    /** Stand-in body for Bedrock players (wears the car model), hidden from everyone else. */
    final ArmorStand bedrockBody;

    private final BedrockSignal bedrockSignal;

    /** The own entity some Bedrock players see instead of the stand-in, only for the battle car. */
    private final @Nullable BedrockCarEntity bedrockCar;

    /** The entity yaw of the displays (kept); they turn through their transformation, see {@link CarModel#move}. */
    final float spawnYaw;

    private final double stepHeight;

    private String color;

    /** The yaw, the mouth and the turret the displays show right now. */
    private float shownYaw;

    private BitePose shownBite = BitePose.REST;
    private TurretPose shownTurret = TurretPose.REST;

    // region Spawning
    /**
     * Spawns the parts and puts them together, standing at a place.
     *
     * @param location where the driver sits
     */
    CarBody(Location location, Car car, CarServices services, CarFleet fleet) {
        World world = location.getWorld();
        this.services = services;
        this.car = car;
        this.fleet = fleet;
        this.model = car.data().model();
        this.color = car.data().color();
        this.spawnYaw = location.getYaw();
        this.shownYaw = this.spawnYaw;
        this.passengerSeats = new Pig[this.model.passengers().size()];
        this.stepHeight = this.model.isBoat() ? BOAT_STEP_HEIGHT : STEP_HEIGHT;
        this.seat = spawnSeat(world, location, this.stepHeight);
        this.grip = new DriverGrip(this.seat);
        this.bodyParts = new ArrayList<>();
        this.parts =
                this.model.spawn(world, location, CarColors.BLOCKS.get(this.color), PASSENGER_HEIGHT, this.bodyParts);
        this.packBody = spawnPackBody(world, location, this.model, this.color);
        this.packTurret =
                this.model.isArmored() ? new PackTurret(location, this.model, this.color, PASSENGER_HEIGHT) : null;
        this.bedrockBody = BedrockStand.spawn(world, location, carItem(this.model, this.color, 0f));
        this.bedrockBody.setVisibleByDefault(false);
        this.bedrockSignal = new BedrockSignal(this.bedrockBody);
        this.bedrockCar = this.model.hasMouth()
                ? new BedrockCarEntity(services.plugin(), services.bedrockEntities(), this.color, this::replaced)
                : null;
        fleet.track(this.seat, car);
        fleet.track(this.bedrockBody, car);
        // Before any player gets in: the first passenger is never a player, so the client never takes control
        this.parts.forEach(this.seat::addPassenger);
        this.seat.addPassenger(this.packBody);
        if (this.packTurret != null) this.packTurret.displays().forEach(this.seat::addPassenger);
        this.seat.addPassenger(this.bedrockBody);
    }

    /** The model of the resource pack; shown only to Java players who have the pack ({@link #showTo}). */
    private static ItemDisplay spawnPackBody(World world, Location location, CarModel model, String color) {
        return world.spawn(location, ItemDisplay.class, display -> {
            display.setItemStack(packItem(model, color));
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(CarModel.packTransformation(PASSENGER_HEIGHT, model.driver(), 0f));
            display.setInterpolationDuration(CarModel.TURN_INTERPOLATION_TICKS);
            display.setPersistent(false);
            display.setRotation(location.getYaw(), 0f);
            display.setVisibleByDefault(false);
        });
    }

    /**
     * An invisible baby pig as seat: the driver's seat carries the car, the passenger seats follow it. Not
     * setAI(false): mobs without AI are not moved at all (no travel, velocity and gravity are ignored), the car would
     * stand still. Unaware mobs keep their physics, they only run no goals of their own.
     */
    static Pig spawnSeat(World world, Location location, double step) {
        return world.spawn(location, Pig.class, pig -> {
            pig.setBaby();
            pig.setAgeLock(true);
            pig.setAware(false);
            pig.setSilent(true);
            pig.setInvulnerable(true);
            pig.setInvisible(true);
            pig.setCollidable(false);
            pig.setPersistent(false);
            // Does not count as an animal, or a car park would keep animals from spawning
            pig.setRemoveWhenFarAway(false);
            AttributeInstance stepHeight = pig.getAttribute(Attribute.STEP_HEIGHT);
            if (stepHeight != null) stepHeight.setBaseValue(step);
            AttributeInstance scale = pig.getAttribute(Attribute.SCALE);
            if (scale != null) scale.setBaseValue(SEAT_SCALE);
        });
    }

    /** What {@link #packBody} shows with a shut mouth. */
    private static ItemStack packItem(CarModel model, String color) {
        return carItem(model, color, model.isArmored() ? PackTurret.TURRET_APART : 0f);
    }

    /**
     * The car item of the resource pack (item display and Bedrock stand-in), see {@link CarModel#itemModel}.
     *
     * @param signal the mouth ({@link BitePose#signal}) or {@link PackTurret#TURRET_APART}; other models ignore it
     */
    private static ItemStack carItem(CarModel model, String color, float signal) {
        CustomItem item = CustomItem.of(Material.PAPER).itemModel(model.itemModel(color));
        return (signal > 0 ? item.customModelData(signal) : item).asItemStack();
    }
    // endregion

    // region Standing and driving
    /** Somebody drives: passengers can get in, and clicks reach the blocks around the car again. */
    void drive() {
        removeHitboxes();
        for (int index = 0; index < this.passengerSeats.length; index++) {
            if (isUsable(this.passengerSeats[index])) continue;
            Location place = this.seat.getLocation().add(seatOffset(index, this.shownYaw));
            Pig passengerSeat = spawnSeat(place.getWorld(), place, this.stepHeight);
            this.fleet.track(passengerSeat, this.car);
            this.passengerSeats[index] = passengerSeat;
        }
    }

    /** Nobody drives: the car can be clicked everywhere, seats without a passenger are gone. */
    void stand() {
        removeEmptySeats();
        removeHitboxes();
        Vector2f driver = this.model.driver();
        float reach = Math.max(0f, (this.model.length() - HITBOX_WIDTH) / 2);
        for (float z : new float[] {reach, -reach}) {
            Location place = this.seat.getLocation().add(offset(this.shownYaw, -driver.x, z - driver.y));
            Interaction hitbox = place.getWorld().spawn(place, Interaction.class, interaction -> {
                interaction.setInteractionWidth(HITBOX_WIDTH);
                interaction.setInteractionHeight(HITBOX_HEIGHT);
                // The arm of the player swings
                interaction.setResponsive(true);
                interaction.setPersistent(false);
            });
            this.fleet.track(hitbox, this.car);
            this.hitboxes.add(hitbox);
        }
    }

    private void removeHitboxes() {
        this.hitboxes.forEach(this::discard);
        this.hitboxes.clear();
    }

    void removeEmptySeats() {
        for (int index = 0; index < this.passengerSeats.length; index++) {
            Pig passengerSeat = this.passengerSeats[index];
            if (passengerSeat == null || !passengerSeat.getPassengers().isEmpty()) continue;
            discard(passengerSeat);
            this.passengerSeats[index] = null;
        }
    }

    private void discard(Entity part) {
        this.fleet.untrack(part);
        if (part.isValid()) part.remove();
    }

    private static boolean isUsable(@Nullable Pig passengerSeat) {
        return passengerSeat != null && passengerSeat.isValid();
    }

    /** A free passenger seat, or null if the car is full (or has none). */
    @Nullable Pig freeSeat() {
        for (Pig passengerSeat : this.passengerSeats) {
            if (isUsable(passengerSeat) && passengerSeat.getPassengers().isEmpty()) return passengerSeat;
        }
        return null;
    }

    /** All players in the car, the driver first. */
    List<Player> riders() {
        List<Player> riders = new ArrayList<>();
        addRiders(this.seat, riders);
        for (Pig passengerSeat : this.passengerSeats) {
            if (passengerSeat != null) addRiders(passengerSeat, riders);
        }
        return riders;
    }

    private static void addRiders(Pig seat, List<Player> riders) {
        for (Entity passenger : seat.getPassengers()) {
            if (passenger instanceof Player player) riders.add(player);
        }
    }

    boolean isPassengerSeat(Entity entity) {
        for (Pig passengerSeat : this.passengerSeats) {
            if (entity.equals(passengerSeat)) return true;
        }
        return false;
    }

    /** Whether this seat is on the left side of the car, where one gets out to the left. */
    boolean isLeft(Entity seat) {
        for (int index = 0; index < this.passengerSeats.length; index++) {
            if (seat.equals(this.passengerSeats[index]))
                return this.model.passengers().get(index).x > 0;
        }
        return this.model.driver().x > 0;
    }
    // endregion

    // region Moving
    /** A place relative to the car (x to the left, z to the front) as world offset at this yaw. */
    static Vector offset(float yaw, float x, float z) {
        double radians = Math.toRadians(yaw);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vector(x * cos - z * sin, 0, x * sin + z * cos);
    }

    private Vector seatOffset(int index, float yaw) {
        Vector2f place = this.model.passengerOffset(index);
        return offset(yaw, place.x, place.y);
    }

    /** The middle of the car on the ground. */
    Location center() {
        Vector2f driver = this.model.driver();
        return this.seat.getLocation().add(offset(this.shownYaw, -driver.x, -driver.y));
    }

    /**
     * Moves every passenger seat to its place next to where the driver's seat will be after this tick: the velocity
     * is the way there (the seat moves by it in its own tick, like the driver's seat). No teleport each tick: Folia
     * allows only asynchronous ones. A seat stuck far away (wall, chunk edge) is teleported with its passenger.
     */
    void moveSeats(Vector velocity, float yaw) {
        Location base = this.seat.getLocation();
        for (int index = 0; index < this.passengerSeats.length; index++) {
            Pig passengerSeat = this.passengerSeats[index];
            if (!isUsable(passengerSeat)) continue;
            Location target = base.clone().add(seatOffset(index, yaw));
            target.setYaw(yaw);
            Vector way = target.toVector().subtract(passengerSeat.getLocation().toVector());
            if (way.lengthSquared() > MAX_SEAT_GAP * MAX_SEAT_GAP) {
                // Teleports keep the passengers (Paper)
                passengerSeat.teleportAsync(target);
                continue;
            }
            passengerSeat.setVelocity(way.add(velocity));
            passengerSeat.setRotation(yaw, 0f);
        }
    }

    /**
     * Turns the displays to the yaw of the car and moves the mouth and the turret.
     *
     * @param speed blocks per tick, below 0 = backwards
     */
    void turn(float yaw, BitePose bite, TurretPose turret, double speed) {
        float turn = Car.wrap(yaw - this.spawnYaw);
        boolean moves = yaw != this.shownYaw || !bite.equals(this.shownBite);
        if (moves || !turret.equals(this.shownTurret)) {
            // While only the turret turns, the rest of the car costs no packets
            this.model.move(this.parts, PASSENGER_HEIGHT, turn, bite, turret, !moves);
            if (this.packTurret != null) this.packTurret.move(turn, turret);
            this.shownTurret = turret;
        }
        if (moves) {
            if (this.packBody.isValid()) {
                this.packBody.setInterpolationDelay(0);
                this.packBody.setTransformation(
                        CarModel.packTransformation(PASSENGER_HEIGHT, this.model.driver(), turn));
                if (bite.signal() != this.shownBite.signal()) {
                    this.packBody.setItemStack(carItem(this.model, this.color, bite.signal()));
                }
            }
            this.shownYaw = yaw;
            this.shownBite = bite;
        }
        this.bedrockBody.setRotation(yaw, 0f);
        if (this.bedrockCar != null) this.bedrockCar.move(yaw, speed, !bite.equals(BitePose.REST));
    }

    /** What only the look for Bedrock has to be told, see {@link BedrockSignal}. */
    void signal(int state) {
        this.bedrockSignal.show(state);
        if (this.bedrockCar != null) this.bedrockCar.signal(state);
    }
    // endregion

    // region Look
    void showTo(Player viewer, CarView view) {
        Plugin plugin = this.services.plugin();
        boolean blocks = view == CarView.BLOCKS;
        this.parts.forEach(part -> show(viewer, plugin, part, blocks));
        boolean pack = view == CarView.PACK || view == CarView.MOD;
        show(viewer, plugin, this.packBody, pack);
        if (this.packTurret != null) this.packTurret.displays().forEach(part -> show(viewer, plugin, part, pack));
        boolean bedrock = view == CarView.BEDROCK;
        if (this.bedrockCar != null) {
            if (bedrock) this.bedrockCar.showTo(viewer, this.seat, this.shownYaw);
            else this.bedrockCar.hideFrom(viewer);
        }
        show(viewer, plugin, this.bedrockBody, bedrock && !hasBedrockCar(viewer.getUniqueId()));
    }

    private boolean hasBedrockCar(UUID viewer) {
        return this.bedrockCar != null && this.bedrockCar.isSeenBy(viewer);
    }

    /** This Bedrock player sees the own entity: only now the stand-in may go. On any thread. */
    private void replaced(UUID player) {
        Plugin plugin = this.services.plugin();
        this.services
                .scheduler()
                .runOn(
                        this.seat,
                        () -> {
                            Player viewer = plugin.getServer().getPlayer(player);
                            if (viewer == null || !hasBedrockCar(player)) return;
                            viewer.hideEntity(plugin, this.bedrockBody);
                            this.bedrockCar.refresh();
                        },
                        null);
    }

    private static void show(Player viewer, Plugin plugin, Entity part, boolean visible) {
        if (visible) viewer.showEntity(plugin, part);
        else viewer.hideEntity(plugin, part);
    }

    /** Repaints the block displays, the pack model and the Bedrock item. */
    void setColor(String newColor) {
        this.color = newColor;
        Material block = CarColors.BLOCKS.get(newColor);
        for (BlockDisplay part : this.bodyParts) {
            if (part.isValid()) part.setBlock(block.createBlockData());
        }
        ItemStack item = carItem(this.model, newColor, 0f);
        if (this.packBody.isValid()) this.packBody.setItemStack(packItem(this.model, newColor));
        if (this.packTurret != null) this.packTurret.setColor(newColor);
        this.bedrockBody.getEquipment().setItem(EquipmentSlot.HEAD, item);
        if (this.bedrockCar != null) this.bedrockCar.paint(newColor);
    }
    // endregion

    // region Removal
    private List<Entity> all() {
        List<Entity> all = new ArrayList<>(this.parts);
        all.add(this.packBody);
        if (this.packTurret != null) all.addAll(this.packTurret.displays());
        all.add(this.bedrockBody);
        Entity carrier = this.bedrockCar == null ? null : this.bedrockCar.close();
        if (carrier != null) all.add(carrier);
        all.addAll(this.hitboxes);
        all.addAll(this.grip.entities());
        for (Pig passengerSeat : this.passengerSeats) {
            if (passengerSeat != null) all.add(passengerSeat);
        }
        all.add(this.seat);
        return all;
    }

    /** Removes all entities; driver and passengers are ejected. */
    void remove() {
        for (Entity entity : all()) {
            // Not isValid(): that is also false for what an unloaded chunk left behind, and it would come back with the
            // chunk
            if (entity.isDead()) continue;
            if (entity instanceof Pig) entity.eject();
            entity.remove();
        }
    }

    /** Like {@link #remove} in the next tick: while a chunk unloads, its entities must be left alone. */
    void removeLater(TaskScheduler scheduler) {
        for (Entity entity : all()) {
            scheduler.runOn(entity, entity::remove, null);
        }
    }
    // endregion
}
