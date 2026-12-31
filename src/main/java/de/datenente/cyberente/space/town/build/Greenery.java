package de.datenente.cyberente.space.town.build;

import java.util.ArrayList;
import java.util.List;

/** Trees, lamps and flowers wherever there is grass left. Last of all, so it knows what is free. */
final class Greenery {

    private static final int LAMP_SPACING = 8;
    private static final int TREE_SPACING = 6;
    private static final int CROWN = 2;

    /** Trees keep this distance from the ways. */
    private static final double WAY = 1.6;

    /** And from what is worth looking at. */
    private static final double VIEW = 5.5;

    private static final String[] WOODS = {"oak", "cherry", "birch", "oak", "cherry"};
    private static final String[] PLANTS = {
        "short_grass", "short_grass", "poppy", "dandelion", "oxeye_daisy", "short_grass", "pink_tulip", "azure_bluet",
        "cornflower", "short_grass", "orange_tulip", "fern"
    };

    private final TownDraft town;

    private Greenery(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        Greenery greenery = new Greenery(town);
        greenery.lamps();
        greenery.trees();
        greenery.flowers();
    }

    private boolean isLawn(int x, int z) {
        return this.town.at(x, 0, z).startsWith("grass_block") && this.town.isEmpty(x, z);
    }

    private boolean isPaved(int x, int z) {
        String ground = this.town.at(x, 0, z);
        return !ground.startsWith("grass_block") && !ground.equals("air") && !ground.equals(PondKit.WATER);
    }

    @FunctionalInterface
    private interface Column {
        boolean test(int x, int z);
    }

    /** Each column that fits and is far enough from those before. */
    private List<int[]> scatter(int spacing, Column fits) {
        List<int[]> found = new ArrayList<>();
        int radius = this.town.radius() - CROWN - 1;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int toX = x;
                int toZ = z;
                if (Math.hypot(x, z) > radius || !fits.test(x, z)) continue;
                if (found.stream().allMatch(other -> Math.hypot(other[0] - toX, other[1] - toZ) >= spacing)) {
                    found.add(new int[] {x, z});
                }
            }
        }
        return found;
    }

    private void lamps() {
        List<int[]> places = scatter(LAMP_SPACING, (x, z) -> {
            boolean isBeside = isPaved(x - 1, z) || isPaved(x + 1, z) || isPaved(x, z - 1) || isPaved(x, z + 1);
            return isBeside && isLawn(x, z) && !this.town.isNearWay(x, z, 1);
        });
        for (int[] place : places) {
            this.town.set(place[0], 1, place[1], "stone_bricks");
            this.town.fill(place[0], 2, place[1], place[0], 3, place[1], "dark_oak_fence");
            this.town.set(place[0], 4, place[1], "lantern[hanging=false]");
        }
    }

    private void trees() {
        List<int[]> places = scatter(
                TREE_SPACING,
                (x, z) -> hasRoom(x, z) && !this.town.isNearWay(x, z, WAY) && !this.town.isInView(x, z, VIEW));
        for (int[] place : places) tree(place[0], place[1], Streets.pick(WOODS, place[0], place[1]));
    }

    private boolean hasRoom(int x, int z) {
        for (int dx = -CROWN; dx <= CROWN; dx++) {
            for (int dz = -CROWN; dz <= CROWN; dz++) {
                for (int y = 1; y <= 12; y++) {
                    if (!this.town.at(x + dx, y, z + dz).equals("air")) return false;
                }
            }
        }
        return isLawn(x, z);
    }

    /** Round like in a picture book. */
    private void tree(int x, int z, String wood) {
        int trunk = 4 + Math.floorMod(x + z, 2);
        for (int dx = -CROWN; dx <= CROWN; dx++) {
            for (int dz = -CROWN; dz <= CROWN; dz++) {
                for (int dy = -1; dy <= CROWN; dy++) {
                    if (Math.sqrt(dx * dx + dz * dz + dy * dy) > CROWN + 0.3) continue;
                    this.town.set(x + dx, trunk + dy, z + dz, wood + "_leaves[distance=1,persistent=true]");
                }
            }
        }
        this.town.fill(x, 1, z, x, trunk, z, wood + "_log[axis=y]");
    }

    private void flowers() {
        int radius = this.town.radius();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                boolean isChosen = Math.floorMod(x * 31 + z * 17 + x * z, 7) == 0;
                if (!isChosen || !isLawn(x, z)) continue;
                this.town.set(x, 1, z, Streets.pick(PLANTS, x, z));
            }
        }
    }
}
