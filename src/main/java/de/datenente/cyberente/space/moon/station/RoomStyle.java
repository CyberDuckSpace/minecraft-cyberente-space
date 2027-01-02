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
 * What the square rooms of the wings are for. The way from the entrance in the west to the wall in the east stays free:
 * another wing may begin there.
 */
enum RoomStyle {
    /** A kitchen and two tables. */
    MESS("smooth_quartz", "station.sign.mess") {
        @Override
        void furnish(Furniture room) {
            room.set(-5, 1, -END, "smoker[facing=south,lit=false]");
            room.set(-4, 1, -END, "furnace[facing=south,lit=false]");
            room.set(-3, 1, -END, "crafting_table");
            room.set(-2, 1, -END, "water_cauldron[level=3]");
            room.row(-1, 3, 1, -END, COUNTER);
            room.set(1, 2, -END, PLANT);
            room.set(4, 1, -END, "melon");
            room.set(5, 1, -END, "hay_block[axis=y]");
            for (int x : new int[] {-4, 2}) {
                room.table(x, x + 2, 4);
                room.set(x + 1, 2, 4, PLANT);
                for (int seat = x; seat <= x + 2; seat += 2) {
                    room.seat(seat, 3, "north");
                    room.seat(seat, 5, "south");
                }
            }
        }
    },
    DORMITORY("birch_planks", "station.sign.dormitory") {
        @Override
        void furnish(Furniture room) {
            room.row(-5, 5, 1, 0, room.palette().color() + "_carpet");
            for (int wall : new int[] {-END, END}) {
                for (int x = -5; x <= 4; x += 3) {
                    room.bed(x, wall);
                    room.set(x + 1, 1, wall, COUNTER);
                }
                room.set(-1, 2, wall, PLANT);
            }
        }
    },
    WORKSHOP("light_gray_concrete", "station.sign.workshop") {
        @Override
        void furnish(Furniture room) {
            room.set(-5, 1, -END, "crafting_table");
            room.set(-4, 1, -END, "smithing_table");
            room.set(-3, 1, -END, "stonecutter[facing=south]");
            room.set(-1, 1, -END, "grindstone[face=floor,facing=south]");
            room.set(1, 1, -END, "loom[facing=south]");
            room.set(2, 1, -END, "cartography_table");
            room.set(3, 1, -END, "fletching_table");
            room.set(-5, 1, END, "blast_furnace[facing=north,lit=false]");
            room.set(-4, 1, END, "furnace[facing=north,lit=false]");
            room.set(-2, 1, END, "crafting_table");
            crates(room, 3, END);
        }
    },
    /** The chests of the station, more than in the first rooms. */
    STOREROOM("gray_concrete", "station.sign.storeroom") {
        @Override
        void furnish(Furniture room) {
            for (int x : new int[] {-5, -3}) {
                room.chest(x, -END, "south");
                room.chest(x, END, "north");
            }
            room.enderChest(-1, -END, "south");
            crates(room, 3, END);
            crates(room, 3, -END);
            room.row(0, 1, 1, END, "yellow_concrete");
        }
    },
    GREENHOUSE("grass_block[snowy=false]", "station.sign.greenhouse") {
        @Override
        void furnish(Furniture room) {
            field(room, -5, "wheat[age=3]", "carrots[age=3]");
            field(room, 2, "potatoes[age=3]", "beetroots[age=1]");
            room.set(-END, 1, -END, "composter[level=0]");
            room.set(-END, 1, END, "crafting_table");
        }
    },
    /** Desks in front of screens. */
    CONTROL("light_gray_concrete", "station.sign.control") {
        @Override
        void furnish(Furniture room) {
            for (int side : new int[] {-1, 1}) {
                for (int z = 2; z <= 5; z++) {
                    room.set(END, 1, side * z, "gray_concrete");
                    room.set(END, 2, side * z, z % 3 == 0 ? StationCanvas.LAMP : "black_concrete");
                    room.set(END, 3, side * z, "black_concrete");
                    room.set(END - 2, 1, side * z, "smooth_quartz_slab[type=top,waterlogged=false]");
                }
                room.seat(END - 3, side * 3, "west");
                room.seat(END - 3, side * 5, "west");
            }
            room.row(-5, -1, 1, -END, "bookshelf");
            room.row(-5, -1, 2, -END, "bookshelf");
            room.set(-5, 1, END, "cartography_table");
            room.row(-4, -2, 1, END, COUNTER);
            room.set(-3, 2, END, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        }
    },
    MEDBAY("white_concrete", "station.sign.medbay") {
        @Override
        void furnish(Furniture room) {
            for (int x = -5; x <= 4; x += 3) {
                room.bed(x, -END, "white");
                room.set(x + 1, 1, -END, COUNTER);
            }
            room.set(-1, 2, -END, PLANT);
            room.row(-5, 0, 1, END, COUNTER);
            room.set(-4, 2, END, "brewing_stand");
            room.set(-1, 2, END, PLANT);
            room.set(1, 1, END, "water_cauldron[level=3]");
            // A red cross in the floor
            room.row(3, 5, 0, 4, "red_concrete");
            room.set(4, 0, 3, "red_concrete");
            room.set(4, 0, 5, "red_concrete");
        }
    },
    /** Racks along the walls, and something to aim at. */
    ARMORY("gray_concrete", "station.sign.armory") {
        @Override
        void furnish(Furniture room) {
            for (int wall : new int[] {-END, END}) {
                String facing = wall < 0 ? "south" : "north";
                room.row(-5, 2, 1, wall, "polished_blackstone_bricks");
                room.row(-5, 2, 3, wall, "polished_blackstone_bricks");
                for (int x = -5; x <= 1; x += 3) {
                    room.set(x, 2, wall, "iron_block");
                    room.set(x + 1, 2, wall, "lightning_rod[facing=up,powered=false,waterlogged=false]");
                }
                room.set(4, 1, wall, "anvil[facing=east]");
                room.set(5, 1, wall, "grindstone[face=floor,facing=" + facing + "]");
            }
            room.set(END, 2, -3, "target[power=0]");
            room.set(END, 2, 3, "target[power=0]");
            room.row(-3, 1, 0, 3, "red_concrete");
            room.row(-3, 1, 0, -3, "red_concrete");
        }
    },
    /** A table with a map, and banners: here missions are talked about. */
    HALL("gray_concrete", "station.sign.hall") {
        @Override
        void furnish(Furniture room) {
            for (int side : new int[] {-1, 1}) {
                for (int z = 3; z <= 4; z++) {
                    room.row(-2, 2, 1, side * z, COUNTER);
                }
                room.row(-1, 1, 2, side * 3, room.palette().color() + "_carpet");
                room.set(-2, 2, side * 4, PLANT);
                room.set(2, 2, side * 4, StationCanvas.LAMP);
                for (int x = -2; x <= 2; x += 2) room.seat(x, side * 5, side < 0 ? "north" : "south");
                String facing = side < 0 ? "south" : "north";
                for (int x : new int[] {-5, 5}) {
                    room.set(x, 3, side * END, room.palette().color() + "_wall_banner[facing=" + facing + "]");
                    room.set(x, 1, side * END, "bookshelf");
                }
            }
            room.row(-5, 5, 0, -1, room.palette().color() + "_concrete");
            room.row(-5, 5, 0, 1, room.palette().color() + "_concrete");
        }
    };

    /** Half the outer width of a room and the height of its roof. */
    static final int HALF = 7;

    static final int ROOF = 5;

    /** From the middle to the last free block in front of a wall. */
    private static final int END = HALF - 1;

    private static final String COUNTER = "smooth_quartz";
    private static final String PLANT = "potted_fern";

    private final String floor;
    private final String sign;

    /** @param sign the key of the text on the sign to it */
    RoomStyle(String floor, String sign) {
        this.floor = floor;
        this.sign = sign;
    }

    String sign() {
        return this.sign;
    }

    String floor() {
        return this.floor;
    }

    abstract void furnish(Furniture room);

    /** A pile in the corner. */
    private static void crates(Furniture room, int x, int wall) {
        int inwards = wall > 0 ? -1 : 1;
        room.row(x, END, 1, wall, "stripped_spruce_log[axis=x]");
        room.row(x + 1, END, 2, wall, "stripped_spruce_log[axis=x]");
        room.row(x + 1, END, 1, wall + inwards, "spruce_planks");
        room.set(END, 2, wall + inwards, "yellow_concrete");
    }

    /** Four rows with water between them. */
    private static void field(Furniture room, int fromZ, String first, String second) {
        for (int x = -4; x <= 5; x++) {
            for (int row = 0; row < 4; row++) {
                boolean water = row == 2;
                room.set(x, 0, fromZ + row, water ? "water[level=0]" : "farmland[moisture=7]");
                if (!water) room.set(x, 1, fromZ + row, x < 1 ? first : second);
            }
        }
    }
}
