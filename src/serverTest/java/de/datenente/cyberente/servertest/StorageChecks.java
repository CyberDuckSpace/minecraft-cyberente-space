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

import de.datenente.cyberente.space.CyberEnteSpace;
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

    private final SpaceServerTest server;

    StorageChecks(SpaceServerTest server) {
        this.server = server;
    }

    void switched() {
        this.server.check("the storage has its files and is switched on and off", () -> {
            Path folder =
                    JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(Files.readString(folder.resolve("storage.json")).contains("prices"), "storage.json is not complete");
            UUID.fromString(
                    Files.readString(folder.resolve("storage-server.txt")).strip());
            this.server.space("enable storage");
            eventually(() -> SpaceServerTest.config().contains("\"storage\": true"), "still off");
            this.server.space("disable storage");
            eventually(() -> SpaceServerTest.config().contains("\"storage\": false"), "still on");
        });
    }

    void stations(String moon, String mars) {
        this.server.check("a finished moon station gets its storage chests", () -> old(moon, "moon_station", MOON));
        this.server.check("a finished Mars station gets its storage chests", () -> old(mars, "landing_pad", MARS));
    }

    /** As a station from before, with a block of a player where the ender chest should stand. */
    private void old(String name, String station, int[][] places) throws Exception {
        World world = Objects.requireNonNull(
                this.server.onServer(() -> this.server.getServer().getWorld(name)));
        int[] middle = this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", station), PersistentDataType.INTEGER_ARRAY));
        Location[] blocks = new Location[places.length];
        for (int i = 0; i < places.length; i++) {
            blocks[i] = new Location(world, middle[0] + places[i][0], middle[1] + 1, middle[2] + places[i][1]);
            world.getChunkAtAsync(blocks[i]).get(30, TimeUnit.SECONDS);
        }
        for (int i = 0; i <= CHESTS; i++) {
            Material expected = i < CHESTS ? Material.CHEST : Material.ENDER_CHEST;
            isTrue(type(blocks[i]) == expected, "a new station has " + type(blocks[i]) + " for " + expected);
        }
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
