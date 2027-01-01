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

import de.datenente.cyberente.space.missions.gear.Gear;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** What ends or begins when somebody comes into another world, on his own way. Folia has no event for it. */
final class WorldChangeChecks {

    private static final NamespacedKey WORLD_KEY = new NamespacedKey("cyberente", "last_world");
    private static final NamespacedKey PLACE_KEY = new NamespacedKey("cyberente", "last_place");
    private static final String WELCOME = "Erfolgreich in";

    /** Below everything of the lobby, above its void. */
    private static final int FALLEN = 60;

    private final SpaceServerTest server;

    WorldChangeChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(World lobby, World moon) {
        World main = this.server.getServer().getWorlds().getFirst();
        this.server.check("who leaves the lobby in another way has no place to go back to", () -> {
            try (TestPlayer player = TestPlayer.joined(this.server, "Wanderer")) {
                player.teleport(lobby);
                savePlace(player, main);
                isTrue(hasPlace(player), "nothing is saved");
                player.teleport(moon);
                eventually(() -> !hasPlace(player), "the old place is still saved");
                player.teleport(lobby);
                player.act(() -> {
                    player.forgetPackets();
                    return player.player().performCommand("return");
                });
                eventually(() -> player.act(player::chat).contains("keine letzte Position"), "/return still works");
            }
        });
        this.server.check("who comes back to the lobby is not thrown to where he was before", () -> {
            Location spawn = this.server.onServer(lobby::getSpawnLocation);
            Location before = spawn.clone().add(0, 0, 9);
            try (TestPlayer player = TestPlayer.joined(this.server, "Springer")) {
                player.teleport(before);
                moves(player, before.clone().add(0, 0, -1), before);
                player.teleport(main);
                player.teleport(before);
                Location below = new Location(lobby, spawn.getX() + 60, FALLEN, spawn.getZ());
                moves(player, below.clone().add(0, 1, 0), below);
                eventually(
                        () -> player.act(() -> player.player().getLocation().distance(spawn) < 5),
                        "he is not at the spawn");
            }
        });
        this.server.check("the moon greets once, and a compass from another world goes", () -> {
            try (TestPlayer player = TestPlayer.joined(this.server, "Besucher")) {
                player.teleport(main);
                // The first one goes some time after the join, the second only because of the other world
                giveCompass(player);
                eventually(() -> !hasCompass(player), "the compass stays after the join");
                giveCompass(player);
                player.act(() -> {
                    player.forgetPackets();
                    return true;
                });
                player.teleport(moon);
                eventually(() -> player.act(player::chat).contains(WELCOME), "no greeting");
                eventually(() -> !hasCompass(player), "the compass stays");
                String chat = player.act(player::chat);
                isTrue(chat.indexOf(WELCOME) == chat.lastIndexOf(WELCOME), "greeted twice: " + chat);
            }
        });
    }

    private static void savePlace(TestPlayer player, World world) throws Exception {
        player.act(() -> {
            PersistentDataContainer data = player.player().getPersistentDataContainer();
            data.set(WORLD_KEY, PersistentDataType.STRING, world.getUID().toString());
            data.set(PLACE_KEY, PersistentDataType.LIST.doubles(), List.of(0.5, 200.0, 0.5, 0.0, 0.0));
            return true;
        });
    }

    private static boolean hasPlace(TestPlayer player) throws Exception {
        return player.act(() -> {
            PersistentDataContainer data = player.player().getPersistentDataContainer();
            return data.has(WORLD_KEY) || data.has(PLACE_KEY);
        });
    }

    private static void moves(TestPlayer player, Location from, Location to) throws Exception {
        player.act(() -> new PlayerMoveEvent(player.player(), from, to).callEvent());
    }

    private static void giveCompass(TestPlayer player) throws Exception {
        String run = Gear.outsideRun("base_compass") + "/old";
        ItemStack compass = Gear.create(Material.COMPASS, run, null, List.of(), null);
        player.act(() -> {
            player.player().getInventory().setItem(20, compass);
            return true;
        });
    }

    private static boolean hasCompass(TestPlayer player) throws Exception {
        return player.act(() -> player.player().getInventory().contains(Material.COMPASS));
    }
}
