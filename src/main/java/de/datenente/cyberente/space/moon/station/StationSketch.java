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

import de.datenente.cyberente.space.moon.station.StationWing.Place;
import de.datenente.cyberente.space.moon.station.WingBlueprint.Rooms;
import de.datenente.cyberente.space.town.build.Joints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntFunction;
import org.bukkit.block.BlockFace;

/** What the two large stations have in common while they are drawn: wings, signs and posts. */
final class StationSketch {

    /** Over a door or the way into a corridor. */
    private static final int OVER_DOOR = 4;

    /** From the middle of a dome of a wing to the signs over its ways out. */
    private static final int WAY_OUT = 8;

    final StationCanvas canvas = new StationCanvas();
    final StationShapes rooms = new StationShapes();
    private final Map<BlockPos, String> signs = new HashMap<>();
    private final List<Roof> roofs = new ArrayList<>();
    private final String signBlock;

    /**
     * The flat roof of a square room.
     *
     * @param middle at its height
     */
    record Roof(BlockPos middle, int half) {}

    /** @param wood of the signs */
    StationSketch(String wood) {
        this.signBlock = wood + "_wall_sign[facing=%s,waterlogged=false]";
    }

    /**
     * A sign on a wall.
     *
     * @param facing where it looks
     * @param text its key
     */
    void sign(BlockPos pos, BlockFace facing, String text) {
        this.canvas.set(pos.x(), pos.y(), pos.z(), this.signBlock.formatted(name(facing)));
        this.signs.put(pos, text);
    }

    /** A wing with signs to its rooms. */
    void wing(Place wing, Rooms names) {
        this.canvas.add(wing.blocks());
        Turn turn = Turn.outwards(wing.direction());
        BlockPos middle = turn.place(new BlockPos(WingBlueprint.DOME_X, 0, 0)).plus(wing.gate());
        this.rooms.dome(middle, WingBlueprint.DOME_RADIUS);
        this.rooms.box(wing.gate(), middle, StationCanvas.CORRIDOR_ROOF);
        room(turn, middle, BlockFace.NORTH, names.north().sign());
        room(turn, middle, BlockFace.EAST, names.end().sign());
        room(turn, middle, BlockFace.SOUTH, names.south().sign());
        wayOut(turn, middle, BlockFace.WEST, "station.sign.back");
    }

    /** @param side in the blueprint of the wing */
    private void room(Turn turn, BlockPos dome, BlockFace side, String text) {
        wayOut(turn, dome, side, text);
        int half = RoomStyle.HALF;
        BlockPos room = turn.place(step(side, WingBlueprint.ROOM_DISTANCE)).plus(dome);
        this.rooms.box(
                room.plus(new BlockPos(-half, 0, -half)), room.plus(new BlockPos(half, 0, half)), RoomStyle.ROOF);
        this.rooms.box(dome, room, StationCanvas.CORRIDOR_ROOF);
        this.roofs.add(new Roof(room.up(RoomStyle.ROOF), half));
    }

    /** Those of the wings. */
    List<Roof> roofs() {
        return List.copyOf(this.roofs);
    }

    /**
     * Something all around the edge of a roof.
     *
     * @param edge the block for each step along it
     */
    void edge(Roof roof, IntFunction<String> edge) {
        int half = roof.half();
        int x = roof.middle().x();
        int y = roof.middle().y() + 1;
        int z = roof.middle().z();
        for (int along = -half; along <= half; along++) {
            String block = edge.apply(along + half);
            for (int side : new int[] {-half, half}) {
                this.canvas.set(x + along, y, z + side, block);
                this.canvas.set(x + side, y, z + along, block);
            }
        }
    }

    private void wayOut(Turn turn, BlockPos dome, BlockFace side, String text) {
        BlockPos pos = turn.place(step(side, WAY_OUT)).plus(dome).up(OVER_DOOR);
        sign(pos, turn.side(side.getOppositeFace()), text);
    }

    private static BlockPos step(BlockFace side, int blocks) {
        return new BlockPos(side.getModX() * blocks, 0, side.getModZ() * blocks);
    }

    /** A lamp on a post. */
    void lamp(int x, int z, String post, String lamp) {
        this.canvas.fill(new BlockPos(x, 1, z), new BlockPos(x, 3, z), post);
        this.canvas.set(x, 4, z, lamp);
    }

    /**
     * A door across a way in the south or north, with a button on both sides, against monsters.
     *
     * @param outwards where the way leads out
     */
    void airlock(BlockPos threshold, BlockFace outwards) {
        int x = threshold.x();
        int z = threshold.z();
        this.canvas.fill(new BlockPos(x - 1, 1, z), new BlockPos(x + 1, 3, z), StationCanvas.WALL);
        String door = "iron_door[facing=" + name(outwards) + ",half=%s,hinge=left,open=false,powered=false]";
        this.canvas.set(x, 1, z, door.formatted("lower"));
        this.canvas.set(x, 2, z, door.formatted("upper"));
        for (BlockFace side : List.of(BlockFace.NORTH, BlockFace.SOUTH)) {
            this.canvas.set(
                    x + 1, 2, z + side.getModZ(), "stone_button[face=wall,facing=" + name(side) + ",powered=false]");
        }
    }

    StationLayout finish(Terrain terrain, String ground, List<LaserTower.Place> lasers) {
        this.canvas.foundation(ground);
        return new StationLayout(
                Joints.join(this.canvas.blocks()), terrain, this.rooms, Map.copyOf(this.signs), List.copyOf(lasers));
    }

    static String name(BlockFace face) {
        return face.name().toLowerCase(Locale.ROOT);
    }
}
