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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.RoomAir.Breath;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Air generators and ducts: as items, in rooms of players and in the stations. */
final class AirChecks {

    private static final String HELP = "cyberente help moon";
    private static final String LINE = "Luftleitung";
    private static final int HEIGHT = 30;

    private final SpaceServerTest server;

    /** With and without generators, whatever the switch says. */
    private final RoomAir with = new RoomAir(() -> true);

    private final RoomAir without = new RoomAir(() -> false);

    AirChecks(SpaceServerTest server) {
        this.server = server;
    }

    // region Devices
    /** Switches the generators on and off again. */
    void devices() {
        this.server.check("air generators are off", () -> {
            isTrue(!isGiven("air_generator") && !isGiven("air_duct"), "can be given");
            isTrue(!this.server.answer(HELP).contains(LINE), "there is help");
        });
        this.server.check("air generators are switched on", () -> {
            this.server.space("enable " + Feature.AIR_GENERATOR.word());
            eventually(() -> isGiven("air_generator") && isGiven("air_duct"), "still off");
            isTrue(this.server.answer(HELP).contains(LINE), "no help");
        });
        this.server.check(
                "air generator and ducts are crafted",
                () -> this.server.onServer(() -> {
                    Material copper = Material.COPPER_INGOT;
                    Material iron = Material.IRON_INGOT;
                    crafts(
                            "air_generator",
                            1,
                            copper,
                            Material.GLASS,
                            copper,
                            iron,
                            Material.REDSTONE_BLOCK,
                            iron,
                            iron,
                            Material.DIAMOND,
                            iron);
                    crafts(
                            "air_duct",
                            8,
                            copper,
                            copper,
                            copper,
                            Material.GLASS,
                            null,
                            Material.GLASS,
                            copper,
                            copper,
                            copper);
                    return true;
                }));
        Location corner = this.server.getServer().getWorlds().getFirst().getSpawnLocation();
        Location place =
                new Location(corner.getWorld(), corner.getBlockX() >> 4 << 4, HEIGHT, corner.getBlockZ() >> 4 << 4);
        this.server.check(
                "a generator gives a room its air, ducts take it to the next one",
                () -> this.server.at(place, () -> {
                    rooms(place.getBlock());
                    return true;
                }));
        new AirItemChecks(this.server, place.clone().add(0, 10, 0)).run();
        this.server.check("air generators are switched off", () -> {
            this.server.space("disable " + Feature.AIR_GENERATOR.word());
            eventually(() -> !isGiven("air_generator"), "still on");
        });
    }

    private static boolean isGiven(String id) {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getExtraItems()
                .create(id)
                .isPresent();
    }

    private void crafts(String id, int amount, Material... grid) {
        ItemStack[] items = Stream.of(grid)
                .map(material -> material == null ? null : ItemStack.of(material))
                .toArray(ItemStack[]::new);
        ItemStack crafted = this.server
                .getServer()
                .craftItem(items, this.server.getServer().getWorlds().getFirst());
        ItemStack wanted = JavaPlugin.getPlugin(CyberEnteCore.class)
                .getExtraItems()
                .create(id)
                .orElseThrow();
        isTrue(crafted.equals(wanted.asQuantity(amount)), id + " crafted: " + crafted);
    }

    /** Two rooms with a wall between them, in one chunk. */
    private void rooms(Block corner) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 0; z <= 4; z++) {
                    boolean wall = x % 4 == 0 || y % 4 == 0 || z % 4 == 0;
                    corner.getRelative(x, y, z).setType(wall ? Material.STONE : Material.AIR, false);
                }
            }
        }
        for (int y = 1; y <= 2; y++) {
            BlockData door = Material.IRON_DOOR.createBlockData();
            ((Bisected) door).setHalf(y == 1 ? Bisected.Half.BOTTOM : Bisected.Half.TOP);
            for (int x = 2; x <= 6; x += 4) corner.getRelative(x, y, 0).setBlockData(door, false);
        }
        Block first = corner.getRelative(2, 2, 2);
        Block second = corner.getRelative(6, 2, 2);
        expect(this.without, first, Breath.AIR, "without the switch");
        expect(this.with, first, Breath.UNSUPPLIED, "without a generator");

        Block generator = corner.getRelative(1, 1, 1);
        generator.setType(AirBlock.GENERATOR);
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) corner.getRelative(x, 0, z).setType(Material.IRON_BLOCK);
        }
        expect(this.with, first, Breath.UNSUPPLIED, "with a plain crafter");
        AirBlock.markGenerator(generator);
        expect(this.with, first, Breath.AIR, "with a generator");
        expect(this.with, second, Breath.UNSUPPLIED, "behind the wall");

        Block duct = corner.getRelative(4, 2, 2);
        duct.setType(AirBlock.DUCT);
        expect(this.with, second, Breath.UNSUPPLIED, "with a plain grate");
        AirBlock.markDuct(duct);
        expect(this.with, second, Breath.AIR, "with a duct");
        duct.setType(Material.STONE);
        expect(this.with, second, Breath.UNSUPPLIED, "without the duct");
        AirBlock.unmarkDuct(duct);
        isTrue(AirBlock.ducts(duct.getChunk()).isEmpty(), "the mark of the duct stays");
        corner.getRelative(0, 0, 0).setType(Material.STONE);
        expect(this.with, first, Breath.UNSUPPLIED, "without its base");
    }

    /** As somebody who comes in now. */
    private static void expect(RoomAir air, Block eyes, Breath wanted, String when) {
        air.changed();
        Breath found = air.breathe(UUID.randomUUID(), eyes.getLocation().toCenterLocation());
        // No error: the server hands on only exceptions to the thread of the checks
        if (found != wanted) throw new IllegalStateException(when + ": " + found);
    }
    // endregion

    // region Stations
    /** Those that were finished before the switch. */
    void stations(String moon, String mars) {
        this.server.check("finished stations get their air generator", () -> {
            isTrue(!isDone(moon, "station_air") && !isDone(mars, "station_air"), "there although it was off");
            this.server.space("enable " + Feature.AIR_GENERATOR.word());
            for (String world : new String[] {moon, mars}) {
                eventually(() -> isDone(world, "station_air"), "nothing in " + world);
            }
            eventually(() -> isDone(moon, "station_tunnel_air"), "nothing in the tunnel");
        });
        this.server.check("every room of the stations has air", () -> {
            int[][] rooms = {{0, 0}, {31, 3}, {-31, 3}, {4, -32}, {0, 20}, {20, 0}, {40, 0}};
            for (int[] room : rooms) breathes(moon, "moon_station", room[0], room[1]);
            breathes(mars, "landing_pad", 0, 21);
        });
    }

    private void breathes(String name, String building, int x, int z) throws Exception {
        World world = world(name);
        int[] mark = mark(name, building);
        Location eyes = new Location(world, mark[0] + x + 0.5, mark[1] + 2.5, mark[2] + z + 0.5);
        this.server.at(eyes, () -> {
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    world.getChunkAt((mark[0] >> 4) + dx, (mark[2] >> 4) + dz).load();
                }
            }
            expect(this.without, eyes.getBlock(), Breath.AIR, name + " " + x + " " + z + " before");
            expect(this.with, eyes.getBlock(), Breath.AIR, name + " " + x + " " + z);
            return true;
        });
    }

    private World world(String name) throws Exception {
        return Objects.requireNonNull(
                this.server.onServer(() -> this.server.getServer().getWorld(name)));
    }

    private int[] mark(String name, String key) throws Exception {
        World world = world(name);
        return this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", key), PersistentDataType.INTEGER_ARRAY));
    }

    private boolean isDone(String world, String key) throws Exception {
        int[] mark = mark(world, key);
        return mark != null && mark[4] != 0;
    }
    // endregion
}
