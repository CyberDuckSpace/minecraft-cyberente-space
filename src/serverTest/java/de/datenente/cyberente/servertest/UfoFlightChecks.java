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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Marker;
import org.bukkit.persistence.PersistentDataType;

/** A UFO with a pilot: its beam with more cows than fit in, and the way down for who gets out in the air. */
final class UfoFlightChecks {

    private static final NamespacedKey UFO = new NamespacedKey("cyberente", "ufo");

    /** So many animals fit into it. */
    private static final int PLACES = 6;

    private static final int COWS = PLACES + 3;

    /** How high it flies: out of the reach of its beam. */
    private static final double HIGH = 40;

    /** What the pilot falls at once: every fourth tick it looks how fast he is. */
    private static final double STEP = 4;

    private final SpaceServerTest server;
    private final Location ground;

    UfoFlightChecks(SpaceServerTest server) {
        this.server = server;
        World main = server.getServer().getWorlds().getFirst();
        this.ground = new Location(main, 1752.5, 200, 1752.5);
    }

    void run() {
        this.server.check("a full UFO holds only one more animal, and its pilot moves it", () -> flies(this::beams));
        this.server.check("a parachute opens for who gets out of a UFO in the air", () -> flies(this::getsOut));
    }

    /** What the pilot does a bit above the place where the UFO stood. */
    private interface Flight {

        void fly(TestPlayer pilot) throws Exception;
    }

    private void flies(Flight flight) throws Exception {
        try (TestPlayer pilot = TestPlayer.joined(this.server, "UfoPilot")) {
            pilot.teleport(this.ground);
            this.server.space("disable ufo");
            pilot.act(() -> {
                lay(Material.STONE);
                return this.ground
                        .getWorld()
                        .spawn(
                                this.ground,
                                Marker.class,
                                root -> root.getPersistentDataContainer().set(UFO, PersistentDataType.BOOLEAN, true));
            });
            this.server.space("enable ufo");
            eventually(
                    () -> this.server.at(
                            this.ground,
                            () -> !this.ground
                                    .getNearbyEntitiesByType(Interaction.class, 4)
                                    .isEmpty()),
                    "nothing to click");
            try {
                pilot.act(() -> {
                    pilot.rightClick(BedrockTapChecks.hitbox(this.ground));
                    return true;
                });
                eventually(() -> pilot.act(() -> pilot.player().isInsideVehicle()), "he is not in the UFO");
                flight.fly(pilot);
            } finally {
                pilot.act(() -> {
                    ParkingHelpChecks.rises(pilot, false);
                    pilot.player().leaveVehicle();
                    return true;
                });
                this.server.at(this.ground, () -> {
                    List<Entity> left = new ArrayList<>(this.ground.getNearbyEntitiesByType(Marker.class, 20, 80, 20));
                    left.removeIf(root -> !root.getPersistentDataContainer().has(UFO));
                    left.addAll(this.ground.getNearbyEntitiesByType(Cow.class, 20, 80, 20));
                    left.forEach(Entity::remove);
                    lay(Material.AIR);
                    return true;
                });
            }
        }
    }

    private void rises(TestPlayer pilot, double height) throws Exception {
        pilot.act(() -> ParkingHelpChecks.rises(pilot, true));
        BaseChecks.patiently(() -> height(pilot) > height, "it does not rise");
        pilot.act(() -> ParkingHelpChecks.rises(pilot, false));
        // It still slows down
        Thread.sleep(1000);
    }

    private double height(TestPlayer pilot) throws Exception {
        return pilot.act(() -> pilot.player().getLocation().getY()) - this.ground.getY();
    }

    // region Beam
    private void beams(TestPlayer pilot) throws Exception {
        rises(pilot, 12);
        this.server.at(this.ground, () -> {
            fence();
            for (int i = 0; i < COWS; i++) this.ground.getWorld().spawn(this.ground, Cow.class);
            return true;
        });
        command(pilot, "beam");
        BaseChecks.patiently(() -> cows().size() == COWS - PLACES, "not " + PLACES + " cows are in it");
        BaseChecks.patiently(() -> hanging() == 1, "nobody hangs below it");
        Thread.sleep(3000);
        isTrue(hanging() == 1, hanging() + " cows hang below it");
        // Hold
        command(pilot, "beam");
        double before = highest();
        command(pilot, "down");
        command(pilot, "down");
        eventually(() -> highest() < before - 2.5, "it does not go down");
        double low = highest();
        command(pilot, "up");
        eventually(() -> highest() > low + 1, "it does not go up");
        command(pilot, "beam");
        eventually(() -> highest() < 1, "it stays in the air");
    }

    private void command(TestPlayer pilot, String word) throws Exception {
        pilot.act(() -> pilot.player().performCommand("vehicle " + word));
        Thread.sleep(300);
    }

    /** How high above the ground each of them is. */
    private List<Double> cows() throws Exception {
        return this.server.at(
                this.ground,
                () -> this.ground.getNearbyEntitiesByType(Cow.class, 10, 30, 10).stream()
                        .map(cow -> cow.getLocation().getY() - this.ground.getY())
                        .toList());
    }

    private long hanging() throws Exception {
        return cows().stream().filter(height -> height > 2).count();
    }

    private double highest() throws Exception {
        return cows().stream().mapToDouble(Double::doubleValue).max().orElse(0);
    }
    // endregion

    // region Parachute
    /** The game moves nobody whose client does not say so, so he falls in steps. */
    private void getsOut(TestPlayer pilot) throws Exception {
        rises(pilot, HIGH);
        pilot.act(() -> {
            pilot.player().leaveVehicle();
            return true;
        });
        Thread.sleep(500);
        isTrue(parachute(pilot) == 0, "it opens high in the air");
        Location place = pilot.act(() -> pilot.player().getLocation());
        while (place.getY() - this.ground.getY() > 2 * STEP && parachute(pilot) == 0) {
            place.subtract(0, STEP, 0);
            pilot.teleport(place);
            Thread.sleep(200);
        }
        eventually(() -> parachute(pilot) > 4, "no parachute");
        isTrue(height(pilot) > STEP, "only on the ground");
        // A teleport takes nobody out of it, and it holds nobody back
        pilot.teleport(this.ground.clone().add(0, 1, 0));
        this.server.at(this.ground, () -> {
            this.ground.getBlock().setType(Material.WATER);
            return true;
        });
        pilot.teleport(this.ground);
        eventually(() -> parachute(pilot) == 0, "it stays after the landing");
        eventually(
                () -> this.server.at(
                        this.ground,
                        () -> this.ground.getNearbyEntitiesByType(BlockDisplay.class, 6, 30, 6).stream()
                                .noneMatch(part -> part.getBlock().getMaterial() == Material.YELLOW_WOOL)),
                "a part of it stays");
    }

    private static long parachute(TestPlayer pilot) throws Exception {
        return pilot.act(() -> pilot.player().getPassengers().stream()
                .filter(BlockDisplay.class::isInstance)
                .count());
    }
    // endregion

    private void lay(Material type) {
        this.ground.getBlock().setType(Material.AIR);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                this.ground.getBlock().getRelative(x, -1, z).setType(type);
                if (type == Material.AIR)
                    this.ground.getBlock().getRelative(x, 0, z).setType(type);
            }
        }
    }

    /** The cows stay below the UFO. */
    private void fence() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) < 2) continue;
                this.ground.getBlock().getRelative(x, 0, z).setType(Material.OAK_FENCE);
            }
        }
    }
}
