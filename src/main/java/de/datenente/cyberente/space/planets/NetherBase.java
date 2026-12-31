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
package de.datenente.cyberente.space.planets;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Palette;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StorageRoom;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;

/**
 * The station in the nether: a castle without a way out, with the portal to the earth, the shop and the storage. No beds, they
 * explode there.
 */
final class NetherBase {

    /** To the outside of the walls. */
    static final int HALF = 13;

    static final int ROOF = 9;

    /** Half the width of a tower. */
    private static final int TOWER = 2;

    static final int TOWER_TOP = 14;

    private static final int PORTAL_Z = -8;
    private static final int SHOP_X = -9;
    private static final String WALL = "nether_bricks";
    private static final String DARK = "red_nether_bricks";
    private static final String FLOOR = "polished_blackstone_bricks";
    private static final String WINDOW = "red_stained_glass";

    private static final StorageRoom STORAGE =
            new StorageRoom(new BlockPos(7, 0, 7), 0, Palette.NETHER, new BlockPos(6, 1, 10), "north");

    private final StationCanvas canvas = new StationCanvas();

    private NetherBase() {}

    static PlanetBase create() {
        NetherBase base = new NetherBase();
        base.hall();
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-1, 1}) {
                base.tower(x * (HALF - TOWER + 1), z * (HALF - TOWER + 1));
                base.pillar(x * 5, z * 3);
            }
        }
        PortalFrame.addTo(base.canvas, 0, PORTAL_Z);
        STORAGE.addTo(base.canvas);
        base.canvas.foundation(Palette.NETHER.ground());
        Spot arrival = new Spot(new BlockPos(0, 1, PORTAL_Z + 3), 0);
        return new PlanetBase(
                base.canvas.blocks(),
                List.of(),
                arrival,
                arrival,
                null,
                new Spot(new BlockPos(SHOP_X, 1, -2), -90),
                new Spot(new BlockPos(SHOP_X, 1, 2), -90),
                Spot.row(new BlockPos(1 - HALF, 1, 0), new BlockPos(0, 0, 1), -90));
    }

    private void hall() {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                boolean isWall = Math.abs(x) == HALF || Math.abs(z) == HALF;
                this.canvas.set(x, 0, z, StationCanvas.withLamps(x, z, FLOOR));
                this.canvas.set(x, ROOF, z, isWall ? WALL : StationCanvas.withLamps(x, z, DARK));
                int along = Math.abs(x) == HALF ? z : x;
                for (int y = 1; y < ROOF; y++) this.canvas.set(x, y, z, isWall ? wall(along, y) : StationCanvas.AIR);
                // Battlements
                if (isWall && Math.floorMod(along, 2) == 0) this.canvas.set(x, ROOF + 1, z, WALL);
            }
        }
    }

    /** With high windows between the pillars. */
    private static String wall(int along, int y) {
        if (y == 1) return DARK;
        return y >= 3 && y <= 6 && Math.floorMod(along, 4) == 2 ? WINDOW : WALL;
    }

    /** Solid, at a corner of the walls. */
    private void tower(int middleX, int middleZ) {
        for (int x = -TOWER; x <= TOWER; x++) {
            for (int z = -TOWER; z <= TOWER; z++) {
                boolean isEdge = Math.abs(x) == TOWER || Math.abs(z) == TOWER;
                int top = isEdge && Math.floorMod(x + z, 2) == 0 ? TOWER_TOP : TOWER_TOP - 1;
                this.canvas.fill(
                        new BlockPos(middleX + x, 0, middleZ + z), new BlockPos(middleX + x, top, middleZ + z), WALL);
            }
        }
    }

    private void pillar(int x, int z) {
        this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, ROOF - 1, z), "polished_blackstone");
    }
}
