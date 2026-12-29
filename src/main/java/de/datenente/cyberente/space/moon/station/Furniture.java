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

/**
 * Puts things into a room of a blueprint, relative to the middle of the room and its floor. Rooms are drawn with their
 * entrance in the west.
 */
public final class Furniture {

    private static final String BED = "%s_bed[facing=%s,occupied=false,part=%s]";

    private final StationCanvas canvas;
    private final BlockPos middle;
    private final Turn turn;
    private final Palette palette;

    public Furniture(StationCanvas canvas, BlockPos middle, Turn turn, Palette palette) {
        this.canvas = canvas;
        this.middle = middle;
        this.turn = turn;
        this.palette = palette;
    }

    public void set(int x, int y, int z, String block) {
        BlockPos pos = this.turn.place(new BlockPos(x, y, z)).plus(this.middle);
        this.canvas.set(pos.x(), pos.y(), pos.z(), this.turn.block(block));
    }

    /** Along the x-axis, both ends included. */
    public void row(int fromX, int toX, int y, int z, String block) {
        for (int x = fromX; x <= toX; x++) set(x, y, z, block);
    }

    /** With its head against the wall in the north or south. */
    public void bed(int x, int head, String color) {
        boolean north = head < 0;
        String facing = north ? "north" : "south";
        set(x, 1, head, BED.formatted(color, facing, "head"));
        set(x, 1, head + (north ? 1 : -1), BED.formatted(color, facing, "foot"));
    }

    public void bed(int x, int head) {
        bed(x, head, this.palette.color());
    }

    /** @param facing where it opens to */
    public void chest(int x, int z, String facing) {
        set(x, 1, z, "chest[facing=" + facing + ",type=single,waterlogged=false]");
    }

    /** The one all players share. */
    public void stationChest(int x, int z, String facing) {
        set(x, 1, z, "trapped_chest[facing=" + facing + ",type=single,waterlogged=false]");
    }

    public void enderChest(int x, int z, String facing) {
        set(x, 1, z, "ender_chest[facing=" + facing + ",waterlogged=false]");
    }

    /** @param back where its back is */
    public void seat(int x, int z, String back) {
        set(x, 1, z, "smooth_quartz_stairs[facing=" + back + ",half=bottom,shape=straight,waterlogged=false]");
    }

    /** A thin table top. */
    public void table(int fromX, int toX, int z) {
        row(fromX, toX, 1, z, "smooth_quartz_slab[type=top,waterlogged=false]");
    }

    public Palette palette() {
        return this.palette;
    }
}
