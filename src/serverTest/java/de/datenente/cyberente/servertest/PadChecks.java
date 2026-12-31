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

import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;

/** Charging pads come into stations that were finished long before there were any. */
final class PadChecks {

    private static final NamespacedKey MARK = new NamespacedKey("cyberente", "station_charging_pad");
    private static final NamespacedKey PADS = new NamespacedKey("cyberente", "charging_pads");
    private static final NamespacedKey LOBBY_MARK = new NamespacedKey("cyberente", "lobby_charging_pad");
    private static final List<String> PLANETS = List.of("earth", "nether", "end", "verdania");

    /** In this order: each needs the one before. */
    private static final List<Feature> NEEDED = List.of(Feature.SUIT, Feature.SUIT_MODULES, Feature.BATTERY);

    private final SpaceServerTest server;

    PadChecks(SpaceServerTest server) {
        this.server = server;
    }

    private void switchOn(boolean isOn) throws Exception {
        List<Feature> features = isOn ? NEEDED : NEEDED.reversed();
        for (Feature feature : features) this.server.space((isOn ? "enable " : "disable ") + feature.word());
    }

    /** See {@code StationPads} for the places. */
    void stations(String lobby, String moon, String mars) {
        this.server.check("without batteries no station has a charging pad", () -> {
            for (String name : List.of(moon, mars)) isTrue(!isMarked(world(name)), name + " has one");
        });
        this.server.check("a charging pad comes into finished stations", () -> {
            Block onMoon = block(world(moon), "moon_station", 31, 5);
            Material before = this.server.at(onMoon.getLocation(), onMoon::getType);
            isTrue(before != ChargingPad.MATERIAL && before.isOccluding(), "the floor is " + before);
            switchOn(true);
            isPad(onMoon);
            isPad(block(world(mars), "landing_pad", -2, 25));
        });
        this.server.check("a charging pad comes into the lobby", () -> {
            World world = world(lobby);
            eventually(
                    () -> Boolean.TRUE.equals(this.server.onServer(
                            () -> world.getPersistentDataContainer().get(LOBBY_MARK, PersistentDataType.BOOLEAN))),
                    "it is not finished");
            isPad(world.getBlockAt(-9, 100, 5));
        });
        this.server.check("a charging pad is built only once", () -> {
            Block pad = block(world(moon), "moon_station", 31, 5);
            Material floor = Material.GRAY_CONCRETE;
            this.server.at(pad.getLocation(), () -> {
                pad.setType(floor);
                return true;
            });
            switchOn(false);
            switchOn(true);
            Thread.sleep(2000);
            isTrue(this.server.at(pad.getLocation(), pad::getType) == floor, "built again");
            this.server.at(pad.getLocation(), () -> {
                isTrue(!ChargingPad.isPad(pad), "an old mark is enough");
                ChargingPad.place(pad);
                return true;
            });
        });
        this.server.check("charging pads are switched off", () -> switchOn(false));
    }

    void planets() {
        this.server.check("a charging pad comes into the stations of all planets", () -> {
            switchOn(true);
            for (String name : PLANETS) {
                World world = world(name);
                eventually(() -> isMarked(world), name + " has none");
                int[] station = station(world, MARK);
                isTrue(pads(world, station) == 1, name + " has " + pads(world, station));
            }
            switchOn(false);
        });
    }

    /** Side bases that were there before; the batteries stay on for {@link #newSideBases}. */
    void sideBases(BaseChecks bases, String moon, String mars) {
        this.server.check("a charging pad comes into side bases that were there before", () -> {
            for (String name : List.of(moon, mars)) isTrue(sidePads(world(name)).isEmpty(), name + " has one");
            switchOn(true);
            for (String name : List.of(moon, mars)) havePads(bases, name);
        });
    }

    void newSideBases(BaseChecks bases, String world) {
        this.server.check("new side bases have a charging pad", () -> {
            havePads(bases, world);
            switchOn(false);
        });
    }

    private void havePads(BaseChecks bases, String name) throws Exception {
        World world = world(name);
        BaseChecks.patiently(() -> sidePads(world).size() >= bases.finished(name), "not in every base of " + name);
        for (NamespacedKey base : sidePads(world)) {
            int pads = pads(world, station(world, base));
            isTrue(pads == 1, base + " has " + pads);
        }
        bases.stillWork(name);
    }

    /** The marks of the side bases that are done. */
    private List<NamespacedKey> sidePads(World world) throws Exception {
        return this.server.onServer(() -> world.getPersistentDataContainer().getKeys().stream()
                .filter(key -> key.getKey().startsWith("side_base_pad_"))
                .toList());
    }

    /** @param town the middle of the finished town */
    void town(World earth, int[] town) throws Exception {
        List<BlockPos> floors = TownBlueprint.create().padFloors();
        BlockPos best = floors.getFirst();
        Block pad = earth.getBlockAt(town[0] + best.x(), town[1] + best.y(), town[2] + best.z());
        isTrue(!this.server.at(pad.getLocation(), () -> ChargingPad.isPad(pad)), "one without batteries");
        switchOn(true);
        isPad(pad);
        switchOn(false);
    }

    private void isPad(Block block) throws Exception {
        eventually(
                () -> this.server.at(block.getLocation(), () -> ChargingPad.isPad(block)),
                "no pad at " + block.getLocation());
    }

    /** Around the middle of a station. */
    private int pads(World world, int[] station) throws Exception {
        int found = 0;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Location place = new Location(world, station[0] + x * 16.0, station[1], station[2] + z * 16.0);
                found += this.server.at(place, () -> marks(place.getChunk()));
            }
        }
        return found;
    }

    private static int marks(Chunk chunk) {
        int[] marks = chunk.getPersistentDataContainer().get(PADS, PersistentDataType.INTEGER_ARRAY);
        return marks == null ? 0 : marks.length;
    }

    private boolean isMarked(World world) throws Exception {
        return station(world, MARK) != null;
    }

    private int[] station(World world, NamespacedKey key) throws Exception {
        return this.server.onServer(
                () -> world.getPersistentDataContainer().get(key, PersistentDataType.INTEGER_ARRAY));
    }

    private Block block(World world, String station, int x, int z) throws Exception {
        int[] middle = station(world, new NamespacedKey("cyberente", station));
        return world.getBlockAt(middle[0] + x, middle[1], middle[2] + z);
    }

    private World world(String name) throws Exception {
        World world = this.server.onServer(() -> Bukkit.getWorld(name));
        isTrue(world != null, name + " is not loaded");
        return world;
    }
}
