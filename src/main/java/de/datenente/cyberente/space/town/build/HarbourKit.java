package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import org.bukkit.block.BlockFace;

/** What stands around the basin in the east: the warehouse of the harbour master, a crane, a lighthouse and a boat. */
final class HarbourKit {

    private static final int WAREHOUSE_X = 35;
    private static final int WAREHOUSE_Z = -16;
    private static final int WAREHOUSE_HALF = 5;
    private static final int WAREHOUSE_DEPTH = 3;
    private static final int WAREHOUSE_ROOF = 5;

    private static final int LIGHT_X = 43;
    private static final int LIGHT_Z = 16;
    private static final int LIGHT_HEIGHT = 13;

    private static final int CRANE_X = 45;
    private static final int CRANE_Z = -6;
    private static final int CRANE_HEIGHT = 7;

    private final TownDraft town;

    private HarbourKit(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town, int number) {
        HarbourKit harbour = new HarbourKit(town);
        harbour.warehouse(number);
        harbour.lighthouse();
        harbour.crane();
        harbour.boat();
        harbour.cargo();
        harbour.spots();
    }

    private void warehouse(int number) {
        Plot plot = new Plot(this.town, WAREHOUSE_X, WAREHOUSE_Z, BlockFace.SOUTH);
        int depth = WAREHOUSE_DEPTH;
        int half = WAREHOUSE_HALF;
        plot.fill(-depth, 0, -half, depth, 0, half, "stone_bricks");
        for (int x = -depth; x <= depth; x++) {
            for (int z = -half; z <= half; z++) {
                boolean isEnd = Math.abs(z) == half;
                if (Math.abs(x) != depth && !isEnd) continue;
                boolean isPost = Math.abs(x) == depth && (isEnd || Math.abs(z) == 2);
                plot.fill(x, 1, z, x, WAREHOUSE_ROOF - 1, z, isPost ? "stripped_oak_log[axis=y]" : "red_terracotta");
                if (isEnd) plot.fill(x, WAREHOUSE_ROOF, z, x, WAREHOUSE_ROOF + depth - Math.abs(x), z, "red_terracotta");
            }
        }
        for (int x = -depth - 1; x <= depth + 1; x++) {
            int y = WAREHOUSE_ROOF + depth + 1 - Math.abs(x);
            String tile = x == 0
                    ? "deepslate_tile_slab[type=bottom]"
                    : "deepslate_tile_stairs[facing=" + (x > 0 ? "west" : "east") + ",half=bottom,shape=straight]";
            plot.fill(x, y, -half - 1, x, y, half + 1, tile);
        }
        for (int z : new int[] {-4, -3, 3, 4}) plot.set(depth, 2, z, "white_stained_glass_pane");
        plot.door(depth, "oak");
        plot.set(depth, 3, 0, "stripped_oak_log[axis=z]");
        plot.fill(-2, 1, -4, -1, 1, -3, "hay_block[axis=y]");
        plot.set(-2, 2, -4, "hay_block[axis=y]");
        plot.fill(-2, 1, 3, -2, 2, 4, "spruce_planks");
        plot.fill(0, WAREHOUSE_ROOF, -half + 1, 0, WAREHOUSE_ROOF, half - 1, "stripped_oak_log[axis=z]");
        plot.set(0, WAREHOUSE_ROOF - 1, 0, "lantern[hanging=true]");
        plot.set(0, WAREHOUSE_ROOF + 1, 0, "lantern[hanging=false]");
        plot.home(number, 0, depth + 2);
    }

    /** With red and white stripes. */
    private void lighthouse() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                double distance = Math.hypot(x, z);
                if (distance > 2.3) continue;
                int atX = LIGHT_X + x;
                int atZ = LIGHT_Z + z;
                this.town.fill(atX, 0, atZ, atX, 1, atZ, "stone_bricks");
                if (distance <= 1.5) {
                    for (int y = 2; y < LIGHT_HEIGHT; y++) {
                        this.town.set(atX, y, atZ, y / 3 % 2 == 0 ? "red_concrete" : "white_concrete");
                    }
                    this.town.fill(atX, LIGHT_HEIGHT + 1, atZ, atX, LIGHT_HEIGHT + 2, atZ, "yellow_stained_glass");
                    this.town.set(atX, LIGHT_HEIGHT + 3, atZ, "red_concrete");
                } else {
                    this.town.set(atX, LIGHT_HEIGHT + 1, atZ, "dark_oak_fence");
                }
                this.town.set(atX, LIGHT_HEIGHT, atZ, "stone_bricks");
            }
        }
        this.town.fill(LIGHT_X, LIGHT_HEIGHT + 1, LIGHT_Z, LIGHT_X, LIGHT_HEIGHT + 2, LIGHT_Z, "sea_lantern");
        this.town.set(LIGHT_X, LIGHT_HEIGHT + 4, LIGHT_Z, "red_concrete");
        this.town.set(LIGHT_X, LIGHT_HEIGHT + 5, LIGHT_Z, "lightning_rod[facing=up]");
    }

    /** Its arm reaches over the water. */
    private void crane() {
        this.town.fill(CRANE_X, 1, CRANE_Z, CRANE_X, CRANE_HEIGHT, CRANE_Z, "stripped_spruce_log[axis=y]");
        this.town.fill(CRANE_X, 1, CRANE_Z - 1, CRANE_X, 1, CRANE_Z - 1, "waxed_cut_copper");
        this.town.set(CRANE_X, 1, CRANE_Z + 1, "waxed_cut_copper");
        this.town.set(CRANE_X, 2, CRANE_Z + 1, "waxed_chiseled_copper");
        this.town.fill(CRANE_X - 6, CRANE_HEIGHT, CRANE_Z, CRANE_X - 1, CRANE_HEIGHT, CRANE_Z, "stripped_spruce_log[axis=x]");
        this.town.set(CRANE_X + 1, CRANE_HEIGHT, CRANE_Z, "stone_bricks");
        this.town.set(CRANE_X - 1, CRANE_HEIGHT - 1, CRANE_Z, "spruce_stairs[facing=east,half=top,shape=straight]");
        this.town.fill(CRANE_X - 5, CRANE_HEIGHT - 2, CRANE_Z, CRANE_X - 5, CRANE_HEIGHT - 1, CRANE_Z, "iron_chain[axis=y]");
        this.town.set(CRANE_X - 5, CRANE_HEIGHT - 3, CRANE_Z, "hay_block[axis=y]");
        this.town.spot("repair_crane", Kind.REPAIR, CRANE_X, 1, CRANE_Z + 3, BlockFace.NORTH);
    }

    /** A small sailing boat, moored in the south-east of the basin. */
    private void boat() {
        int z = 5;
        for (int x = 37; x <= 42; x++) {
            boolean isEnd = x == 37 || x == 42;
            for (int side = isEnd ? 0 : -1; side <= (isEnd ? 0 : 1); side++) {
                this.town.set(x, 0, z + side, "spruce_planks");
                if (side != 0) this.town.set(x, 1, z + side, "spruce_slab[type=bottom]");
            }
        }
        this.town.set(37, 1, z, "spruce_stairs[facing=west,half=bottom,shape=straight]");
        this.town.fill(40, 1, z, 40, 7, z, "spruce_fence");
        for (int y = 3; y <= 6; y++) {
            for (int x = 40 - (7 - y); x < 40; x++) this.town.set(x, y, z, y % 2 == 0 ? "yellow_wool" : "white_wool");
        }
    }

    private void cargo() {
        this.town.fill(27, 1, -11, 28, 1, -11, "spruce_planks");
        this.town.set(27, 2, -11, "hay_block[axis=y]");
        this.town.fill(42, 1, -11, 43, 1, -11, "hay_block[axis=y]");
        this.town.set(29, 1, 11, "spruce_planks");
        this.town.set(30, 1, 11, "melon");
    }

    private void spots() {
        this.town.spot("harbour_1", Kind.HARBOUR, 31, 1, -10, BlockFace.SOUTH);
        this.town.spot("harbour_2", Kind.HARBOUR, 45, 1, 3, BlockFace.WEST);
        this.town.spot("harbour_3", Kind.HARBOUR, 38, 1, 10, BlockFace.NORTH);
        this.town.spot("tour_harbour", Kind.TOUR, 34, 1, 10, BlockFace.NORTH);
    }
}
