package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import org.bukkit.block.BlockFace;

/**
 * All water of the town: the pond in the middle with its jetties, reeds and a statue, the canal to the harbour and its basin.
 * The water is as high as the ground, so ducks walk in and out.
 */
final class PondKit {

    static final String WATER = "water";

    private static final double POND_X = 14.5;
    private static final double POND_Z = 10.5;
    private static final int CANAL = 2;

    /** The basin of the harbour. */
    static final int BASIN_WEST = 26;

    static final int BASIN_EAST = 43;
    static final int BASIN_Z = 8;

    private static final int DEPTH = 4;
    private static final String BOTTOM = "clay";
    private static final int ISLAND_X = -6;
    private static final int ISLAND_Z = -3;
    private static final double ISLAND = 2.4;

    private static final int[][] REEDS = {{-12, -5}, {-11, -6}, {-12, 5}, {-10, 7}, {7, -9}, {8, -8}, {9, 7}, {-3, -10}};
    private static final int[][] LILIES = {{-13, -2}, {-12, -3}, {-9, -7}, {-7, -8}, {-13, 3}, {5, 8}, {6, 7}, {4, -8}};
    private static final int[][] BUOYS = {{8, -4}, {8, 4}, {28, -4}, {28, 4}, {39, -6}, {39, -1}, {-8, 2}, {-8, 7}};

    private final TownDraft town;

    private PondKit(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        PondKit pond = new PondKit(town);
        pond.water();
        pond.island();
        pond.plants();
        pond.jetties();
        pond.buoys();
        pond.ways();
    }

    /** 0 in the middle of the pond, 1 at its edge. */
    private static double pond(int x, int z) {
        return Math.hypot(x / POND_X, z / POND_Z);
    }

    static boolean isWater(int x, int z) {
        boolean isCanal = Math.abs(z) <= CANAL && x > 0 && x < BASIN_WEST;
        boolean isBasin = Math.abs(z) <= BASIN_Z && x >= BASIN_WEST && x <= BASIN_EAST;
        return pond(x, z) <= 1 || isCanal || isBasin;
    }

    private static int depth(int x, int z) {
        return pond(x, z) > 1 ? DEPTH - 1 : 1 + (int) Math.min(DEPTH - 1, (1 - pond(x, z)) * 2 * DEPTH);
    }

    private void water() {
        int radius = this.town.radius();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (isWater(x, z)) column(x, z);
            }
        }
    }

    /** Closed below and to the sides, also where there is a cave. */
    private void column(int x, int z) {
        int depth = depth(x, z);
        for (int y = 0; y > -depth; y--) this.town.set(x, y, z, WATER);
        this.town.set(x, -depth, z, BOTTOM);
        for (BlockFace side : new BlockFace[] {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
            int nextX = x + side.getModX();
            int nextZ = z + side.getModZ();
            int nextDepth = isWater(nextX, nextZ) ? depth(nextX, nextZ) : 1;
            for (int y = -nextDepth; y >= -depth; y--) this.town.set(nextX, y, nextZ, BOTTOM);
        }
        if ((x * 7 + z * 13) % 11 == 0 && depth > 2) this.town.set(x, 1 - depth, z, "seagrass");
    }

    /** A huge duck of brass and copper: the landmark in the pond. */
    private void island() {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.hypot(x, z) > ISLAND) continue;
                for (int y = -DEPTH; y < 0; y++) this.town.set(ISLAND_X + x, y, ISLAND_Z + z, "stone_bricks");
                this.town.set(ISLAND_X + x, 0, ISLAND_Z + z, "mossy_stone_bricks");
            }
        }
        Plot duck = new Plot(this.town, ISLAND_X, ISLAND_Z, BlockFace.SOUTH);
        String feathers = "waxed_exposed_copper";
        duck.fill(-1, 1, -1, 1, 1, 1, "waxed_cut_copper");
        duck.fill(-2, 2, -1, 1, 3, 1, feathers);
        duck.fill(-1, 2, -2, 0, 3, -2, "waxed_weathered_copper");
        duck.fill(-1, 2, 2, 0, 3, 2, "waxed_weathered_copper");
        duck.set(-3, 3, 0, feathers);
        duck.set(-3, 4, 0, "waxed_exposed_cut_copper_slab[type=bottom]");
        duck.fill(0, 4, -1, 2, 6, 1, feathers);
        duck.set(0, 4, -1, "waxed_exposed_cut_copper_stairs[facing=south,half=bottom,shape=straight]");
        duck.set(0, 4, 1, "waxed_exposed_cut_copper_stairs[facing=north,half=bottom,shape=straight]");
        duck.fill(3, 5, -1, 3, 5, 1, "orange_concrete");
        duck.set(4, 5, 0, "waxed_cut_copper_slab[type=bottom]");
        duck.set(2, 6, -1, "black_concrete");
        duck.set(2, 6, 1, "black_concrete");
        duck.set(1, 7, 0, "waxed_exposed_cut_copper_slab[type=bottom]");
    }

    private void plants() {
        for (int[] reed : REEDS) {
            this.town.set(reed[0], 0, reed[1], "sand");
            this.town.set(reed[0], -1, reed[1], "sand");
            int height = 2 + Math.floorMod(reed[0] + reed[1], 2);
            for (int y = 1; y <= height; y++) this.town.set(reed[0], y, reed[1], "sugar_cane");
        }
        for (int[] lily : LILIES) {
            if (this.town.at(lily[0], 0, lily[1]).equals(WATER)) this.town.set(lily[0], 1, lily[1], "lily_pad");
        }
    }

    private void jetties() {
        jetty(-1, 5, 1, 11);
        jetty(-15, -1, -13, 1);
        jetty(34, 3, 35, BASIN_Z);
        this.town.spot("jetty_1", Kind.JETTY, 0, 1, 5, BlockFace.NORTH);
        this.town.spot("jetty_2", Kind.JETTY, -13, 1, 0, BlockFace.EAST);
        this.town.spot("jetty_3", Kind.JETTY, 34, 1, 3, BlockFace.NORTH);
        for (int[] post : new int[][] {{-2, 5}, {2, 5}, {-2, 9}, {2, 9}, {33, 4}, {36, 4}, {33, 7}, {36, 7}}) {
            this.town.fill(post[0], -2, post[1], post[0], 1, post[1], "stripped_spruce_log[axis=y]");
        }
        this.town.set(-2, 2, 5, "lantern[hanging=false]");
        this.town.set(36, 2, 4, "lantern[hanging=false]");
    }

    private void jetty(int fromX, int fromZ, int toX, int toZ) {
        this.town.fill(fromX, 0, fromZ, toX, 0, toZ, "spruce_planks");
    }

    private void buoys() {
        for (int i = 0; i < BUOYS.length; i++) {
            int x = BUOYS[i][0];
            int z = BUOYS[i][1];
            this.town.set(x, 0, z, i % 4 < 2 ? "red_concrete" : "white_concrete");
            this.town.set(x, 1, z, "lantern[hanging=false]");
            this.town.spot("buoy_" + (i + 1), Kind.BUOY, x, 0, z, BlockFace.SOUTH);
        }
    }

    // region Ways
    private void ways() {
        int[][] water = {
            {0, 3}, {-5, 4}, {-9, 4}, {-11, 0}, {-10, -5}, {-4, -7}, {4, -5}, {10, 0}, {19, 0}, {29, 0}, {34, 0}, {38, 1},
            {31, -5}, {31, 5}
        };
        for (int i = 0; i < water.length; i++) {
            this.town.spot("swim_" + (i + 1), Kind.SWIM, water[i][0], 0, water[i][1], BlockFace.SOUTH);
        }
        this.town.swim("swim_1", "swim_2", "swim_3", "swim_4", "swim_5", "swim_6", "swim_7", "swim_8", "swim_1");
        this.town.swim("swim_8", "swim_9", "swim_10", "swim_11", "swim_12");
        this.town.swim("swim_13", "swim_10", "swim_14");
        this.town.way(Movement.SWIM, "jetty_1", "swim_1");
        this.town.way(Movement.SWIM, "jetty_2", "swim_4");
        this.town.way(Movement.SWIM, "jetty_3", "swim_11");
    }
    // endregion
}
