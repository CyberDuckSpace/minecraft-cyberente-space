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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.ores.PlanetOre;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Cow;
import org.bukkit.event.entity.EntityPortalEnterEvent;

/** Earth, nether and End of space: made when they are switched on, with a station. Only that is protected. */
final class PlanetChecks {

    private static final List<String> WORLDS = List.of("earth", "nether", "end", "verdania");

    private final SpaceServerTest server;
    private final BaseChecks bases;

    PlanetChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    void run() {
        this.server.checkMaking("without the switches there are no new worlds", () -> {
            for (String world : WORLDS) isTrue(find(world) == null, world + " is there");
            isTrue(SpaceServerTest.config().contains("\"earth\": false"), "it is on");
        });
        this.server.check("the new worlds are made and get their stations", () -> {
            TownRoadChecks.makeEarth(this.server, "earth");
            for (String world : WORLDS) this.server.space("enable " + world);
            for (String world : WORLDS) {
                this.server.built(() -> find(world) != null, world + " is missing");
                if (SpaceServerTest.FOLIA) continue;
                isTrue(SpaceServerTest.worlds().contains(world), world + " is not registered");
            }
            for (String world : WORLDS) {
                this.server.built(() -> this.bases.isDone(world, world + "_station"), "no station in " + world);
                eventually(
                        () -> SpaceServerTest.warps().find(world + "_station").isPresent(), "no warp to " + world);
            }
        });
        this.server.check("earth and nether have a portal, the End has a door", () -> {
            isTrue(type(station("earth", 0, 1, -13)) == Material.NETHER_PORTAL, "none on the earth");
            isTrue(type(station("nether", 0, 1, -8)) == Material.NETHER_PORTAL, "none in the nether");
            isTrue(type(station("end", 0, 1, -12)) == Material.IRON_DOOR, "no door");
        });
        this.server.check("only the stations of the new worlds are protected", () -> {
            for (String world : WORLDS) {
                isTrue(this.bases.isProtected(station(world, 0, 0, 0)), "the station in " + world);
                isTrue(!this.bases.isProtected(station(world, 400, 0, 400)), "far away in " + world);
            }
            World main = this.server.onServer(
                    () -> this.server.getServer().getWorlds().getFirst());
            // As the main world the Space Station is protected everywhere
            boolean isProtected = this.bases.isProtected(new Location(main, 400, 64, 400));
            isTrue(isProtected == LobbyGenerator.isLobby(main), "the main world");
        });
        this.server.check("Verdania has plants that glow and resin in the ground", this::jungle);
        this.server.check("the portals of the new worlds are not those of the game", this::portals);
        this.server.check(
                "a portal also takes somebody who rides something",
                () -> new SeatedTravelChecks(this.server).portal(station("earth", 0, 1, -10), find("nether")));
        this.server.check("switched off no way leads there, but the worlds stay", () -> {
            for (String world : List.of("verdania", "nether", "end", "earth")) this.server.space("disable " + world);
            for (String world : WORLDS) {
                eventually(
                        () -> SpaceServerTest.warps().find(world + "_station").isEmpty(), "still a warp to " + world);
                isTrue(find(world) != null, world + " is gone");
                isTrue(this.bases.isProtected(station(world, 0, 0, 0)), world + " is not protected any more");
            }
        });
    }

    private void portals() throws Exception {
        Location place = station("earth", 0, 1, -10);
        String others = this.server.onServer(this::names);
        boolean isStopped = this.server.at(place, () -> {
            Cow cow = place.getWorld().spawn(place, Cow.class);
            EntityPortalEnterEvent event = new EntityPortalEnterEvent(cow, place, PortalType.NETHER);
            this.server.getServer().getPluginManager().callEvent(event);
            cow.remove();
            return event.isCancelled();
        });
        isTrue(isStopped, "the game decides where it leads");
        isTrue(others.equals(this.server.onServer(this::names)), "there are other worlds now");
    }

    /** Looks through chunks away from the station: the seed is random, so any one of them may lie in a lake. */
    private void jungle() throws Exception {
        Set<Material> found = EnumSet.noneOf(Material.class);
        for (int away = 160; away <= 480; away += 64) {
            found.addAll(typesAt(station("verdania", away, 0, 160)));
            if (found.contains(Material.PAPER) && glows(found)) return;
        }
        isTrue(found.contains(Material.PAPER), "no resin: " + found);
        isTrue(glows(found), "it is dark: " + found);
    }

    private static boolean glows(Set<Material> types) {
        return types.contains(Material.SHROOMLIGHT) || types.contains(Material.GLOW_LICHEN);
    }

    /** All blocks of a chunk; resin counts as paper. */
    private Set<Material> typesAt(Location corner) throws Exception {
        return this.server.at(corner, () -> {
            Set<Material> types = EnumSet.noneOf(Material.class);
            Chunk chunk = corner.getChunk();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = -30; y < 130; y++) {
                        Block block = chunk.getBlock(x, y, z);
                        types.add(block.getType());
                        if (PlanetOre.at(block).isPresent()) types.add(Material.PAPER);
                    }
                }
            }
            return types;
        });
    }

    private String names() {
        return this.server.getServer().getWorlds().stream().map(World::getName).collect(Collectors.joining(" "));
    }

    private World find(String name) throws Exception {
        return this.server.onServer(() -> SpaceServerTest.world(name));
    }

    /** A place seen from the middle of the station. */
    private Location station(String world, int dx, int dy, int dz) throws Exception {
        int[] mark = this.bases.mark(world, world + "_station");
        return new Location(find(world), mark[0] + dx, mark[1] + dy, mark[2] + dz);
    }

    private Material type(Location place) throws Exception {
        this.bases.isProtected(place);
        return this.server.at(place, () -> place.getBlock().getType());
    }
}
