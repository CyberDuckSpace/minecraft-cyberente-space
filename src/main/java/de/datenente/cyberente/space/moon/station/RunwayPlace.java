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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.missions.Planet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;

/**
 * A place for the runway beside the landing pad, relative to the middle of the pad and its floor.
 *
 * @param side of the pad on which it lies
 * @param middle of the runway
 * @param solid what belongs to it, see {@link StationZone.Building}
 */
record RunwayPlace(
        BlockFace side, BlockPos middle, Turn turn, Map<BlockPos, String> blocks, Map<BlockPos, Material> solid) {

    static final int TRANSITION = 8;

    /** The best first: beside pads in the east and west of the station, away from its wings. */
    private static final List<BlockFace> SIDES =
            List.of(BlockFace.SOUTH, BlockFace.NORTH, BlockFace.EAST, BlockFace.WEST);

    private static final List<RunwayPlace> ON_MOON = onAllSides(Palette.MOON);
    private static final List<RunwayPlace> ON_MARS = onAllSides(Palette.MARS);

    private static List<RunwayPlace> onAllSides(Palette palette) {
        Map<BlockPos, String> runway = RunwayBlueprint.create(palette.ground());
        return SIDES.stream().map(side -> of(side, runway)).toList();
    }

    private static RunwayPlace of(BlockFace side, Map<BlockPos, String> runway) {
        BlockFace along = side.getModX() == 0 ? BlockFace.EAST : BlockFace.SOUTH;
        Turn turn = new Turn(along, side);
        BlockPos middle = turn.place(new BlockPos(0, 0, RunwayBlueprint.PAD_DISTANCE));
        Map<BlockPos, String> blocks = turn.blocks(runway, new BlockPos(0, 0, 0));
        return new RunwayPlace(side, middle, turn, blocks, StationZone.solid(blocks));
    }

    /** @param station the side of the pad on which the station stands: there is no room */
    static List<RunwayPlace> besides(Planet planet, BlockFace station) {
        return all(planet).filter(place -> place.side() != station).toList();
    }

    private static Stream<RunwayPlace> all(Planet planet) {
        return switch (planet) {
            case MOON -> ON_MOON.stream();
            case MARS -> ON_MARS.stream();
            case EARTH, NETHER, END, VERDANIA -> throw new IllegalArgumentException("No runway on " + planet.id());
        };
    }

    /** The place with this middle. */
    static Optional<RunwayPlace> at(Planet planet, BlockPos middle) {
        return all(planet).filter(place -> place.middle().equals(middle)).findFirst();
    }

    /** The flat ground, relative to the middle of the runway. */
    Area ground() {
        BlockPos corner = RunwayBlueprint.RUNWAY_CORNER;
        BlockPos opposite = new BlockPos(-corner.x(), 0, -corner.z());
        BlockPos way = RunwayBlueprint.WAY_CORNER;
        return rectangle(corner, opposite).and(rectangle(way, new BlockPos(-way.x(), 0, 0)));
    }

    private Area rectangle(BlockPos corner, BlockPos opposite) {
        return Area.rectangle(this.turn.place(corner), this.turn.place(opposite));
    }

    /** Where somebody stands at one end, relative to the middle. */
    BlockPos end(boolean first) {
        return this.turn.place(new BlockPos(first ? -RunwayBlueprint.HALF_LENGTH : RunwayBlueprint.HALF_LENGTH, 1, 0));
    }
}
