package de.datenente.cyberente.space.town.build;

/** The ground: grass, the streets and squares, and the bridges over the canal. */
final class Streets {

    private static final double PROMENADE_X = 17.5;
    private static final double PROMENADE_Z = 13.5;

    /** Two opposite corners each, x and z. The first ones are streets, see {@link #SQUARES}. */
    private static final int[][] STREETS = {
        {-49, -1, -17, 1},
        {-1, 13, 1, 49},
        {46, -1, 49, 1},
        {11, -48, 13, -14},
        {-39, -16, -12, -14},
        {-13, -28, -11, -14},
        {-32, -28, -11, -26},
        {13, -21, 27, -19},
        {24, -21, 26, -12},
        {-34, 14, -1, 16},
        {1, 14, 40, 16},
        {-30, 9, -28, 14},
        {-30, -14, -28, -12},
        {13, -8, 17, -6},
        {13, 6, 17, 8},
        {17, -8, 22, -6},
        {17, 6, 22, 8}
    };

    private static final int[][] SQUARES = {{-41, -12, -22, 9}, {-12, -21, 12, -13}, {22, -11, 46, 11}, {24, 12, 40, 13}};

    private static final String[] STREET = {
        "mud_bricks", "mud_bricks", "packed_mud", "mud_bricks", "granite", "polished_granite", "mud_bricks"
    };
    private static final String[] SQUARE = {"smooth_sandstone", "cut_sandstone", "smooth_sandstone", "sandstone"};
    private static final String[] PROMENADE = {"bricks", "bricks", "polished_granite"};

    /** In the middle between the two piers of a bridge. */
    static final int[] BRIDGES = {16, 23};

    private static final int DECK = 3;
    private static final int RAMP_END = DECK + 3;

    private final TownDraft town;

    private Streets(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        Streets streets = new Streets(town);
        streets.ground();
        for (int bridge : BRIDGES) streets.bridge(bridge);
    }

    private void ground() {
        int radius = this.town.radius();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (Math.hypot(x, z) > radius || PondKit.isWater(x, z)) continue;
                this.town.set(x, 0, z, floor(x, z));
                if (this.town.at(x, -1, z).equals("air")) this.town.set(x, -1, z, "dirt");
            }
        }
    }

    private static String floor(int x, int z) {
        if (isIn(SQUARES, x, z)) return pick(SQUARE, x, z);
        if (Math.hypot(x / PROMENADE_X, z / PROMENADE_Z) <= 1) return pick(PROMENADE, x, z);
        return isIn(STREETS, x, z) ? pick(STREET, x, z) : "grass_block[snowy=false]";
    }

    private static boolean isIn(int[][] areas, int x, int z) {
        for (int[] area : areas) {
            if (x >= area[0] && x <= area[2] && z >= area[1] && z <= area[3]) return true;
        }
        return false;
    }

    /** Always the same one at the same place: a build that goes on after a restart must fit. */
    static <T> T pick(T[] choices, int x, int z) {
        int mixed = (x * 734_287 + z * 912_931) ^ (x * z * 31);
        return choices[Math.floorMod(mixed ^ mixed >>> 7, choices.length)];
    }

    /** From north to south, high enough for a boat with a passenger. */
    private void bridge(int middle) {
        for (int x = middle - 2; x <= middle + 2; x++) {
            boolean isEdge = Math.abs(x - middle) == 2;
            for (int z = -RAMP_END; z <= RAMP_END; z++) {
                int height = Math.min(DECK, RAMP_END + 1 - Math.abs(z));
                boolean isRamp = Math.abs(z) > DECK;
                if (Math.abs(z) >= DECK) this.town.fill(x, 1, z, x, height, z, "stone_bricks");
                String stairs = "stone_brick_stairs[facing=" + (z < 0 ? "south" : "north") + ",half=%s,shape=straight]";
                if (isRamp && !isEdge) this.town.set(x, height, z, stairs.formatted("bottom"));
                if (!isRamp) this.town.set(x, DECK, z, isEdge ? "stone_bricks" : "polished_granite");
                if (Math.abs(z) == DECK - 1) {
                    String arch = "stone_brick_stairs[facing=" + (z < 0 ? "north" : "south") + ",half=top,shape=straight]";
                    this.town.set(x, DECK - 1, z, arch);
                }
                if (isEdge) this.town.set(x, height + 1, z, "dark_oak_fence");
            }
            if (isEdge) {
                this.town.set(x, DECK + 2, -DECK, "lantern[hanging=false]");
                this.town.set(x, DECK + 2, DECK, "lantern[hanging=false]");
            }
        }
    }
}
