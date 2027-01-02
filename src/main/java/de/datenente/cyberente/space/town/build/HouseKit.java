package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import org.jspecify.annotations.Nullable;

/**
 * Half-timbered houses in the colours of a comic: the upper floor sticks out over the door, the gable looks at the street, and
 * over the door is a small roof like a beak.
 */
final class HouseKit {

    /** Half of the width on the ground. */
    static final int HALF = 3;

    /** Half of the depth on the ground. */
    private static final int DEPTH = 3;

    /** The wall of the upper floor at the front. */
    static final int FRONT = DEPTH + 1;

    /** The beam between the floors. */
    static final int BEAM = 4;

    private static final int DOOR_STEP = FRONT + 1;

    /**
     * How a house looks.
     *
     * @param wall the block between the beams
     * @param wood of beams, door and shutters
     * @param roof the name of its stairs without the ending
     * @param upper height of the upper floor
     * @param shape how crooked it is
     * @param shop what is sold there; null in a house where somebody only lives
     */
    record Style(String wall, String wood, String roof, int upper, HouseShape shape, @Nullable Shop shop) {}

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
        HouseRoof roof = new HouseRoof(plot, style, house.eaves(), -DEPTH, FRONT);
        roof.build();
        house.front();
        house.letterBox(number);
        house.inside();
        if (style.shop() != null) ShopKit.addTo(plot, style.shop(), roof);
        plot.home(number, 0, DOOR_STEP);
    }

    /** Of the lowest row of the roof. */
    private int eaves() {
        return BEAM + this.style.upper();
    }

    private void ground() {
        this.plot.fill(-DEPTH, 0, -HALF, DEPTH, 0, HALF, "stone_bricks");
        this.plot.fill(-DEPTH + 1, 0, -HALF + 1, DEPTH - 1, 0, HALF - 1, this.style.wood() + "_planks");
        walls(1, 1, DEPTH, -HALF, HALF, "stone_bricks");
        walls(2, 3, DEPTH, -HALF, HALF, this.style.wall());
        posts(1, 3, DEPTH, -HALF, HALF);
        for (int side : new int[] {-HALF, HALF}) {
            this.plot.fill(-1, 2, side, 1, 2, side, "glass_pane");
        }
    }

    private void walls(int from, int to, int front, int left, int right, String block) {
        this.plot.fill(-DEPTH, from, left, -DEPTH, to, right, block);
        this.plot.fill(front, from, left, front, to, right, block);
        this.plot.fill(-DEPTH, from, left, front, to, left, block);
        this.plot.fill(-DEPTH, from, right, front, to, right, block);
    }

    private void posts(int from, int to, int front, int left, int right) {
        for (int side : new int[] {left, right}) {
            for (int x : new int[] {-DEPTH, front}) {
                this.plot.fill(x, from, side, x, to, side, this.beam + "[axis=y]");
            }
        }
        int middle = (left + right) / 2;
        this.plot.fill(-DEPTH, from, middle, -DEPTH, to, middle, this.beam + "[axis=y]");
    }

    private void upperFloor() {
        HouseShape shape = this.style.shape();
        int left = shape.lean() - HALF - shape.bulge();
        int right = shape.lean() + HALF + shape.bulge();
        beams(Math.min(-HALF, left), Math.max(HALF, right));
        for (int side : new int[] {-HALF, HALF}) {
            // What carries the part over the street
            this.plot.set(FRONT, BEAM - 1, side, bracket("west"));
        }
        for (int x = -DEPTH; x <= DEPTH; x += 2) {
            if (left < -HALF) this.plot.set(x, BEAM - 1, left, bracket("south"));
            if (right > HALF) this.plot.set(x, BEAM - 1, right, bracket("north"));
        }
        walls(BEAM + 1, eaves(), FRONT, left, right, this.style.wall());
        posts(BEAM + 1, eaves(), FRONT, left, right);
        for (int side : new int[] {left, right}) {
            this.plot.set(0, BEAM + 2, side, "glass_pane");
        }
    }

    private void beams(int left, int right) {
        this.plot.fill(-DEPTH, BEAM, left, FRONT, BEAM, right, this.style.wood() + "_planks");
        for (int x : new int[] {-DEPTH, FRONT}) {
            this.plot.fill(x, BEAM, left, x, BEAM, right, this.beam + "[axis=z]");
        }
        for (int side : new int[] {left, right}) {
            this.plot.fill(-DEPTH + 1, BEAM, side, FRONT - 1, BEAM, side, this.beam + "[axis=x]");
        }
    }

    private String bracket(String wall) {
        return this.style.wood() + "_stairs[facing=" + wall + ",half=top,shape=straight]";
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
        int middle = this.style.shape().lean();
        for (int side : new int[] {-1, 1}) {
            // A crooked house squints
            int eye = BEAM + (this.style.shape().isCrooked() && side > 0 ? 3 : 2);
            this.plot.set(FRONT, eye, middle + side, "glass_pane");
            this.plot.set(FRONT + 1, eye, middle + 2 * side, shutter());
        }
        this.plot.set(FRONT, BEAM + 2, middle, this.beam + "[axis=y]");
    }

    private void letterBox(int number) {
        this.plot.set(FRONT, 1, -HALF, this.style.wood() + "_fence");
        this.plot.set(FRONT, 2, -HALF, LetterBoxes.BLOCK);
        this.plot.spot("letter_box_" + number, Kind.LETTER_BOX, FRONT, 2, -HALF);
    }

    private String shutter() {
        return this.style.wood() + "_trapdoor[facing=east,half=bottom,open=true,powered=false]";
    }

    /** A nest, a table and light. */
    private void inside() {
        int wall = HALF - 1;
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
