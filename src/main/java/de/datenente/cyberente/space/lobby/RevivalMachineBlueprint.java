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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the capsules of the {@link BayBlueprint} into machines that give a new life: a base that glows, and on it a chamber between
 * glass, one block above the floor. Whoever comes out of it falls. Also for bays that are already there.
 *
 * <p>Pure data without the Bukkit API, so the layout can be tested.
 */
final class RevivalMachineBlueprint {

    private static final String BASE = "waxed_oxidized_copper_bulb[lit=true]";
    private static final String FRAME = "waxed_oxidized_cut_copper";
    private static final String GLASS = "light_blue_stained_glass";

    /** Of the chamber, from its floor. */
    static final int HEIGHT = 2;

    private static final int FEET = 2;

    /** Players stand in it and look into the room, to the south. */
    static final List<BlockPos> CHAMBERS = BayBlueprint.ARRIVALS.stream()
            .map(place -> new BlockPos(place.x(), FEET, place.z() - 2))
            .toList();

    private RevivalMachineBlueprint() {}

    /** Only what changes. */
    static Map<BlockPos, String> create() {
        StationCanvas canvas = new StationCanvas();
        for (BlockPos chamber : CHAMBERS) {
            canvas.set(chamber.x(), FEET - 1, chamber.z(), BASE);
            canvas.fill(chamber, chamber.up(HEIGHT - 1), StationCanvas.AIR);
            canvas.set(chamber.x(), FEET + HEIGHT, chamber.z(), StationCanvas.LAMP);
            wall(canvas, chamber.x() + 1, chamber.z());
        }
        wall(canvas, CHAMBERS.getFirst().x() - 1, CHAMBERS.getFirst().z());
        return canvas.blocks();
    }

    private static void wall(StationCanvas canvas, int x, int z) {
        canvas.set(x, FEET - 1, z, FRAME);
        canvas.fill(new BlockPos(x, FEET, z), new BlockPos(x, FEET + HEIGHT - 1, z), GLASS);
        canvas.set(x, FEET + HEIGHT, z, FRAME);
    }

    /** What the lobby with its bay looks like before. */
    static Map<BlockPos, String> before() {
        Map<BlockPos, String> lobby = new HashMap<>(LobbyBlueprint.create());
        lobby.putAll(BayBlueprint.create());
        return lobby;
    }
}
