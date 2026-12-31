package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import org.bukkit.block.BlockFace;

/** The town hall in the north of the pond: a wide house with a clock tower over its door. */
final class TownHallKit {

    static final int X = 0;
    static final int Z = -30;

    private static final int DEPTH = 5;
    private static final int HALF = 9;
    private static final int BEAM = 5;
    private static final int EAVES = 9;

    /** The tower stands in front of the house. */
    private static final int TOWER_BACK = DEPTH - 1;

    private static final int TOWER_FRONT = TOWER_BACK + 4;
    private static final int TOWER_HALF = 2;
    private static final int CLOCK = 16;
    private static final int TOWER_TOP = CLOCK + 2;

    private static final String WALL = "white_concrete";
    private static final String BEAMS = "stripped_dark_oak_log";
    private static final String PLANKS = "dark_oak_planks";
    private static final String ROOF = "waxed_oxidized_cut_copper";
    private static final String STAIRS = "%s_stairs[facing=%s,half=bottom,shape=straight]";

    private final Plot plot;

    private TownHallKit(Plot plot) {
        this.plot = plot;
    }

    static void addTo(TownDraft town, int number) {
        TownHallKit hall = new TownHallKit(new Plot(town, X, Z, BlockFace.SOUTH));
        hall.house();
        hall.roof();
        hall.tower();
        hall.clock();
        hall.spire();
        hall.inside();
        hall.plot.home(number, 0, TOWER_FRONT + 2);
        hall.plot.spot("hall", Kind.HALL, TOWER_FRONT + 3, 3);
        hall.plot.spot("repair_clock", Kind.REPAIR, TOWER_FRONT + 3, -3);
        hall.plot.spot("tour_hall", Kind.TOUR, TOWER_FRONT + 6, 0);
        town.walk("door_" + number, "tour_hall");
        town.walk("hall", "tour_hall", "repair_clock");
    }

    private void house() {
        this.plot.fill(-DEPTH, 0, -HALF, DEPTH, 0, HALF, "polished_andesite");
        this.plot.fill(-DEPTH + 1, 0, -HALF + 1, DEPTH - 1, 0, HALF - 1, PLANKS);
        ring(1, 1, "stone_bricks");
        ring(2, EAVES, WALL);
        for (int z = -HALF; z <= HALF; z += 3) {
            for (int x : new int[] {-DEPTH, DEPTH}) this.plot.fill(x, 1, z, x, EAVES, z, BEAMS + "[axis=y]");
        }
        this.plot.fill(-DEPTH + 1, BEAM, -HALF + 1, DEPTH - 1, BEAM, HALF - 1, PLANKS);
        for (int x : new int[] {-DEPTH, DEPTH}) this.plot.fill(x, BEAM, -HALF, x, BEAM, HALF, BEAMS + "[axis=z]");
        for (int z : new int[] {-HALF, HALF}) this.plot.fill(-DEPTH, BEAM, z, DEPTH, BEAM, z, BEAMS + "[axis=x]");
        for (int floor : new int[] {2, BEAM + 2}) windows(floor);
    }

    private void ring(int from, int to, String block) {
        for (int x : new int[] {-DEPTH, DEPTH}) this.plot.fill(x, from, -HALF, x, to, HALF, block);
        for (int z : new int[] {-HALF, HALF}) this.plot.fill(-DEPTH, from, z, DEPTH, to, z, block);
    }

    private void windows(int y) {
        for (int z = -HALF + 1; z < HALF; z++) {
            if (z % 3 == 0) continue;
            for (int x : new int[] {-DEPTH, DEPTH}) this.plot.fill(x, y, z, x, y + 1, z, "yellow_stained_glass_pane");
        }
        for (int z : new int[] {-HALF, HALF}) {
            this.plot.fill(-2, y, z, -1, y + 1, z, "yellow_stained_glass_pane");
            this.plot.fill(1, y, z, 2, y + 1, z, "yellow_stained_glass_pane");
        }
    }

    /** Its ridge runs along the front. */
    private void roof() {
        for (int x = -DEPTH - 1; x <= DEPTH + 1; x++) {
            int y = EAVES + DEPTH + 1 - Math.abs(x);
            for (int z : new int[] {-HALF, HALF}) {
                for (int gable = EAVES + 1; gable < y; gable++) this.plot.set(x, gable, z, WALL);
            }
            String tile = x == 0 ? ROOF + "_slab[type=bottom]" : STAIRS.formatted(ROOF, x > 0 ? "west" : "east");
            this.plot.fill(x, y, -HALF - 1, x, y, HALF + 1, tile);
        }
    }

    private void tower() {
        for (int x = TOWER_BACK; x <= TOWER_FRONT; x++) {
            for (int z = -TOWER_HALF; z <= TOWER_HALF; z++) {
                boolean isSide = x == TOWER_BACK || x == TOWER_FRONT || Math.abs(z) == TOWER_HALF;
                boolean isCorner = (x == TOWER_BACK || x == TOWER_FRONT) && Math.abs(z) == TOWER_HALF;
                this.plot.set(x, 0, z, "polished_andesite");
                String wall = isCorner ? BEAMS + "[axis=y]" : isSide ? WALL : "air";
                this.plot.fill(x, 1, z, x, TOWER_TOP, z, wall);
            }
        }
        // The way through it into the house
        this.plot.fill(TOWER_BACK, 1, -1, TOWER_BACK + 1, 3, 1, "air");
        this.plot.door(TOWER_FRONT, "dark_oak");
        this.plot.fill(TOWER_FRONT, 3, -1, TOWER_FRONT, 3, 1, BEAMS + "[axis=z]");
        this.plot.fill(TOWER_FRONT + 1, 4, -1, TOWER_FRONT + 1, 4, 1, "waxed_cut_copper_slab[type=top]");
        this.plot.set(TOWER_FRONT + 2, 4, 0, "waxed_cut_copper_slab[type=top]");
        for (int z : new int[] {-1, 1}) this.plot.set(TOWER_FRONT, 6, z, "yellow_stained_glass_pane");
        this.plot.fill(TOWER_FRONT, 9, 0, TOWER_FRONT, 11, 0, "yellow_stained_glass_pane");
        this.plot.set(TOWER_BACK + 2, 4, 0, "sea_lantern");
        this.plot.fill(TOWER_BACK + 1, CLOCK - 3, -1, TOWER_FRONT - 1, CLOCK - 3, 1, "sea_lantern");
    }

    /** A face to the front and one to each side. */
    private void clock() {
        int middle = TOWER_BACK + 2;
        for (int across = -1; across <= 1; across++) {
            for (int up = -1; up <= 1; up++) {
                String face = across == 0 && up == 0 ? "gold_block" : "smooth_quartz";
                this.plot.set(TOWER_FRONT, CLOCK + up, across, face);
                this.plot.set(middle + across, CLOCK + up, -TOWER_HALF, face);
                this.plot.set(middle + across, CLOCK + up, TOWER_HALF, face);
            }
        }
        // The hands: ten to two
        String hand = "polished_blackstone_button[face=wall,facing=%s,powered=false]";
        for (int[] at : new int[][] {{0, 0}, {-1, 1}, {1, 1}}) {
            this.plot.set(TOWER_FRONT + 1, CLOCK + at[1], at[0], hand.formatted("east"));
            this.plot.set(middle + at[0], CLOCK + at[1], -TOWER_HALF - 1, hand.formatted("north"));
            this.plot.set(middle + at[0], CLOCK + at[1], TOWER_HALF + 1, hand.formatted("south"));
        }
    }

    private void spire() {
        int middle = TOWER_BACK + 2;
        for (int ring = TOWER_HALF + 1; ring >= 1; ring--) {
            int y = TOWER_TOP + TOWER_HALF + 2 - ring;
            for (int side = -ring; side <= ring; side++) {
                this.plot.set(middle + side, y, -ring, STAIRS.formatted(ROOF, "south"));
                this.plot.set(middle + side, y, ring, STAIRS.formatted(ROOF, "north"));
            }
            for (int side = -ring + 1; side < ring; side++) {
                this.plot.set(middle - ring, y, side, STAIRS.formatted(ROOF, "east"));
                this.plot.set(middle + ring, y, side, STAIRS.formatted(ROOF, "west"));
            }
        }
        int top = TOWER_TOP + TOWER_HALF + 2;
        this.plot.fill(middle, top - 1, 0, middle, top + 1, 0, "waxed_oxidized_copper");
        this.plot.set(middle, top + 2, 0, "gold_block");
        this.plot.set(middle, top + 3, 0, "lightning_rod[facing=up]");
    }

    private void inside() {
        this.plot.fill(-DEPTH + 1, 1, -3, -DEPTH + 1, 1, 3, "red_carpet");
        this.plot.fill(-2, 1, -4, -2, 1, -2, "dark_oak_slab[type=top]");
        this.plot.set(-2, 2, -3, "potted_dandelion");
        this.plot.fill(-DEPTH + 1, 1, 6, -DEPTH + 1, 3, 8, "bookshelf");
        this.plot.set(DEPTH - 1, 1, 8, "lectern[facing=west]");
        for (int z : new int[] {-6, 0, 6}) {
            this.plot.set(0, BEAM - 1, z, "lantern[hanging=true]");
            this.plot.set(0, BEAM + 1, z, "lantern[hanging=false]");
        }
    }
}
