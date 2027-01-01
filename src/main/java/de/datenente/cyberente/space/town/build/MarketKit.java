package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.town.TownLayout.Kind;
import org.bukkit.block.BlockFace;

/** The market square: six stalls with striped awnings and a pump in the middle. */
final class MarketKit {

    private static final int[] STALLS = {-38, -32, -26};
    private static final int NORTH = -10;
    private static final int SOUTH = 7;
    private static final int PUMP_X = -31;
    private static final int PUMP_Z = -4;
    private static final int ROOF = 4;

    /** Of the awning, and what lies beside the counter. */
    private enum Stall {
        BREAD("red", "hay_block[axis=y]", "brown_mushroom_block"),
        FRUIT("green", "melon", "pumpkin"),
        FLOWERS("pink", "potted_red_tulip", "potted_oxeye_daisy"),
        HONEY("yellow", "honeycomb_block", "beehive[facing=east,honey_level=0]"),
        REEDS("cyan", "potted_bamboo", "dried_kelp_block"),
        PILLOWS("purple", "white_wool", "light_blue_wool");

        private final String color;
        private final String left;
        private final String right;

        Stall(String color, String left, String right) {
            this.color = color;
            this.left = left;
            this.right = right;
        }
    }

    private MarketKit() {}

    static void addTo(TownDraft town) {
        Stall[] stalls = Stall.values();
        for (int i = 0; i < STALLS.length; i++) {
            stall(new Plot(town, STALLS[i], NORTH, BlockFace.SOUTH), stalls[i], i + 1);
            stall(new Plot(town, STALLS[i], SOUTH, BlockFace.NORTH), stalls[i + STALLS.length], i + 1 + STALLS.length);
        }
        pump(town);
        ways(town);
    }

    /** Whoever sells stands in the middle, the counter is towards the front: low, a duck has to look over it. */
    private static void stall(Plot plot, Stall stall, int number) {
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-2, 2}) plot.fill(x, 1, z, x, ROOF - 1, z, "spruce_fence");
        }
        plot.set(1, 1, 0, "spruce_slab[type=bottom]");
        plot.set(1, 1, -1, stall.left);
        plot.set(1, 1, 1, stall.right);
        for (int z = -2; z <= 2; z++) {
            String wool = (z % 2 == 0 ? stall.color : "white") + "_wool";
            plot.fill(-1, ROOF, z, 1, ROOF, z, wool);
            plot.set(2, ROOF - 1, z, wool);
        }
        plot.set(0, ROOF - 1, 0, "lantern[hanging=true]");
        plot.set(-1, 1, 0, "hay_block[axis=y]");
        plot.spot("stall_" + number, Kind.STALL, 0, 0);
    }

    private static void pump(TownDraft town) {
        town.fill(PUMP_X - 1, 0, PUMP_Z - 1, PUMP_X + 1, 0, PUMP_Z + 1, "polished_andesite");
        Plot plot = new Plot(town, PUMP_X, PUMP_Z, BlockFace.SOUTH);
        plot.fill(0, 1, 0, 0, 2, 0, "waxed_cut_copper");
        plot.set(0, 3, 0, "waxed_chiseled_copper");
        plot.set(0, 4, 0, "lightning_rod[facing=up]");
        plot.set(1, 1, 0, "water_cauldron[level=3]");
        plot.set(1, 3, 0, "lever[face=wall,facing=east,powered=false]");
        town.spot("repair_pump", Kind.REPAIR, PUMP_X, 1, PUMP_Z + 3, BlockFace.NORTH);
    }

    private static void ways(TownDraft town) {
        // Beside the counters, from there behind them
        town.crossing("way_market_n1", -35, NORTH);
        town.crossing("way_market_n2", -29, NORTH);
        town.crossing("way_market_s1", -35, SOUTH);
        town.crossing("way_market_s2", -29, SOUTH);
        town.crossing("way_market_w", -35, 0);
        town.crossing("way_market_m", -29, 0);
        town.spot("tour_market", Kind.TOUR, -24, 1, 0, BlockFace.WEST);
        town.walk("stall_1", "way_market_n1", "stall_2", "way_market_n2", "stall_3");
        town.walk("stall_4", "way_market_s1", "stall_5", "way_market_s2", "stall_6");
        town.walk("way_market_n1", "way_market_w", "way_market_s1");
        town.walk("way_market_n2", "way_market_m", "way_market_s2");
        town.walk("way_market_w", "repair_pump", "way_market_m", "tour_market");
        town.walk("way_market_w", "way_market_m");
    }
}
