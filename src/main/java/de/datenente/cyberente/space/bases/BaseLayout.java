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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.AirBlocks;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Furniture;
import de.datenente.cyberente.space.moon.station.Palette;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.Locale;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * How small bases are built, with the door in the east. All of a base is one tight room; see {@link BasePlan} for what comes
 * out. Worlds save the name of the layout, so none may be renamed.
 */
enum BaseLayout {
    /** One square room. */
    CABIN(5) {
        @Override
        void build(Builder base) {
            base.canvas.room(-2, 0, 7, ROOF, "birch_planks");
            Furniture room = base.furniture(-2);
            for (int x = -5; x <= -1; x += 2) {
                room.bed(x, -6);
                room.set(x + 1, 1, -6, COUNTER);
            }
            storage(room, 2, -6);
            base.generator(-6, 3);
            workbenches(room, 0, 6);
            room.set(6, 1, 6, PLANT);
            room.set(-6, 1, 6, "bookshelf");
            room.set(-6, 2, 6, "bookshelf");
            base.ducts(-5, 3);
        }
    },
    /** A dome with a short way in. */
    DOME(8) {
        @Override
        void build(Builder base) {
            base.canvas.dome(-3, 0, 9, "smooth_quartz");
            base.canvas.corridor(-3, 0, BlockFace.EAST, 8, 11, "smooth_quartz");
            Furniture dome = base.furniture(-3);
            for (int x = -3; x <= 1; x += 2) dome.bed(x, -6);
            storage(dome, -3, 6);
            workbenches(dome, -1, -3);
            base.generator(-7, 3);
            dome.set(-6, 1, 0, COUNTER);
            dome.set(-6, 2, 0, PLANT);
            for (int z : new int[] {-4, 4}) {
                dome.set(4, 1, z, "quartz_pillar[axis=y]");
                dome.set(4, 2, z, "quartz_pillar[axis=y]");
                dome.set(4, 3, z, StationCanvas.LAMP);
            }
            base.ducts(-6, 7);
        }
    },
    /** A room to work in, and a dome to sleep in behind it. */
    TWIN(10) {
        @Override
        void build(Builder base) {
            base.canvas.dome(-8, 0, 7, "smooth_quartz");
            base.canvas.room(5, 0, 5, ROOF, "light_gray_concrete");
            base.canvas.corridor(-8, 0, BlockFace.EAST, 6, 8, "smooth_quartz");
            Furniture dome = base.furniture(-8);
            for (int x = -2; x <= 2; x += 2) dome.bed(x, -4);
            dome.row(-1, 1, 1, 4, "bookshelf");
            dome.set(0, 2, 4, PLANT);
            Furniture room = base.furniture(5);
            storage(room, -4, -4);
            workbenches(room, 0, 4);
            base.generator(3, 3);
            base.ducts(-9, 8);
        }
    },
    /** A room with a greenhouse behind it. */
    GARDEN(9) {
        @Override
        void build(Builder base) {
            base.canvas.dome(-9, 0, 7, "grass_block[snowy=false]");
            base.canvas.room(3, 0, 6, ROOF, "birch_planks");
            base.canvas.corridor(-9, 0, BlockFace.EAST, 6, 6, "smooth_quartz");
            Furniture dome = base.furniture(-9);
            for (int side : new int[] {-1, 1}) {
                String crop = side < 0 ? "wheat[age=3]" : "potatoes[age=3]";
                for (int x = -2; x <= 2; x++) {
                    dome.set(x, 0, side * 2, "water[level=0]");
                    dome.set(x, 0, side * 3, "farmland[moisture=7]");
                    dome.set(x, 1, side * 3, crop);
                    dome.set(x, 0, side * 4, "farmland[moisture=7]");
                    dome.set(x, 1, side * 4, crop);
                }
            }
            dome.set(-5, 1, 0, "composter[level=0]");
            Furniture room = base.furniture(3);
            room.bed(-5, -5);
            room.bed(-3, -5);
            storage(room, 0, -5);
            base.generator(0, 3);
            workbenches(room, 0, 5);
            room.set(5, 1, 5, PLANT);
            base.ducts(-10, 7);
        }
    };

    static final String GENERATOR = AirBlock.GENERATOR.name().toLowerCase(Locale.ROOT);
    static final String DUCT = AirBlock.DUCT.name().toLowerCase(Locale.ROOT);

    /** Holds the one-time loot of a side base; a barrel is no storage chest. */
    static final String LOOT = "barrel[facing=up,open=false]";

    private static final int ROOF = 5;
    private static final String COUNTER = "smooth_quartz";
    private static final String PLANT = "potted_fern";
    private static final String PAVING = "gray_concrete";
    private static final int APRON_LENGTH = 4;
    private static final int APRON_HALF = 3;

    /** Of the mast and the solar panels, north and south of the middle. */
    private static final int OUTSIDE_Z = 12;

    private final int door;

    /** @param door x of the door */
    BaseLayout(int door) {
        this.door = door;
    }

    abstract void build(Builder base);

    /** Where somebody arrives: behind the door. */
    BlockPos arrival() {
        return new BlockPos(this.door - 2, 1, 0);
    }

    /** The middle of the landing pad, right behind the paved ground in front of the door. */
    BlockPos pad() {
        return new BlockPos(this.door + APRON_LENGTH + SmallPad.RADIUS + 1, 0, 0);
    }

    /** All blocks, without the damage of broken bases. */
    Map<BlockPos, String> blocks(Palette palette, boolean hasPad) {
        Builder base = new Builder(palette);
        build(base);
        apron(base.canvas);
        mast(base.canvas);
        solarPanels(base.canvas);
        if (hasPad) SmallPad.addTo(base.canvas, pad().x());
        base.canvas.foundation(palette.ground());
        return base.canvas.blocks();
    }

    /** A canvas and what every layout needs. */
    static final class Builder {

        private static final Turn STRAIGHT = new Turn(BlockFace.EAST, BlockFace.SOUTH);

        private final StationCanvas canvas = new StationCanvas();
        private final Palette palette;

        private Builder(Palette palette) {
            this.palette = palette;
        }

        /** @param x of the middle of the room */
        private Furniture furniture(int x) {
            return new Furniture(this.canvas, new BlockPos(x, 0, 0), STRAIGHT, this.palette);
        }

        /** It stands on metal. */
        private void generator(int x, int z) {
            BlockPos generator = new BlockPos(x, 1, z);
            for (BlockPos metal : AirBlocks.base(generator)) {
                this.canvas.set(metal.x(), metal.y(), metal.z(), "iron_block");
            }
            this.canvas.set(x, 1, z, GENERATOR);
        }

        /** From one end of the base to the other, past the metal of the generator. */
        private void ducts(int fromX, int toX) {
            for (int x = fromX; x <= toX; x++) this.canvas.set(x, 0, 1, DUCT);
        }
    }

    // region Parts
    /** A chest for the own storage, one for all and the ender chest, with their backs to the wall. The door is in the east. */
    private static void storage(Furniture room, int x, int wall) {
        String facing = wall < 0 ? "south" : "north";
        room.enderChest(x, wall, facing);
        room.stationChest(x + 2, wall, facing);
        room.chest(x + 4, wall, facing);
    }

    private static void workbenches(Furniture room, int x, int wall) {
        room.set(x, 1, wall, "crafting_table");
        room.set(x + 1, 1, wall, "furnace[facing=" + (wall < 0 ? "south" : "north") + ",lit=false]");
        room.set(x + 3, 1, wall, LOOT);
    }

    /** Paved ground with two lamps in front of the door. */
    private void apron(StationCanvas canvas) {
        int start = this.door + 1;
        int end = this.door + APRON_LENGTH;
        for (int x = start; x <= end; x++) {
            for (int z = -APRON_HALF; z <= APRON_HALF; z++) canvas.set(x, 0, z, StationCanvas.withLamps(x, z, PAVING));
        }
        for (int x = start; x <= end; x++)
            canvas.fill(new BlockPos(x, 1, -1), new BlockPos(x, 3, 1), StationCanvas.AIR);
        canvas.airlock(this.door);
        for (int z : new int[] {-APRON_HALF, APRON_HALF}) {
            canvas.set(end, 0, z, "yellow_concrete");
            canvas.set(end, 1, z, "quartz_pillar[axis=y]");
            canvas.set(end, 2, z, StationCanvas.LAMP);
        }
    }

    /** High enough to be seen from far away. */
    private static void mast(StationCanvas canvas) {
        canvas.set(0, 0, -OUTSIDE_Z, "iron_block");
        canvas.fill(new BlockPos(0, 1, -OUTSIDE_Z), new BlockPos(0, 9, -OUTSIDE_Z), "quartz_pillar[axis=y]");
        canvas.set(0, 10, -OUTSIDE_Z, StationCanvas.LAMP);
        canvas.set(0, 11, -OUTSIDE_Z, "end_rod[facing=up]");
    }

    private static void solarPanels(StationCanvas canvas) {
        for (int x : new int[] {-3, 3}) {
            canvas.set(x, 0, OUTSIDE_Z, PAVING);
            canvas.fill(new BlockPos(x, 1, OUTSIDE_Z), new BlockPos(x, 2, OUTSIDE_Z), "quartz_pillar[axis=y]");
            canvas.fill(
                    new BlockPos(x - 2, 3, OUTSIDE_Z - 1),
                    new BlockPos(x + 2, 3, OUTSIDE_Z + 1),
                    "daylight_detector[inverted=false]");
        }
    }
    // endregion

}
