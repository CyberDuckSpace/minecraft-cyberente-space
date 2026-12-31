package de.datenente.cyberente.space.town.build;

import org.bukkit.block.BlockFace;

/** The pneumatic tubes of the town: letters fly through glass pipes from house to house, high enough to walk below them. */
final class TubePost {

    private static final String GLASS = "light_blue_stained_glass";
    private static final String RING = "waxed_cut_copper";
    private static final String CORNER = "waxed_copper_block";

    /** So far apart are the rings around a pipe. */
    private static final int SPACING = 5;

    /** Of most pipes, above the heads and below the eaves. */
    private static final int HEIGHT = 6;

    /** Behind the houses in the south. */
    private static final int SOUTH = 26;

    /** Behind these houses the pipe has a branch to the back wall. */
    private static final int[] BRANCHES = {-30, -20, -10, 10, 20, 30};

    private final TownDraft town;

    private TubePost(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        TubePost post = new TubePost(town);
        post.south();
        post.north();
    }

    /** Behind two rows of houses, with an arch over the street between them. */
    private void south() {
        int arch = 5;
        pipe(new int[][] {
            {-30, HEIGHT, SOUTH},
            {-arch, HEIGHT, SOUTH},
            {-arch, HEIGHT + 4, SOUTH},
            {arch, HEIGHT + 4, SOUTH},
            {arch, HEIGHT, SOUTH},
            {30, HEIGHT, SOUTH}
        });
        for (int x : BRANCHES) {
            this.town.set(x, HEIGHT, SOUTH, CORNER);
            this.town.add(x, HEIGHT, SOUTH - 1, GLASS);
        }
        for (int x : new int[] {-arch, arch}) letterBox(x, SOUTH, HEIGHT - 1, BlockFace.SOUTH);
        capsule(-16, HEIGHT, SOUTH, "red_stained_glass");
        capsule(2, HEIGHT + 4, SOUTH, "yellow_stained_glass");
        capsule(24, HEIGHT, SOUTH, "red_stained_glass");
    }

    /** From the workshop through the town hall to the houses and to the newspaper. */
    private void north() {
        int row = TownHallKit.Z;
        pipe(new int[][] {{16, HEIGHT, row}, {15, HEIGHT, row}, {15, 11, row}, {10, 11, row}});
        capsule(13, 11, row, "yellow_stained_glass");
        pipe(new int[][] {{-10, HEIGHT, row}, {-14, HEIGHT, row}});
        int street = -12;
        pipe(new int[][] {
            {street, HEIGHT, row + 1},
            {street, HEIGHT, TownLife.KIOSK_Z},
            {TownLife.KIOSK_X, HEIGHT, TownLife.KIOSK_Z},
            {TownLife.KIOSK_X, TownLife.KIOSK_ROOF, TownLife.KIOSK_Z}
        });
        this.town.set(street, HEIGHT, row, CORNER);
        int branch = -22;
        this.town.set(street, HEIGHT, branch, CORNER);
        pipe(new int[][] {{street - 1, HEIGHT, branch}, {street - 2, HEIGHT, branch}});
        capsule(street, HEIGHT, -25, "red_stained_glass");
    }

    /** Along straight lines from corner to corner. */
    private void pipe(int[][] corners) {
        int length = 0;
        int[] at = corners[0].clone();
        this.town.add(at[0], at[1], at[2], corners.length > 2 ? CORNER : GLASS);
        for (int i = 1; i < corners.length; i++) {
            int[] to = corners[i];
            while (at[0] != to[0] || at[1] != to[1] || at[2] != to[2]) {
                for (int axis = 0; axis < at.length; axis++) at[axis] += Integer.signum(to[axis] - at[axis]);
                boolean isCorner = at[0] == to[0] && at[1] == to[1] && at[2] == to[2];
                boolean isRing = ++length % SPACING == 0;
                this.town.add(at[0], at[1], at[2], isCorner ? CORNER : isRing ? RING : GLASS);
            }
        }
    }

    /** A letter on its way. */
    private void capsule(int x, int y, int z, String color) {
        this.town.set(x, y, z, color);
    }

    /** Where everybody can post something, below the end of a pipe. */
    private void letterBox(int x, int z, int top, BlockFace front) {
        this.town.add(x, 1, z, RING);
        this.town.add(x, 2, z, "waxed_chiseled_copper");
        for (int y = 3; y <= top; y++) this.town.add(x, y, z, GLASS);
        this.town.sign(x, 2, z + front.getModZ(), "birch", front, "town.build.sign-tubes");
    }
}
