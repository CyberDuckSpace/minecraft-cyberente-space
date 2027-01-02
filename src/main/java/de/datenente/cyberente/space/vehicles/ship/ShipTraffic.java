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

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.util.BoundingBox;

/** Who is in the way where a {@link Ship} wants to come down. On the region of the place. */
public final class ShipTraffic {

    /** Two ships stand at least this far apart, whatever their kinds. */
    static final double SHIP_DISTANCE = 7;

    private static final double CAR_HEIGHT = 2.5;

    /** Plugins that hide players mark them with this. */
    private static final String VANISHED = "vanished";

    /**
     * What stands below.
     *
     * @param top the height of its top
     * @param isVehicle not only players, who go away again
     */
    record Obstacle(double top, boolean isVehicle) {

        private static Obstacle higher(Obstacle one, Obstacle other) {
            return new Obstacle(Math.max(one.top, other.top), one.isVehicle || other.isVehicle);
        }
    }

    private final ShipModels models;
    private final Predicate<Marker> isCar;
    private final LandingQueue queue;

    /** @param isCar whether an entity is what is saved of a car or boat */
    public ShipTraffic(ShipModels models, Predicate<Marker> isCar, LandingQueue queue) {
        this.models = models;
        this.isCar = isCar;
        this.queue = queue;
    }

    /**
     * Vehicles near a place and players on it. Ships that wait for a place themselves do not count.
     *
     * @param spot on the ground
     * @param height the ship comes from there
     * @param ground half the width of the ground it needs
     */
    Optional<Obstacle> below(Location spot, double height, int ground, UUID ship) {
        double bottom = spot.getY() - ShipLanding.MAX_STEP;
        if (height <= bottom) return Optional.empty();
        BoundingBox column = new BoundingBox(
                spot.getX() - SHIP_DISTANCE,
                bottom,
                spot.getZ() - SHIP_DISTANCE,
                spot.getX() + SHIP_DISTANCE,
                height,
                spot.getZ() + SHIP_DISTANCE);
        return spot
                .getWorld()
                .getNearbyEntities(column, entity -> !entity.getUniqueId().equals(ship))
                .stream()
                .filter(Bukkit::isOwnedByCurrentRegion)
                .flatMap(entity -> obstacle(entity, spot, ground).stream())
                .reduce(Obstacle::higher);
    }

    private Optional<Obstacle> obstacle(Entity entity, Location spot, int ground) {
        double y = entity.getLocation().getY();
        if (entity instanceof Marker root) {
            OptionalDouble height = heightOf(root);
            if (height.isEmpty() || this.queue.holds(root.getUniqueId())) return Optional.empty();
            return Optional.of(new Obstacle(y + height.getAsDouble(), true));
        }
        if (!(entity instanceof Player player) || !isStanding(player)) return Optional.empty();
        double dx = Math.abs(player.getLocation().getX() - spot.getX());
        double dz = Math.abs(player.getLocation().getZ() - spot.getZ());
        return Math.max(dx, dz) > ground + 0.5
                ? Optional.empty()
                : Optional.of(new Obstacle(y + player.getHeight(), false));
    }

    private OptionalDouble heightOf(Marker root) {
        if (this.isCar.test(root)) return OptionalDouble.of(CAR_HEIGHT);
        return ShipTag.read(root.getPersistentDataContainer())
                .map(ship -> OptionalDouble.of(this.models.of(ship.kind()).height()))
                .orElse(OptionalDouble.empty());
    }

    /** Whoever still sinks from the ship above is on their way down like the ship. */
    private static boolean isStanding(Player player) {
        return isThere(player) && !player.isInsideVehicle() && !player.isDead() && player.isOnGround();
    }

    /** Neither a spectator nor hidden from the others. */
    public static boolean isThere(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && player.getMetadata(VANISHED).stream().noneMatch(MetadataValue::asBoolean);
    }
}
