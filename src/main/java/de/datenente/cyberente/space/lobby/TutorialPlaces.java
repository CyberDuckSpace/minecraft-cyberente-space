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
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.World;

/** Where players find something to do in the hall of the bases, each near the {@link TutorialSpot} of its world. Blocks with nothing in them. */
public enum TutorialPlaces {
    CRYSTAL(at(5, 1, 3)),
    /** In the air beside the model of Mars. */
    TARGETS(at(-3, 2, 7), at(3, 3, 7), at(-1, 5, 8)),
    /** One of them: behind the models and beside the doors. */
    HIDEOUTS(at(0, 1, 9), at(9, 1, 0), at(-9, 1, 0), at(6, 1, -6)),
    PLANTS(at(-5, 1, 3), at(-5, 1, -3), at(-3, 1, 5));

    private final List<BlockPos> blocks;

    TutorialPlaces(BlockPos... blocks) {
        this.blocks = List.of(blocks);
    }

    private static BlockPos at(int x, int y, int z) {
        return Hall.at(BasesHallBlueprint.DIRECTION_X, BasesHallBlueprint.DIRECTION_Z, x, y, z);
    }

    /** Relative to the middle of the lobby. */
    Stream<BlockPos> blocks() {
        return this.blocks.stream();
    }

    /** The corners of the blocks. */
    public List<Location> in(World lobby) {
        return this.blocks.stream()
                .map(pos -> new Location(lobby, pos.x(), LobbyGenerator.FLOOR_Y + pos.y(), pos.z()))
                .toList();
    }
}
