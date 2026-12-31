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

import de.datenente.cyberente.space.bases.SmallPad;
import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Palette;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.StorageRoom;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import java.util.List;

/**
 * The station in the End: a dome of glass on the island of the dragon, with a storage room in the east and two landing pads in
 * front of the door in the north. No beds, they explode there.
 */
final class EndBase {

    private static final int RADIUS = 12;
    private static final int PAD_X = 18;
    private static final int PAD_Z = -10;
    private static final int DOOR_Z = -RADIUS;
    private static final String FLOOR = "end_stone_bricks";

    /** The way in front of the door that leads to both pads. */
    private static final int WAY_Z = -RADIUS - 2;

    private static final StorageRoom STORAGE = new StorageRoom(
            new BlockPos(RADIUS + 1 + StorageRoom.HALF, 0, 4),
            4,
            Palette.END,
            new BlockPos(RADIUS + StorageRoom.HALF, 1, 7),
            "north");

    /** The flat ground. */
    static final Area GROUND = Area.circle(RADIUS + 1)
            .and(Area.rectangle(new BlockPos(RADIUS, 0, -1), new BlockPos(RADIUS + 2 * StorageRoom.HALF + 2, 0, 9)))
            .and(Area.rectangle(new BlockPos(-PAD_X, 0, WAY_Z - 2), new BlockPos(PAD_X, 0, WAY_Z + 2)))
            .and(Area.circle(PAD_X, PAD_Z, SmallPad.RADIUS + 1))
            .and(Area.circle(-PAD_X, PAD_Z, SmallPad.RADIUS + 1));

    private final StationCanvas canvas = new StationCanvas();

    private EndBase() {}

    static PlanetBase create() {
        EndBase base = new EndBase();
        base.canvas.dome(0, 0, RADIUS, FLOOR);
        base.door();
        STORAGE.addTo(base.canvas);
        base.way();
        SmallPad.addTo(base.canvas, PAD_X, PAD_Z);
        SmallPad.addTo(base.canvas, -PAD_X, PAD_Z);
        base.canvas.foundation(Palette.END.ground());
        return new PlanetBase(
                base.canvas.blocks(),
                List.of(new BlockPos(PAD_X, 1, PAD_Z), new BlockPos(-PAD_X, 1, PAD_Z)),
                new Spot(new BlockPos(0, 1, 0), 180),
                null,
                null,
                new Spot(new BlockPos(-6, 1, -3), -63),
                new Spot(new BlockPos(-6, 1, 3), -117),
                Spot.row(new BlockPos(2 - RADIUS, 1, 0), new BlockPos(0, 0, 1), -90));
    }

    /** A short tunnel through the glass with an iron door. */
    private void door() {
        for (int z = DOOR_Z - 1; z <= DOOR_Z + 2; z++) {
            this.canvas.fill(new BlockPos(-2, 0, z), new BlockPos(2, 0, z), FLOOR);
            this.canvas.fill(new BlockPos(-2, 1, z), new BlockPos(2, 4, z), StationCanvas.WALL);
            this.canvas.fill(new BlockPos(-1, 1, z), new BlockPos(1, 3, z), StationCanvas.AIR);
        }
        this.canvas.set(0, 0, DOOR_Z, StationCanvas.LAMP);
        this.canvas.fill(new BlockPos(-1, 1, DOOR_Z), new BlockPos(1, 3, DOOR_Z), StationCanvas.WALL);
        this.canvas.set(0, 1, DOOR_Z, "iron_door[facing=south,half=lower,hinge=left,open=false,powered=false]");
        this.canvas.set(0, 2, DOOR_Z, "iron_door[facing=south,half=upper,hinge=left,open=false,powered=false]");
        this.canvas.set(1, 2, DOOR_Z - 1, "stone_button[face=wall,facing=north,powered=false]");
        this.canvas.set(1, 2, DOOR_Z + 1, "stone_button[face=wall,facing=south,powered=false]");
    }

    private void way() {
        for (int x = -PAD_X; x <= PAD_X; x++) {
            for (int z = WAY_Z - 1; z <= WAY_Z; z++) {
                this.canvas.set(x, 0, z, StationCanvas.withLamps(x, z - 1, "purpur_block"));
            }
        }
    }
}
