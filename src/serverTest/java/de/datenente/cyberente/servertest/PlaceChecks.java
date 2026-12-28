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

import static de.datenente.cyberente.servertest.BaseChecks.patiently;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.TileState;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** What stands around the bases: runway, landing pads and the tower of the laser; and vehicles that evade each other. */
final class PlaceChecks {

    /** See LaserTower. */
    private static final int TOWER = 17;

    /** See RunwayBlueprint: half its length. */
    private static final int RUNWAY_HALF = 30;

    private final SpaceServerTest server;
    private final BaseChecks bases;

    PlaceChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    // region Bases
    /** With the switch for larger bases on. */
    void stations(String moon, String mars) {
        this.server.check("moon and Mars get a protected runway", () -> {
            for (String world : List.of(moon, mars)) runway(world);
        });
        this.server.check("the laser stands on a tower with a console", () -> tower(moon));
        this.server.check("/bases shows the stations and gives no side base away", () -> {
            String list = this.server.answer("bases");
            isTrue(list.contains("Mondstation") && list.contains("Marsstation"), list);
            isTrue(list.contains("Noch nicht entdeckte Nebenbasen"), list);
        });
        this.server.check("side bases have a landing pad", () -> {
            for (String world : List.of(moon, mars)) {
                patiently(() -> this.bases.sidePads(world) > 0, "none in " + world);
            }
        });
    }

    /** In the order in which most servers get it: station, wings and runway of a world that is new. */
    void newWorld(String moon) {
        this.server.check("a new moon gets its runway and the tower", () -> {
            this.server.space("enable bases");
            runway(moon);
            tower(moon);
            this.server.space("disable bases");
        });
    }

    private void runway(String world) throws Exception {
        patiently(() -> this.bases.isDone(world, "runway"), "no runway in " + world);
        int[] mark = this.bases.mark(world, "runway");
        World found = this.bases.world(world);
        Location middle = new Location(found, mark[0], mark[1], mark[2]);
        isTrue(isPaved(middle), "not paved: " + this.bases.type(middle));
        boolean isAlongX = isPaved(middle.clone().add(RUNWAY_HALF, 0, 0))
                && isPaved(middle.clone().add(-RUNWAY_HALF, 0, 0));
        boolean isAlongZ = isPaved(middle.clone().add(0, 0, RUNWAY_HALF))
                && isPaved(middle.clone().add(0, 0, -RUNWAY_HALF));
        isTrue(isAlongX != isAlongZ, "not from end to end");
        isTrue(this.bases.type(middle.clone().add(0, 1, 0)).isAir(), "something stands on it");
        isTrue(this.bases.isProtected(middle), "not protected");
    }

    private boolean isPaved(Location place) throws Exception {
        String type = this.bases.type(place).name();
        return type.endsWith("_CONCRETE") || type.equals("SEA_LANTERN") || type.equals("SHROOMLIGHT");
    }

    private void tower(String moon) throws Exception {
        int[] station = this.bases.mark(moon, "moon_station");
        Location foot = new Location(this.bases.world(moon), station[0] + TOWER, station[1], station[2] + TOWER);
        isTrue(this.bases.type(foot.clone().add(0, 14, 0)) == Material.BLAST_FURNACE, "no laser on top");
        NamespacedKey console = new NamespacedKey("cyberente", "laser_console");
        this.server.at(foot, () -> {
            Block block = foot.clone().add(0, 2, 2).getBlock();
            Block label = foot.clone().add(0, 3, 3).getBlock();
            if (!(block.getState(false) instanceof TileState state) || !(label.getState(false) instanceof Sign sign)) {
                throw new IllegalStateException("no console: " + block.getType() + ", " + label.getType());
            }
            int[] way = state.getPersistentDataContainer().get(console, PersistentDataType.INTEGER_ARRAY);
            if (way == null || block.getRelative(way[0], way[1], way[2]).getType() != Material.BLAST_FURNACE) {
                throw new IllegalStateException("the console leads nowhere");
            }
            if (!sign.isWaxed() || sign.getSide(Side.FRONT).lines().isEmpty()) {
                throw new IllegalStateException("nothing on the sign");
            }
            return true;
        });
    }
    // endregion

    // region Vehicles
    /** Somebody clicks the same block with one vehicle after the other. */
    void parking() {
        Location place = new Location(this.server.getServer().getWorlds().getFirst(), 14.5, 230, 8.5);
        this.server.check("vehicles of all kinds evade each other when they are placed", () -> {
            this.server.onServer(() -> {
                for (int chunk : new int[] {0, 1}) place.getWorld().setChunkForceLoaded(chunk, 0, true);
                return true;
            });
            List<Location> roots = this.server.at(place, () -> {
                for (int x = 0; x < 32; x++) {
                    for (int z = 0; z < 16; z++) {
                        place.getWorld().getBlockAt(x, 229, z).setType(Material.STONE);
                    }
                }
                Player player = FlagChecks.player(place);
                for (ItemStack item : List.of(item("vehicle"), item("vehicle"), item("ship_scout"))) {
                    Block floor = place.getBlock().getRelative(BlockFace.DOWN);
                    FlagChecks.rightClick(player, item, floor, BlockFace.UP);
                }
                List<Location> found = new ArrayList<>();
                for (Marker root : place.getWorld().getNearbyEntitiesByType(Marker.class, place, 16, 2, 16)) {
                    found.add(root.getLocation());
                    root.remove();
                }
                return found;
            });
            isTrue(roots.size() == 3, "not all are there: " + roots);
            isTrue(roots.stream().anyMatch(root -> root.distance(place) < 0.1), "none where it was placed: " + roots);
            for (Location root : roots) {
                isTrue(root.getY() == place.getY(), "not on the floor: " + root);
                isTrue(
                        roots.stream()
                                        .filter(other -> other.distance(root) < 1.5)
                                        .count()
                                == 1,
                        "too close: " + roots);
            }
        });
    }

    private ItemStack item(String id) {
        return this.server.extraItems().create(id, Map.of()).orElseThrow();
    }
    // endregion
}
