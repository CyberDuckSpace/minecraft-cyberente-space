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

import org.bukkit.Location;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.event.entity.EntityPortalEnterEvent;
import org.bukkit.event.player.PlayerMoveEvent;

/** Ways to other places for somebody who sits on something: Folia moves only who stands. */
final class SeatedTravelChecks {

    /** Below everything of the lobby, above its void. */
    private static final int FALLEN = 60;

    private final SpaceServerTest server;

    SeatedTravelChecks(SpaceServerTest server) {
        this.server = server;
    }

    @FunctionalInterface
    private interface Way {
        void go(TestPlayer rider) throws Exception;
    }

    /** While {@code /worlds} is on. */
    void lobby(World lobby) {
        this.server.check("/worlds tp also takes somebody who rides something", () -> {
            Location start = this.server.onServer(
                    () -> this.server.getServer().getWorlds().getFirst().getSpawnLocation());
            travels(
                    start,
                    lobby,
                    rider -> rider.act(() -> {
                        rider.player().setOp(true);
                        return rider.player().performCommand("worlds tp " + lobby.getName());
                    }));
        });
        this.server.check("who falls out of the lobby with a vehicle comes back to its spawn", () -> {
            Location spawn = this.server.onServer(lobby::getSpawnLocation);
            Location below = new Location(lobby, spawn.getX() + 10, FALLEN, spawn.getZ());
            travels(below, lobby, rider -> {
                rider.act(
                        () -> new PlayerMoveEvent(rider.player(), below.clone().add(0, 1, 0), below).callEvent());
                eventually(() -> rider.act(() -> rider.player().getLocation().distance(spawn) < 5), "he falls on");
            });
        });
    }

    void portal(Location portal, World target) throws Exception {
        travels(
                portal,
                target,
                rider -> rider.act(
                        () -> new EntityPortalEnterEvent(rider.player(), portal, PortalType.NETHER).callEvent()));
    }

    private void travels(Location start, World target, Way way) throws Exception {
        try (TestPlayer rider = TestPlayer.joined(this.server, "Reiter")) {
            rider.teleport(start);
            Entity pig = rider.act(() -> start.getWorld().spawn(start, Pig.class, one -> {
                one.setAI(false);
                one.setGravity(false);
            }));
            try {
                isTrue(rider.act(() -> pig.addPassenger(rider.player())), "he cannot sit on it");
                way.go(rider);
                eventually(
                        () -> rider.act(() -> rider.player().getWorld().equals(target)
                                && !rider.player().isInsideVehicle()),
                        "he stays where he is");
            } finally {
                this.server.at(start, () -> {
                    pig.remove();
                    return true;
                });
            }
        }
    }
}
