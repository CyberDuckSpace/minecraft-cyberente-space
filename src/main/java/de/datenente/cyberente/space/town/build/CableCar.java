package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.town.cable.CableStation;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.block.BlockFace;

/**
 * Two towers with a cable over the pond, high enough for the statue and boats. The gondola on it is no part of the blocks, see the
 * package {@code cable}.
 */
public final class CableCar {

    /** The west column of the legs of each tower. */
    private static final int WEST = CableStation.WEST.tower();

    private static final int EAST = CableStation.EAST.tower();

    /** Of the two cables, there and back. */
    private static final int[] CABLES = {3, 5};

    private static final int MIDDLE = CableStation.MIDDLE;
    private static final int PLATFORM = CableStation.PLATFORM;
    private static final int CABLE = 13;
    private static final int ROOF = CABLE + 2;

    private static final String GATE = "spruce_fence_gate[facing=north,in_wall=false,open=false,powered=false]";

    private static final String LEG = "stripped_spruce_log[axis=y]";

    /** How to call the gondola. */
    public static final String SIGN_TEXT = "town.build.sign-cable-car-call";

    private final TownDraft town;

    private CableCar(TownDraft town) {
        this.town = town;
    }

    static void addTo(TownDraft town) {
        CableCar car = new CableCar(town);
        for (CableStation station : CableStation.values()) {
            car.tower(station.tower());
            car.access(station);
            car.ledge(station);
        }
        for (int z : CABLES) {
            for (int x = WEST + 3; x < EAST - 1; x++) town.add(x, CABLE, z, "iron_chain[axis=x]");
        }
    }

    // region Towns from before
    /** In Space 2.7.0 two cabins made of blocks hung still on the cable, and nobody could get onto the platforms. */
    public static List<Refit> refits() {
        return List.of(
                refit("the yellow cabin", car -> car.cabin(3, CABLES[1], "yellow"), car -> {}),
                refit("the red cabin", car -> car.cabin(11, CABLES[0], "red"), car -> {}),
                refit("the western station", CableStation.WEST),
                refit("the eastern station", CableStation.EAST));
    }

    /** Until Space 3.1.0 there was only the small platform behind a fence. */
    public static List<Refit> ledges() {
        return List.of(
                ledge("the ledge in the west", CableStation.WEST), ledge("the ledge in the east", CableStation.EAST));
    }

    private static Refit ledge(String name, CableStation station) {
        Consumer<CableCar> before = car -> {
            car.tower(station.tower());
            car.access(station);
        };
        return refit(name, before, before.andThen(car -> car.ledge(station)));
    }

    private static Refit refit(String name, CableStation station) {
        return refit(name, car -> car.tower(station.tower()), car -> {
            car.tower(station.tower());
            car.access(station);
            car.ledge(station);
        });
    }

    private static Refit refit(String name, Consumer<CableCar> before, Consumer<CableCar> now) {
        TownDraft old = new TownDraft(TownBlueprint.RADIUS);
        TownDraft present = new TownDraft(TownBlueprint.RADIUS);
        before.accept(new CableCar(old));
        now.accept(new CableCar(present));
        return Refit.between(name, old.blocks(), present.blocks());
    }
    // endregion

    private void tower(int west) {
        for (int x = west; x <= west + 1; x++) {
            for (int z : CABLES) this.town.fill(x, 1, z, x, PLATFORM - 1, z, LEG);
            for (int y : new int[] {4, PLATFORM - 1}) this.town.add(x, y, MIDDLE, "stripped_spruce_log[axis=z]");
        }
        for (int x = west - 1; x <= west + 2; x++) {
            for (int z = MIDDLE - 2; z <= MIDDLE + 2; z++) {
                boolean isEnd = x == west - 1 || x == west + 2;
                boolean isSide = Math.abs(z - MIDDLE) == 2;
                this.town.add(x, PLATFORM, z, "spruce_planks");
                if (isEnd && isSide) this.town.fill(x, PLATFORM + 1, z, x, ROOF - 1, z, LEG);
                else if (isSide) this.town.add(x, PLATFORM + 1, z, "spruce_fence");
                roof(x, z);
            }
        }
        wheel(west);
        this.town.add(west, PLATFORM + 1, MIDDLE, "lantern[hanging=false]");
        for (int side : new int[] {-1, 1}) {
            BlockFace look = side < 0 ? BlockFace.NORTH : BlockFace.SOUTH;
            this.town.sign(west, CableStation.SIGN, MIDDLE + 2 * side, "birch", look, SIGN_TEXT);
        }
    }

    /** A ladder up to the platform, a bell there, and fences where one could fall down. */
    private void access(CableStation station) {
        int west = station.tower();
        int ladder = west + 1;
        this.town.fill(ladder, 1, MIDDLE + 2, ladder, PLATFORM, MIDDLE + 2, "ladder[facing=south,waterlogged=false]");
        this.town.set(ladder, PLATFORM + 1, MIDDLE + 2, StationCanvas.AIR);
        for (int x : new int[] {west - 1, west + 2}) {
            for (int z = MIDDLE - 1; z <= MIDDLE + 1; z++) this.town.add(x, PLATFORM + 1, z, "spruce_fence");
        }
        this.town.add(
                station.bell().x(),
                station.bell().y(),
                station.bell().z(),
                "bell[attachment=floor,facing=east,powered=false]");
    }

    /**
     * Beside the platform and along the gondola, open to the sky: there is room for many and for those who are bigger. Two blocks wide
     * inside its fence, with gates to the gondola, so nobody falls down while it is away.
     */
    private void ledge(CableStation station) {
        int outside = MIDDLE - 5;
        int inside = MIDDLE - 2;
        for (int step = -3; step <= CableStation.LEDGE + 1; step++) {
            int x = station.alongLedge(step);
            boolean isEnd = step == -3 || step == CableStation.LEDGE + 1;
            for (int z = outside; z < inside; z++) {
                this.town.add(x, PLATFORM, z, "spruce_planks");
                if (isEnd || z == outside) this.town.add(x, PLATFORM + 1, z, "spruce_fence");
            }
            if (step > 0) {
                this.town.add(x, PLATFORM, inside, "spruce_planks");
                this.town.add(x, PLATFORM + 1, inside, isEnd ? "spruce_fence" : GATE);
                this.town.add(x, PLATFORM - 1, inside - 1, "stripped_spruce_log[axis=x]");
            } else if (step == -2 || step == -1) {
                this.town.set(x, PLATFORM + 1, inside, StationCanvas.AIR);
                this.town.fill(x, PLATFORM - 1, inside - 1, x, PLATFORM - 1, inside, "stripped_spruce_log[axis=z]");
            }
        }
        this.town.add(station.alongLedge(0), PLATFORM - 1, inside - 1, "stripped_spruce_log[axis=x]");
        this.town.add(station.alongLedge(CableStation.LEDGE + 1), PLATFORM + 2, outside, "lantern[hanging=false]");
    }

    /** With stripes, higher in the middle. */
    private void roof(int x, int z) {
        String color = Math.floorMod(x, 2) == 0 ? "red_wool" : "white_wool";
        this.town.add(x, ROOF + (Math.abs(z - MIDDLE) == 2 ? 0 : 1), z, color);
    }

    /** The cable turns around it. */
    private void wheel(int west) {
        this.town.fill(west - 1, CABLE, MIDDLE - 1, west + 2, CABLE, MIDDLE + 1, "waxed_cut_copper");
        this.town.set(west, CABLE, MIDDLE, "waxed_chiseled_copper");
        this.town.set(west + 1, CABLE, MIDDLE, "waxed_chiseled_copper");
        this.town.fill(west, CABLE + 1, MIDDLE, west + 1, ROOF, MIDDLE, LEG);
    }

    /** Only from before. */
    private void cabin(int x, int z, String color) {
        int roof = CABLE - 2;
        this.town.add(x, CABLE - 1, z, "iron_chain[axis=y]");
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCorner = dx != 0 && dz != 0;
                this.town.add(x + dx, roof, z + dz, color + "_concrete");
                this.town.add(x + dx, roof - 3, z + dz, color + "_concrete");
                if (dx == 0 && dz == 0) continue;
                this.town.add(x + dx, roof - 2, z + dz, isCorner ? color + "_concrete" : "white_concrete");
                this.town.add(x + dx, roof - 1, z + dz, isCorner ? color + "_concrete" : "light_blue_stained_glass");
            }
        }
        this.town.add(x, roof - 2, z, "lantern[hanging=false]");
    }
}
