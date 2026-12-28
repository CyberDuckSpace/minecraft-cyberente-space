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
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The entities of a {@link Ship}, built like a {@link CarBody}: a seat without gravity carries the pilot and the
 * displays, the passenger seats follow it. Hull and underside are separate displays, so the underside can turn. Only
 * touched on the region of the ship.
 */
final class ShipBody {

    private static final float GRIP_WIDTH = 2f;
    private static final float GRIP_HEIGHT = 2.4f;

    /** The displays ride this high above the feet of the seat; the model is moved down by it. */
    static final double RIDE_HEIGHT = CarBody.PASSENGER_HEIGHT;

    /** The underside of the UFO in the resource pack. */
    private static final String RING_ITEM = "cyberente:ufo_ring";

    final Pig seat;
    final List<Pig> passengerSeats = new ArrayList<>();

    /** The boxes for Java players without the resource pack. */
    final List<BlockDisplay> hull;

    final List<BlockDisplay> ring;

    /** The model of the resource pack, hidden from everyone without it. */
    final ItemDisplay packHull;

    /** Its underside; null if this kind has none. */
    final @Nullable ItemDisplay packRing;

    /** Stand-in for Bedrock players, wears the whole ship; the underside of the UFO turns by an animation of the pack. */
    final ArmorStand bedrockBody;

    private final Ship ship;
    private final ShipModel model;
    private final ShipFleet fleet;

    /** Where players click a ship that stands; empty while it moves. */
    private final List<Interaction> hitboxes = new ArrayList<>();

    private @Nullable Interaction grip;
    private @Nullable UUID gripOwner;

    /** The entity yaw of the displays (kept); they turn through their transformation, see {@link CarModel#turn}. */
    private final float spawnYaw;

    private float shownYaw;
    private float shownTilt;

    // region Spawning
    ShipBody(Location location, Ship ship, ShipFleet fleet) {
        this.ship = ship;
        this.model = ship.model();
        this.fleet = fleet;
        World world = location.getWorld();
        this.spawnYaw = location.getYaw();
        this.shownYaw = this.spawnYaw;
        this.seat = spawnSeat(world, location);
        for (Vector2f place : this.model.passengers()) {
            this.passengerSeats.add(
                    spawnSeat(world, location.clone().add(CarBody.offset(this.spawnYaw, place.x, place.y))));
        }
        String color = ship.data().color();
        String itemModel = ship.data().itemModel();
        this.hull = spawnBoxes(world, location, this.model.hull(), color);
        this.ring = spawnBoxes(world, location, this.model.ring(), color);
        this.packHull = spawnPackModel(world, location, itemModel);
        this.packRing = this.model.ring().isEmpty() ? null : spawnPackModel(world, location, RING_ITEM);
        this.bedrockBody = CarBody.spawnBedrockBody(world, location, item(itemModel));
        this.bedrockBody.setVisibleByDefault(false);
        fleet.track(this.seat, ship);
        fleet.track(this.bedrockBody, ship);
        this.passengerSeats.forEach(passengerSeat -> fleet.track(passengerSeat, ship));
        // Before any player gets in: the first passenger is never a player, so the client never takes control
        this.hull.forEach(this.seat::addPassenger);
        this.ring.forEach(this.seat::addPassenger);
        this.seat.addPassenger(this.packHull);
        if (this.packRing != null) this.seat.addPassenger(this.packRing);
        this.seat.addPassenger(this.bedrockBody);
    }

    /** A seat like the one of a car, but it hovers. */
    private static Pig spawnSeat(World world, Location location) {
        Pig seat = CarBody.spawnSeat(world, location, CarBody.STEP_HEIGHT);
        seat.setGravity(false);
        return seat;
    }

    private static List<BlockDisplay> spawnBoxes(
            World world, Location location, List<ShipModel.Part> parts, @Nullable String color) {
        Quaternionf rotation = ShipModel.hull(0f, 0f);
        List<BlockDisplay> displays = new ArrayList<>(parts.size());
        for (ShipModel.Part part : parts) {
            displays.add(world.spawn(location, BlockDisplay.class, display -> {
                display.setBlock(part.material(color).createBlockData());
                display.setTransformation(box(part, rotation));
                display.setInterpolationDuration(ShipModel.INTERPOLATION_TICKS);
                display.setPersistent(false);
                display.setRotation(location.getYaw(), 0f);
                if (part.glowing()) display.setBrightness(new Display.Brightness(15, 15));
            }));
        }
        return displays;
    }

    private static ItemDisplay spawnPackModel(World world, Location location, String itemModel) {
        return world.spawn(location, ItemDisplay.class, display -> {
            display.setItemStack(item(itemModel));
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(pack(ShipModel.hull(0f, 0f), ShipModel.hull(0f, 0f)));
            display.setInterpolationDuration(ShipModel.INTERPOLATION_TICKS);
            display.setPersistent(false);
            display.setRotation(location.getYaw(), 0f);
            display.setVisibleByDefault(false);
        });
    }

    private static ItemStack item(String itemModel) {
        return CustomItem.of(Material.PAPER).itemModel(itemModel).asItemStack();
    }
    // endregion

    // region Transformations
    private static Transformation box(ShipModel.Part part, Quaternionf rotation) {
        return new Transformation(
                ShipModel.corner(part, RIDE_HEIGHT, rotation), rotation, new Vector3f(part.size()), new Quaternionf());
    }

    /**
     * The pack models take the same rotation as the boxes: the renderer turns an item model by 180° around Y first
     * (see {@link CarModel#packTransformation}), which puts its front at +Z as well.
     *
     * @param hull where the hull is: the model hangs below the seat by it
     * @param rotation the rotation of this display (the hull's, or the underside turned further)
     */
    private static Transformation pack(Quaternionf hull, Quaternionf rotation) {
        Vector3f offset = new Vector3f(0f, CarModel.PACK_MODEL_LIFT - (float) RIDE_HEIGHT, 0f);
        return new Transformation(hull.transform(offset), rotation, new Vector3f(1f), new Quaternionf());
    }

    private static void show(Display display, Transformation transformation) {
        if (!display.isValid()) return;
        display.setInterpolationDelay(0);
        display.setTransformation(transformation);
    }
    // endregion

    // region Clicks of the pilot
    /**
     * Java players tell nobody about a right click into the air with an empty hand. So there is something around the
     * pilot that only they can click.
     */
    void grip(@Nullable Player pilot, Plugin plugin) {
        if (Objects.equals(pilot == null ? null : pilot.getUniqueId(), this.gripOwner)) return;
        if (this.grip != null) this.grip.remove();
        this.grip = null;
        this.gripOwner = null;
        if (pilot == null) return;
        this.grip = this.seat.getWorld().spawn(this.seat.getLocation(), Interaction.class, interaction -> {
            interaction.setInteractionWidth(GRIP_WIDTH);
            interaction.setInteractionHeight(GRIP_HEIGHT);
            // The arm must not swing: that would be a left click
            interaction.setResponsive(false);
            interaction.setPersistent(false);
            interaction.setVisibleByDefault(false);
        });
        this.gripOwner = pilot.getUniqueId();
        this.seat.addPassenger(this.grip);
        pilot.showEntity(plugin, this.grip);
    }

    boolean isGrip(Entity entity) {
        return entity.equals(this.grip);
    }
    // endregion

    // region Standing
    boolean isClickable() {
        return !this.hitboxes.isEmpty();
    }

    /** The ship stands: it can be clicked everywhere. */
    void stand() {
        if (isClickable()) return;
        Location place = this.ship.place();
        for (ShipModel.Click click : this.model.clicks()) {
            Location middle = place.clone().add(CarBody.offset(place.getYaw(), click.x(), click.z()));
            Interaction box = place.getWorld().spawn(middle, Interaction.class, interaction -> {
                interaction.setInteractionWidth(click.width());
                interaction.setInteractionHeight(click.height());
                // The arm of the player swings
                interaction.setResponsive(true);
                interaction.setPersistent(false);
            });
            this.fleet.track(box, this.ship);
            this.hitboxes.add(box);
        }
    }

    /** The ship moves. */
    void lift() {
        for (Interaction box : this.hitboxes) {
            this.fleet.untrack(box);
            box.remove();
        }
        this.hitboxes.clear();
    }
    // endregion

    // region Moving
    /** Moves the passenger seats along, see {@link CarBody#moveSeats}; here also up and down. */
    void moveSeats(Vector velocity, float yaw) {
        // Seats add up every block they sink and would hurt their riders with it at the next touch of the ground
        this.seat.setFallDistance(0f);
        Location base = this.seat.getLocation();
        for (int index = 0; index < this.passengerSeats.size(); index++) {
            Pig passengerSeat = this.passengerSeats.get(index);
            if (!passengerSeat.isValid()) continue;
            Vector2f place = this.model.passengers().get(index);
            Location target = base.clone().add(CarBody.offset(yaw, place.x, place.y));
            target.setYaw(yaw);
            Vector way = target.toVector().subtract(passengerSeat.getLocation().toVector());
            if (way.lengthSquared() > CarBody.MAX_SEAT_GAP * CarBody.MAX_SEAT_GAP) {
                passengerSeat.teleportAsync(target);
                continue;
            }
            passengerSeat.setFallDistance(0f);
            passengerSeat.setVelocity(way.add(velocity));
            passengerSeat.setRotation(yaw, 0f);
        }
    }

    /** Turns and leans the hull, when it changed. */
    void pose(float yaw, float tilt) {
        this.bedrockBody.setRotation(yaw, 0f);
        if (yaw == this.shownYaw && tilt == this.shownTilt) return;
        this.shownYaw = yaw;
        this.shownTilt = tilt;
        float turn = Car.wrap(yaw - this.spawnYaw);
        Quaternionf rotation = ShipModel.hull(turn, tilt);
        for (int index = 0; index < this.hull.size(); index++) {
            show(this.hull.get(index), box(this.model.hull().get(index), rotation));
        }
        show(this.packHull, pack(rotation, rotation));
    }

    /** Puts the underside at this angle; clients turn it there smoothly. */
    void spin(float spin) {
        if (this.packRing == null) return;
        float turn = Car.wrap(this.shownYaw - this.spawnYaw);
        Quaternionf rotation = ShipModel.ring(turn, this.shownTilt, spin);
        for (int index = 0; index < this.ring.size(); index++) {
            show(this.ring.get(index), box(this.model.ring().get(index), rotation));
        }
        show(this.packRing, pack(ShipModel.hull(turn, this.shownTilt), rotation));
    }
    // endregion

    /** Puts the colour on the boxes and on the models. */
    void paint(ShipData data) {
        for (int index = 0; index < this.hull.size(); index++) {
            ShipModel.Part part = this.model.hull().get(index);
            if (part.isPainted())
                this.hull.get(index).setBlock(part.material(data.color()).createBlockData());
        }
        this.packHull.setItemStack(item(data.itemModel()));
        this.bedrockBody.getEquipment().setItem(EquipmentSlot.HEAD, item(data.itemModel()));
    }

    // region Riders
    @Nullable Pig freeSeat() {
        for (Pig passengerSeat : this.passengerSeats) {
            if (passengerSeat.isValid() && passengerSeat.getPassengers().isEmpty()) return passengerSeat;
        }
        return null;
    }

    @Nullable Player pilot() {
        return rider(this.seat);
    }

    List<Player> passengers() {
        List<Player> passengers = new ArrayList<>();
        for (Pig passengerSeat : this.passengerSeats) {
            Player passenger = rider(passengerSeat);
            if (passenger != null) passengers.add(passenger);
        }
        return passengers;
    }

    private static @Nullable Player rider(Pig seat) {
        for (Entity passenger : seat.getPassengers()) {
            if (passenger instanceof Player player) return player;
        }
        return null;
    }
    // endregion

    void showTo(Player viewer, CarView view, Plugin plugin) {
        for (Display box : this.hull) show(viewer, plugin, box, view == CarView.BLOCKS);
        for (Display box : this.ring) show(viewer, plugin, box, view == CarView.BLOCKS);
        show(viewer, plugin, this.packHull, view == CarView.PACK);
        if (this.packRing != null) show(viewer, plugin, this.packRing, view == CarView.PACK);
        show(viewer, plugin, this.bedrockBody, view == CarView.BEDROCK);
    }

    private static void show(Player viewer, Plugin plugin, Entity part, boolean visible) {
        if (visible) viewer.showEntity(plugin, part);
        else viewer.hideEntity(plugin, part);
    }

    /** All entities of the ship, the seats included. */
    List<Entity> entities() {
        List<Entity> entities = new ArrayList<>(this.hull);
        entities.addAll(this.ring);
        entities.addAll(List.of(this.packHull, this.bedrockBody));
        if (this.packRing != null) entities.add(this.packRing);
        entities.addAll(this.hitboxes);
        entities.addAll(this.passengerSeats);
        entities.add(this.seat);
        if (this.grip != null) entities.add(this.grip);
        return entities;
    }

    /** Removes all entities; pilot and passengers are ejected. */
    void remove() {
        for (Entity entity : entities()) {
            // Not isValid(): that is also false for what an unloaded chunk left behind, and it would come back with the
            // chunk
            if (entity.isDead()) continue;
            entity.eject();
            entity.remove();
        }
    }

    /** The same while the chunk unloads. */
    void removeLater(TaskScheduler scheduler) {
        for (Entity entity : entities()) scheduler.runOn(entity, entity::remove, null);
    }
}
