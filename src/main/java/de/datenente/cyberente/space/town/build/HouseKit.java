package de.datenente.cyberente.space.town.build;

/**
 * Half-timbered houses in the colours of a comic: the upper floor sticks out over the door, the gable looks at the street, and
 * over the door is a small roof like a beak.
 */
final class HouseKit {

    /** Half of the depth on the ground. */
    private static final int DEPTH = 3;

    /** The wall of the upper floor at the front. */
    private static final int FRONT = DEPTH + 1;

    /** The beam between the floors. */
    private static final int BEAM = 4;

    private static final int DOOR_STEP = FRONT + 1;

    /**
     * How a house looks.
     *
     * @param wall the block between the beams
     * @param wood of beams, door and shutters
     * @param roof the name of its stairs without the ending
     * @param half of its width
     * @param upper height of the upper floor
     */
    record Style(String wall, String wood, String roof, int half, int upper) {}

    private final Plot plot;
    private final Style style;
    private final String beam;

    private HouseKit(Plot plot, Style style) {
        this.plot = plot;
        this.style = style;
        this.beam = "stripped_" + style.wood() + "_log";
    }

    static void addTo(Plot plot, Style style, int number) {
        HouseKit house = new HouseKit(plot, style);
        house.ground();
        house.upperFloor();
        house.roof();
        house.front();
        house.inside();
        plot.home(number, 0, DOOR_STEP);
    }

    private int half() {
        return this.style.half();
    }

    /** Of the lowest row of the roof. */
    private int eaves() {
        return BEAM + this.style.upper();
    }

    private void ground() {
        int half = half();
        this.plot.fill(-DEPTH, 0, -half, DEPTH, 0, half, "stone_bricks");
        this.plot.fill(-DEPTH + 1, 0, -half + 1, DEPTH - 1, 0, half - 1, this.style.wood() + "_planks");
        walls(1, 1, -DEPTH, DEPTH, "stone_bricks");
        walls(2, 3, -DEPTH, DEPTH, this.style.wall());
        posts(1, 3, DEPTH);
        for (int side : new int[] {-half, half}) {
            this.plot.fill(-1, 2, side, 1, 2, side, "glass_pane");
        }
    }

    private void walls(int from, int to, int back, int front, String block) {
        int half = half();
        this.plot.fill(back, from, -half, back, to, half, block);
        this.plot.fill(front, from, -half, front, to, half, block);
        this.plot.fill(back, from, -half, front, to, -half, block);
        this.plot.fill(back, from, half, front, to, half, block);
    }

    private void posts(int from, int to, int front) {
        for (int side : new int[] {-half(), half()}) {
            for (int x : new int[] {-DEPTH, front}) {
                this.plot.fill(x, from, side, x, to, side, this.beam + "[axis=y]");
            }
        }
        this.plot.fill(-DEPTH, from, 0, -DEPTH, to, 0, this.beam + "[axis=y]");
    }

    private void upperFloor() {
        int half = half();
        this.plot.fill(-DEPTH, BEAM, -half, FRONT, BEAM, half, this.style.wood() + "_planks");
        for (int x : new int[] {-DEPTH, FRONT}) {
            this.plot.fill(x, BEAM, -half, x, BEAM, half, this.beam + "[axis=z]");
        }
        for (int side : new int[] {-half, half}) {
            this.plot.fill(-DEPTH + 1, BEAM, side, FRONT - 1, BEAM, side, this.beam + "[axis=x]");
            // What carries the part over the street
            this.plot.set(
                    FRONT, BEAM - 1, side, this.style.wood() + "_stairs[facing=west,half=top,shape=straight]");
        }
        walls(BEAM + 1, eaves(), -DEPTH, FRONT, this.style.wall());
        posts(BEAM + 1, eaves(), FRONT);
        for (int side : new int[] {-half, half}) {
            this.plot.set(0, BEAM + 2, side, "glass_pane");
        }
    }

    private void roof() {
        int half = half();
        String stairs = this.style.roof() + "_stairs[facing=%s,half=bottom,shape=straight]";
        for (int side = -half - 1; side <= half + 1; side++) {
            int y = eaves() + half + 1 - Math.abs(side);
            // The gable below it
            for (int gable = eaves() + 1; gable < y; gable++) {
                String block = side == 0 ? this.beam + "[axis=y]" : this.style.wall();
                this.plot.set(-DEPTH, gable, side, block);
                this.plot.set(FRONT, gable, side, block);
            }
            String tile = side == 0
                    ? this.style.roof() + "_slab[type=bottom]"
                    : stairs.formatted(side > 0 ? "north" : "south");
            this.plot.fill(-DEPTH - 1, y, side, FRONT + 1, y, side, tile);
        }
        chimney();
    }

    private void chimney() {
        int top = eaves() + half() + 2;
        this.plot.fill(-1, BEAM + 1, 2, -1, top, 2, "bricks");
        this.plot.set(-1, top + 1, 2, "campfire[facing=north,lit=true,signal_fire=false]");
    }

    /** Door and windows, with the beak between them and two eyes above. */
    private void front() {
        this.plot.door(DEPTH, this.style.wood());
        for (int side : new int[] {-2, 2}) {
            this.plot.set(DEPTH, 2, side, "glass_pane");
            this.plot.set(FRONT, BEAM - 1, side / 2, "lantern[hanging=true]");
        }
        this.plot.fill(FRONT + 1, BEAM, -1, FRONT + 1, BEAM, 1, "waxed_cut_copper_slab[type=top]");
        this.plot.set(FRONT + 2, BEAM, 0, "waxed_cut_copper_slab[type=top]");
        int eyes = BEAM + 2;
        for (int side : new int[] {-1, 1}) {
            this.plot.set(FRONT, eyes, side, "glass_pane");
            this.plot.set(FRONT + 1, eyes, 2 * side, shutter());
        }
        this.plot.set(FRONT, eyes, 0, this.beam + "[axis=y]");
        this.plot.set(FRONT, eaves() + half() - 1, 0, "glass");
    }

    private String shutter() {
        return this.style.wood() + "_trapdoor[facing=east,half=bottom,open=true,powered=false]";
    }

    /** A nest, a table and light. */
    private void inside() {
        int wall = half() - 1;
        this.plot.set(-DEPTH + 1, 1, -wall, "hay_block[axis=y]");
        this.plot.set(-DEPTH + 1, 2, -wall, "yellow_carpet");
        this.plot.set(-DEPTH + 2, 1, -wall, "hay_block[axis=y]");
        this.plot.set(-DEPTH + 2, 2, -wall, "yellow_carpet");
        this.plot.set(-DEPTH + 1, 1, wall, "bookshelf");
        this.plot.set(1, 1, wall, this.style.wood() + "_slab[type=top]");
        this.plot.set(1, 2, wall, "potted_poppy");
        this.plot.set(0, BEAM - 1, 0, "lantern[hanging=true]");
        // Nobody gets up there, and in the dark there would be monsters
        this.plot.set(0, BEAM + 1, 0, "lantern[hanging=false]");
    }
}
