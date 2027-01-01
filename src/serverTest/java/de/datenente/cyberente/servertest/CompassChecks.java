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

import de.datenente.cyberente.space.features.Feature;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Pig;
import org.bukkit.persistence.PersistentDataType;

/** Where a compass points when nobody has chosen a destination. */
final class CompassChecks {

    private static final int TURNS = 12;

    /** The middle of the station and where people arrive there. */
    private static final int STATION = 64;

    private final SpaceServerTest server;

    CompassChecks(SpaceServerTest server) {
        this.server = server;
    }

    void station(String moon) {
        this.server.check("without a destination a compass shows the main base, and stays still in a vehicle", () -> {
            World world = this.server.onServer(() -> SpaceServerTest.world(moon));
            int[] mark = this.server.onServer(() -> world.getPersistentDataContainer()
                    .get(BaseChecks.key("moon_station"), PersistentDataType.INTEGER_ARRAY));
            Location station = new Location(world, mark[0], mark[1], mark[2]);
            Location road = station.clone().add(250.5, 0, 0.5);
            road.setY(200);
            this.server.space("enable vehicle");
            this.server.space("enable " + Feature.CARS.word());
            try (TestPlayer driver = TestPlayer.joined(this.server, "Driver")) {
                driver.teleport(road);
                eventually(
                        () -> driver.act(() -> isAt(driver.player().getCompassTarget(), station)),
                        "an ordinary compass shows something else");
                this.server.space("disable vehicle");
                driver.act(() -> {
                    road.getBlock().getRelative(BlockFace.DOWN).setType(Material.STONE);
                    return SpaceServerTest.spawnRoot(road, "sports");
                });
                this.server.space("enable vehicle");
                eventually(() -> this.server.seats(road) == 1, "no car");
                drives(driver, road, station);
                this.server.removeCar(road);
            }
        });
    }

    private void drives(TestPlayer driver, Location road, Location station) throws Exception {
        Pig seat = this.server.at(
                road, () -> SpaceServerTest.nearby(road, Pig.class).iterator().next());
        driver.act(() -> {
            driver.forgetPackets();
            driver.rightClick(BedrockTapChecks.hitbox(road));
            return true;
        });
        eventually(() -> driver.act(() -> driver.player().isInsideVehicle()), "he is not in the car");
        eventually(() -> driver.act(() -> needle(driver).isPresent()), "no compass in the bar");
        isTrue(isAt(driver.act(() -> needle(driver).orElseThrow()), station), "it shows something else");
        driver.act(() -> {
            driver.forgetPackets();
            return true;
        });
        for (int turn = 0; turn < TURNS; turn++) {
            float yaw = turn * 360f / TURNS;
            driver.act(() -> {
                seat.setRotation(yaw, 0);
                return true;
            });
            Thread.sleep(250);
        }
        // The bar repeats its pictures, but the same item does not move for the client
        List<Location> again =
                driver.act(() -> needles(driver)).stream().distinct().toList();
        isTrue(again.stream().allMatch(needle -> isAt(needle, station)), "it points somewhere else: " + again);
        driver.act(() -> driver.player().leaveVehicle());
    }

    private static boolean isAt(Location needle, Location station) {
        return Objects.equals(needle.getWorld(), station.getWorld())
                && Math.hypot(needle.getX() - station.getX(), needle.getZ() - station.getZ()) < STATION;
    }

    private static Optional<Location> needle(TestPlayer driver) throws ReflectiveOperationException {
        return needles(driver).stream().reduce((first, second) -> second);
    }

    /** Where the pictures in his bar have pointed. */
    private static List<Location> needles(TestPlayer driver) throws ReflectiveOperationException {
        return driver.pictures().stream()
                .map(item -> item.getData(DataComponentTypes.LODESTONE_TRACKER))
                .filter(Objects::nonNull)
                .map(tracker -> tracker.location())
                .filter(Objects::nonNull)
                .toList();
    }
}
