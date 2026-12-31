package de.datenente.cyberente.space.town.build;

import java.util.List;
import java.util.Map;
import org.bukkit.block.BlockFace;

/** What makes the town look lived in: the newspaper, the stage, benches and washing. */
final class TownLife {

    /** On the square of the town hall; the newspaper gets its news through a pipe in the roof. */
    static final int KIOSK_X = -8;

    static final int KIOSK_Z = -19;

    /** The first block above its roof. */
    static final int KIOSK_ROOF = 6;

    private static final int STAGE_X = 17;
    private static final int STAGE_Z = 11;
    private static final double STAGE = 2.4;
    private static final int STAGE_ROOF = 6;

    private static final String SEAT = "spruce_stairs[facing=west,half=bottom,shape=straight]";
    private static final String ARM = "spruce_trapdoor[facing=%s,half=bottom,open=true,powered=false]";

    /** On a washing line, one after the other; an empty one is a gap. */
    private static final String[] WASHING = {"white", "light_blue", "", "red", "white", "yellow", ""};

    private final TownDraft town;

    private TownLife(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        TownLife life = new TownLife(town);
        life.kiosk();
        life.stage();
        life.benches();
        life.washing();
    }

    // region Newspaper
    private void kiosk() {
        Plot plot = new Plot(this.town, KIOSK_X, KIOSK_Z, BlockFace.SOUTH);
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-1, 1}) plot.fill(x, 1, z, x, 3, z, "stripped_dark_oak_log[axis=y]");
        }
        plot.fill(-1, 1, 0, -1, 3, 0, "bookshelf");
        for (int z : new int[] {-1, 1}) {
            plot.add(0, 1, z, "green_terracotta");
            plot.add(0, 2, z, "bookshelf");
            plot.add(0, 3, z, "green_terracotta");
        }
        plot.add(1, 1, 0, "green_terracotta");
        plot.add(1, 2, 0, "white_carpet");
        plot.add(1, 3, 0, "green_terracotta");
        // Fresh from the press
        plot.add(2, 1, -1, "smooth_quartz_slab[type=bottom]");
        plot.add(2, 1, 1, "smooth_quartz_slab[type=bottom]");
        plot.add(0, 3, 0, "lantern[hanging=true]");
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean isEdge = Math.abs(x) == 2 || Math.abs(z) == 2;
                plot.add(x, 4, z, isEdge ? "dark_prismarine_slab[type=bottom]" : "dark_prismarine");
            }
        }
        plot.add(0, 5, 0, "waxed_copper_block");
        plot.sign(2, 3, 0, "birch", BlockFace.EAST, "town.build.sign-newspaper");
        quill().draw(plot, 1, 5);
    }

    /** A huge quill in an inkpot, on the roof. */
    private static Picture quill() {
        return new Picture(
                List.of(
                        "....WW.",
                        "...WWWW",
                        "...WWSW",
                        "..WWSWW",
                        "..WSWW.",
                        "..WSW..",
                        "...S...",
                        "..ISI..",
                        "..III.."),
                Map.of('W', "white_wool", 'S', "light_gray_wool", 'I', "blue_concrete"));
    }
    // endregion

    /** Round and open to all sides, for the brass band. */
    private void stage() {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double distance = Math.hypot(dx, dz);
                int x = STAGE_X + dx;
                int z = STAGE_Z + dz;
                if (distance <= STAGE) this.town.add(x, 1, z, "spruce_planks");
                boolean isPost = Math.abs(dx * dz) == 2;
                if (isPost) this.town.fill(x, 2, z, x, STAGE_ROOF - 1, z, "birch_fence");
                if (distance > 3.3) continue;
                int height = distance > STAGE ? 0 : distance > 1.5 ? 1 : 2;
                String color = Math.floorMod(dx, 2) == 0 ? "light_blue_wool" : "white_wool";
                this.town.add(x, STAGE_ROOF + height, z, color);
            }
        }
        this.town.keepView(STAGE_X, STAGE_Z);
        this.town.add(STAGE_X, STAGE_ROOF + 3, STAGE_Z, "gold_block");
        this.town.add(STAGE_X, STAGE_ROOF + 1, STAGE_Z, "lantern[hanging=true]");
        this.town.add(STAGE_X, 2, STAGE_Z + 1, "note_block");
        this.town.add(STAGE_X + 1, 2, STAGE_Z, "note_block");
        this.town.add(STAGE_X - 1, 2, STAGE_Z, "jukebox");
        this.town.add(STAGE_X, 1, STAGE_Z - 3, "spruce_stairs[facing=south,half=bottom,shape=straight]");
        this.town.sign(STAGE_X + 1, 1, STAGE_Z - 3, "birch", BlockFace.NORTH, "town.build.sign-stage");
    }

    private void benches() {
        // Around the pond
        bench(-6, 13, BlockFace.NORTH);
        bench(6, 13, BlockFace.NORTH);
        bench(-6, -13, BlockFace.SOUTH);
        bench(5, -13, BlockFace.SOUTH);
        // At the market and at the harbour
        bench(-23, -5, BlockFace.WEST);
        bench(-23, 3, BlockFace.WEST);
        bench(36, 13, BlockFace.NORTH);
    }

    /** For two, who look out of the front. */
    private void bench(int x, int z, BlockFace look) {
        Plot plot = new Plot(this.town, x, z, look);
        plot.add(0, 1, 0, SEAT);
        plot.add(0, 1, 1, SEAT);
        plot.add(0, 1, -1, ARM.formatted("north"));
        plot.add(0, 1, 2, ARM.formatted("south"));
    }

    // region Washing
    private void washing() {
        // From house to house over the street to the south
        line(-3, 3, 7, 29);
        line(-3, 3, 7, 41);
        // In the garden behind the houses
        int garden = 31;
        for (int x : new int[] {17, 23}) this.town.fill(x, 1, garden, x, 3, garden, "spruce_fence");
        line(18, 22, 3, garden);
        this.town.keepView(20, garden + 2);
        this.town.add(16, 1, garden, "composter[level=0]");
    }

    private void line(int fromX, int toX, int y, int z) {
        for (int x = fromX; x <= toX; x++) {
            this.town.add(x, y, z, "iron_chain[axis=x]");
            String color = WASHING[Math.floorMod(x + z, WASHING.length)];
            if (!color.isEmpty()) this.town.add(x, y, z + 1, color + "_wall_banner[facing=south]");
        }
    }
    // endregion
}
