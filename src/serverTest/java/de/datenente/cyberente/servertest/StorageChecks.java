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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.CyberEnteSpace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.Directional;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The chests of the storage in the stations. What players do with them needs players. */
final class StorageChecks {

    private static final NamespacedKey BUILT = new NamespacedKey("cyberente", "station_storage");

    /** See StorageCorner: chests, then the places for the ender chest. */
    private static final int[][] MOON = {{-33, 7}, {-31, 7}, {-29, 7}, {-27, 7}};

    private static final int[][] MARS = {{6, 20}, {-6, 21}, {6, 22}, {5, 24}};

    private static final int CHESTS = 2;

    /** See StorageRoom: the own chests, the one for all and the ender chest. */
    private static final int[][] MOON_ROOM = {{5, 15}, {7, 15}, {9, 18}, {-3, -39}};

    private static final int[][] MARS_ROOM = {{13, 14}, {15, 14}, {17, 17}, {2, 27}};

    private static final Material[] ROOM = {Material.CHEST, Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST
    };

    /** How a finished station from before there was a room is remembered, in the last field. */
    private static final int WITHOUT_ROOM = 1;

    private final SpaceServerTest server;

    StorageChecks(SpaceServerTest server) {
        this.server = server;
    }

    void switched() {
        this.server.check("the storage has its files and is switched on and off", () -> {
            Path folder =
                    JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(SpaceServerTest.config().contains("\"pagePrices\""), "config.json has no prices for the storage");
            isTrue(Files.notExists(folder.resolve("storage.json")), "storage.json is still there");
            // The id of the locks in the storage
            UUID.fromString(
                    JavaPlugin.getPlugin(CyberEnteCore.class).getCoreConfig().getServerId());
            this.server.space("enable storage");
            eventually(StorageChecks::switchedOn, "still off");
            this.server.space("disable storage");
            eventually(() -> !switchedOn(), "still on");
        });
    }

    /** The switch is {@code storage.enabled} in the file. */
    private static boolean switchedOn() throws IOException {
        JsonObject config = JsonParser.parseString(SpaceServerTest.config()).getAsJsonObject();
        return config.getAsJsonObject("storage").get("enabled").getAsBoolean();
    }

    void stations(String moon, String mars) {
        this.server.check("a new moon station has its storage room", () -> room(moon, "moon_station", MOON_ROOM));
        this.server.check("a new Mars station has its storage room", () -> room(mars, "landing_pad", MARS_ROOM));
        this.server.check("a finished moon station gets its storage chests", () -> old(moon, "moon_station", MOON));
        this.server.check("a finished Mars station gets its storage chests", () -> old(mars, "landing_pad", MARS));
    }

    private void room(String name, String station, int[][] places) throws Exception {
        World world = world(name);
        Location[] blocks = blocks(world, mark(world, station), places);
        for (int i = 0; i < places.length; i++) {
            isTrue(type(blocks[i]) == ROOM[i], "a new station has " + type(blocks[i]) + " for " + ROOM[i]);
        }
    }

    private World world(String name) throws Exception {
        return Objects.requireNonNull(this.server.onServer(() -> SpaceServerTest.world(name)));
    }

    private int[] mark(World world, String station) throws Exception {
        return this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", station), PersistentDataType.INTEGER_ARRAY));
    }

    private static Location[] blocks(World world, int[] middle, int[][] places) throws Exception {
        Location[] blocks = new Location[places.length];
        for (int i = 0; i < places.length; i++) {
            blocks[i] = new Location(world, middle[0] + places[i][0], middle[1] + 1, middle[2] + places[i][1]);
            world.getChunkAtAsync(blocks[i]).get(30, TimeUnit.SECONDS);
        }
        return blocks;
    }

    /** As a station from before, with a block of a player where the ender chest should stand. */
    private void old(String name, String station, int[][] places) throws Exception {
        World world = world(name);
        int[] mark = mark(world, station);
        int[] before = mark.clone();
        before[before.length - 1] = WITHOUT_ROOM;
        remember(world, station, before);
        try {
            retrofit(world, station, blocks(world, mark, places));
        } finally {
            remember(world, station, mark);
        }
    }

    private void remember(World world, String station, int[] mark) throws Exception {
        this.server.onServer(() -> {
            world.getPersistentDataContainer()
                    .set(new NamespacedKey("cyberente", station), PersistentDataType.INTEGER_ARRAY, mark);
            return true;
        });
    }

    private void retrofit(World world, String station, Location[] blocks) throws Exception {
        // Set for every station that was there when the storage was switched on
        this.server.onServer(() -> {
            world.getPersistentDataContainer().remove(BUILT);
            return true;
        });
        set(blocks[0], Material.AIR);
        set(blocks[1], Material.AIR);
        set(blocks[CHESTS], Material.FURNACE);
        this.server.space("enable storage");
        eventually(() -> type(blocks[0]) == Material.CHEST && type(blocks[1]) == Material.CHEST, "no chests");
        eventually(() -> type(blocks[CHESTS + 1]) == Material.ENDER_CHEST, "no ender chest beside the furnace");
        isTrue(type(blocks[CHESTS]) == Material.FURNACE, "the block of a player is gone");
        BaseStorageChecks.isAssigned(this.server, blocks[CHESTS + 1]);
        isTrue(
                this.server.at(
                        blocks[0],
                        () -> ((Directional) blocks[0].getBlock().getBlockData())
                                        .getFacing()
                                        .getModX()
                                == (station.equals("landing_pad") ? -1 : 0)),
                "it looks at the wall");
        eventually(
                () -> this.server.onServer(
                        () -> world.getPersistentDataContainer().has(BUILT)),
                "not remembered");
        // Only once: what a player with the permission removes does not come back
        set(blocks[0], Material.AIR);
        this.server.space("disable storage");
        this.server.space("enable storage");
        Thread.sleep(2000);
        isTrue(type(blocks[0]) == Material.AIR, "it was built again");
        this.server.space("disable storage");
    }

    private Material type(Location block) throws Exception {
        return this.server.at(block, () -> block.getBlock().getType());
    }

    private void set(Location block, Material type) throws Exception {
        this.server.at(block, () -> {
            block.getBlock().setType(type);
            return true;
        });
    }
}
