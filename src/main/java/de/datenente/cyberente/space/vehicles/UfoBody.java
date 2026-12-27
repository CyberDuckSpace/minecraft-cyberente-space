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
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The entities of a {@link Ufo}, built like a {@link CarBody}: a seat without gravity carries the pilot and the
 * displays, the passenger seats follow it. Hull and underside are separate displays, so the underside can turn. Only
 * touched on the region of the UFO.
 */
final class UfoBody {

    /** Where players click a UFO that stands: the whole saucer. */
    static final float HITBOX_WIDTH = 4.6f;

    static final float HITBOX_HEIGHT = 2.4f;

    private static final float GRIP_WIDTH = 2f;

    /** The displays ride this high above the feet of the seat; the model is moved down by it. */
    static final double RIDE_HEIGHT = CarBody.PASSENGER_HEIGHT;

    final Pig seat;
    final List<Pig> passengerSeats = new ArrayList<>();

    /** The boxes for Java players without the resource pack. */
    final List<BlockDisplay> hull;

    final List<BlockDisplay> ring;

    /** The models of the resource pack, hidden from everyone without it. */
    final ItemDisplay packHull;

    final ItemDisplay packRing;

    /** Stand-in for Bedrock players, wears the whole UFO; its underside turns by an animation of the pack. */
    final ArmorStand bedrockBody;

    private final Ufo ufo;
    private final UfoFleet fleet;

    private @Nullable Interaction hitbox;

    private @Nullable Interaction grip;
    private @Nullable UUID gripOwner;

    /** The entity yaw of the displays (kept); they turn through their transformation, see {@link CarModel#turn}. */
    private final float spawnYaw;

    private float shownYaw;
    private float shownTilt;

    // region Spawning
    UfoBody(Location location, Ufo ufo, UfoFleet fleet) {
        this.ufo = ufo;
        this.fleet = fleet;
        World world = location.getWorld();
        this.spawnYaw = location.getYaw();
        this.shownYaw = this.spawnYaw;
        this.seat = spawnSeat(world, location);
        for (Vector3f place : UfoModel.PASSENGERS) {
            this.passengerSeats.add(
                    spawnSeat(world, location.clone().add(CarBody.offset(this.spawnYaw, place.x, place.z))));
        }
        this.hull = spawnBoxes(world, location, UfoModel.HULL, UfoModel.hull(0f, 0f));
        this.ring = spawnBoxes(world, location, UfoModel.RING, UfoModel.ring(0f, 0f, 0f));
        this.packHull = spawnPackModel(world, location, UfoModel.HULL_ITEM);
        this.packRing = spawnPackModel(world, location, UfoModel.RING_ITEM);
        this.bedrockBody = CarBody.spawnBedrockBody(world, location, item(UfoModel.HULL_ITEM));
        this.bedrockBody.setVisibleByDefault(false);
        fleet.track(this.seat, ufo);
        fleet.track(this.bedrockBody, ufo);
        this.passengerSeats.forEach(passengerSeat -> fleet.track(passengerSeat, ufo));
        // Before any player gets in: the first passenger is never a player, so the client never takes control
        this.hull.forEach(this.seat::addPassenger);
        this.ring.forEach(this.seat::addPassenger);
        this.seat.addPassenger(this.packHull);
        this.seat.addPassenger(this.packRing);
        this.seat.addPassenger(this.bedrockBody);
    }

    /** A seat like the one of a car, but it hovers. */
    private static Pig spawnSeat(World world, Location location) {
        Pig seat = CarBody.spawnSeat(world, location, CarBody.STEP_HEIGHT);
        seat.setGravity(false);
        return seat;
    }

    private static List<BlockDisplay> spawnBoxes(
            World world, Location location, List<UfoModel.Part> parts, Quaternionf rotation) {
        List<BlockDisplay> displays = new ArrayList<>(parts.size());
        for (UfoModel.Part part : parts) {
            displays.add(world.spawn(location, BlockDisplay.class, display -> {
                display.setBlock(part.material().createBlockData());
                display.setTransformation(box(part, rotation));
                display.setInterpolationDuration(UfoModel.INTERPOLATION_TICKS);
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
            display.setTransformation(pack(UfoModel.hull(0f, 0f), UfoModel.hull(0f, 0f)));
            display.setInterpolationDuration(UfoModel.INTERPOLATION_TICKS);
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
    private static Transformation box(UfoModel.Part part, Quaternionf rotation) {
        return new Transformation(
                UfoModel.corner(part, RIDE_HEIGHT, rotation), rotation, new Vector3f(part.size()), new Quaternionf());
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
            interaction.setInteractionHeight(HITBOX_HEIGHT);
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
        return this.hitbox != null;
    }

    /** The UFO stands: it can be clicked everywhere. */
    void stand() {
        if (this.hitbox != null) return;
        Location place = this.seat.getLocation();
        Interaction box = place.getWorld().spawn(place, Interaction.class, interaction -> {
            interaction.setInteractionWidth(HITBOX_WIDTH);
            interaction.setInteractionHeight(HITBOX_HEIGHT);
            // The arm of the player swings
            interaction.setResponsive(true);
            interaction.setPersistent(false);
        });
        this.fleet.track(box, this.ufo);
        this.hitbox = box;
    }

    /** The UFO moves. */
    void lift() {
        if (this.hitbox == null) return;
        this.fleet.untrack(this.hitbox);
        this.hitbox.remove();
        this.hitbox = null;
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
            Vector3f place = UfoModel.PASSENGERS.get(index);
            Location target = base.clone().add(CarBody.offset(yaw, place.x, place.z));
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
        Quaternionf rotation = UfoModel.hull(turn, tilt);
        for (int index = 0; index < this.hull.size(); index++) {
            show(this.hull.get(index), box(UfoModel.HULL.get(index), rotation));
        }
        show(this.packHull, pack(rotation, rotation));
    }

    /** Puts the underside at this angle; clients turn it there smoothly. */
    void spin(float spin) {
        float turn = Car.wrap(this.shownYaw - this.spawnYaw);
        Quaternionf rotation = UfoModel.ring(turn, this.shownTilt, spin);
        for (int index = 0; index < this.ring.size(); index++) {
            show(this.ring.get(index), box(UfoModel.RING.get(index), rotation));
        }
        show(this.packRing, pack(UfoModel.hull(turn, this.shownTilt), rotation));
    }
    // endregion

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
        show(viewer, plugin, this.packRing, view == CarView.PACK);
        show(viewer, plugin, this.bedrockBody, view == CarView.BEDROCK);
    }

    private static void show(Player viewer, Plugin plugin, Entity part, boolean visible) {
        if (visible) viewer.showEntity(plugin, part);
        else viewer.hideEntity(plugin, part);
    }

    /** All entities of the UFO, the seats included. */
    List<Entity> entities() {
        List<Entity> entities = new ArrayList<>(this.hull);
        entities.addAll(this.ring);
        entities.addAll(List.of(this.packHull, this.packRing, this.bedrockBody));
        entities.addAll(this.passengerSeats);
        entities.add(this.seat);
        if (this.hitbox != null) entities.add(this.hitbox);
        if (this.grip != null) entities.add(this.grip);
        return entities;
    }

    /** Removes all entities; pilot and passengers are ejected. */
    void remove() {
        for (Entity entity : entities()) {
            if (!entity.isValid()) continue;
            entity.eject();
            entity.remove();
        }
    }

    /** The same while the chunk unloads. */
    void removeLater(TaskScheduler scheduler) {
        for (Entity entity : entities()) scheduler.runOn(entity, entity::remove, null);
    }
}
