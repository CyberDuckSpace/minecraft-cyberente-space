package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.List;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import org.bukkit.block.BlockFace;

/** The workshop of the inventor at the edge of the town: a patched shed and a round tower full of copper, pipes and gears. */
final class WorkshopKit {

    private static final int X = 24;
    private static final int Z = -30;

    private static final int DEPTH = 4;

    /** The shed, along the front. */
    private static final int SHED_FROM = -7;

    private static final int SHED_TO = 2;
    private static final int SHED_HEIGHT = 5;

    private static final int TOWER_X = -1;
    private static final int TOWER_Z = 5;
    private static final double TOWER = 3.3;
    private static final int TOWER_HEIGHT = 11;

    private static final int STACK_Z = -1;
    private static final int STACK_HEIGHT = 15;
    private static final int STACK_BEND = 7;

    private static final String BEAMS = "stripped_oak_log[axis=y]";
    private static final String[] PATCHES = {
        "spruce_planks", "spruce_planks", "oak_planks", "orange_terracotta", "waxed_weathered_cut_copper", "yellow_terracotta"
    };
    private static final String[] STONES = {"tuff_bricks", "tuff_bricks", "polished_tuff", "stone_bricks", "tuff_bricks"};

    private final Plot plot;

    private WorkshopKit(Plot plot) {
        this.plot = plot;
    }

    /**
     * Where the upgrade bench can stand, relative to the middle of the town: between the workbench and the cauldron, then at the
     * windows. The town is finished on some servers, so this never becomes a part of the blueprint.
     */
    static final List<Spot> BENCHES = List.of(
            new Spot(new BlockPos(X - 2, 1, Z - 3), 0),
            new Spot(new BlockPos(X - 3, 1, Z + 3), 180),
            new Spot(new BlockPos(X - 6, 1, Z), 270));

    static void addTo(TownDraft town, int number) {
        WorkshopKit workshop = new WorkshopKit(new Plot(town, X, Z, BlockFace.SOUTH));
        workshop.shed();
        workshop.shedRoof();
        workshop.tower();
        workshop.telescope();
        workshop.pipes();
        workshop.stack();
        workshop.gear(DEPTH + 1, SHED_HEIGHT + 2, -3, 2);
        workshop.gear(TOWER_X + 4, 7, TOWER_Z, 1);
        workshop.inside();
        workshop.plot.home(number, 0, DEPTH + 2);
        workshop.plot.spot("workshop", Kind.WORKSHOP, DEPTH + 3, 3);
        workshop.plot.spot("tour_workshop", Kind.TOUR, DEPTH + 6, 0);
        town.walk("door_" + number, "tour_workshop", "workshop");
    }

    private void shed() {
        this.plot.fill(-DEPTH, 0, SHED_FROM, DEPTH, 0, SHED_TO, "polished_tuff");
        for (int x = -DEPTH; x <= DEPTH; x++) {
            for (int z = SHED_FROM; z <= SHED_TO; z++) {
                boolean isWall = Math.abs(x) == DEPTH || z == SHED_FROM || z == SHED_TO;
                if (!isWall) continue;
                boolean isPost = Math.abs(x) == DEPTH && (z - SHED_FROM) % 3 == 0;
                for (int y = 1; y <= SHED_HEIGHT; y++) {
                    this.plot.set(x, y, z, isPost ? BEAMS : Streets.pick(PATCHES, x * 5 + y, z * 3 - y));
                }
            }
        }
        this.plot.fill(DEPTH, 2, -6, DEPTH, 3, -2, "orange_stained_glass_pane");
        this.plot.fill(-1, 2, SHED_FROM, 1, 3, SHED_FROM, "light_blue_stained_glass_pane");
        this.plot.door(DEPTH, "spruce");
    }

    /** It only leans to the back, and one half is higher than the other. */
    private void shedRoof() {
        for (int x = -DEPTH - 1; x <= DEPTH + 1; x++) {
            int y = SHED_HEIGHT + 1 + (x + DEPTH + 1) / 2;
            boolean isLow = (x + DEPTH + 1) % 2 == 0;
            for (int z = SHED_FROM - 1; z <= SHED_TO; z++) {
                boolean isPatch = Streets.pick(PATCHES, x, z).endsWith("copper");
                String slab = isPatch ? "waxed_weathered_cut_copper_slab" : "waxed_exposed_cut_copper_slab";
                this.plot.set(x, y, z, slab + (isLow ? "[type=bottom]" : "[type=top]"));
            }
            if (Math.abs(x) > DEPTH) continue;
            for (int z : new int[] {SHED_FROM, SHED_TO}) this.plot.fill(x, SHED_HEIGHT + 1, z, x, y - 1, z, "spruce_planks");
        }
        this.plot.fill(DEPTH, SHED_HEIGHT + 1, SHED_FROM, DEPTH, SHED_HEIGHT + 4, SHED_TO, "spruce_planks");
    }

    private static boolean isTower(int x, int z, double radius) {
        return Math.hypot(x - TOWER_X, z - TOWER_Z) <= radius;
    }

    private void tower() {
        for (int x = TOWER_X - 4; x <= TOWER_X + 4; x++) {
            for (int z = TOWER_Z - 4; z <= TOWER_Z + 4; z++) {
                boolean isInside = isTower(x, z, TOWER - 1);
                if (!isTower(x, z, TOWER)) continue;
                this.plot.set(x, 0, z, "polished_tuff");
                for (int y = 1; y <= TOWER_HEIGHT; y++) {
                    String wall = y % 5 == 0 ? "waxed_cut_copper" : Streets.pick(STONES, x + y * 3, z - y * 5);
                    this.plot.set(x, y, z, isInside ? "air" : wall);
                }
                this.plot.set(x, TOWER_HEIGHT + 1, z, "waxed_cut_copper");
                if (!isInside) this.plot.set(x, TOWER_HEIGHT + 2, z, "iron_bars");
            }
        }
        this.plot.fill(TOWER_X, 5, TOWER_Z, TOWER_X, 5, TOWER_Z, "sea_lantern");
        for (int y : new int[] {3, 9}) {
            this.plot.set(TOWER_X - 3, y, TOWER_Z, "light_blue_stained_glass");
            this.plot.set(TOWER_X, y, TOWER_Z + 3, "light_blue_stained_glass");
        }
        this.plot.set(TOWER_X + 3, 3, TOWER_Z, "light_blue_stained_glass");
        // From the shed into the tower
        this.plot.fill(TOWER_X, 1, SHED_TO, TOWER_X, 2, SHED_TO, "air");
    }

    /** On the tower, it looks up over the front. */
    private void telescope() {
        int foot = TOWER_HEIGHT + 2;
        this.plot.fill(TOWER_X, foot, TOWER_Z, TOWER_X, foot + 1, TOWER_Z, "dark_oak_fence");
        for (int i = -1; i <= 3; i++) {
            String tube = i == 3 ? "light_blue_stained_glass" : i % 2 == 0 ? "waxed_copper_block" : "waxed_cut_copper";
            this.plot.set(TOWER_X + i, foot + 2 + Math.max(0, (i + 1) / 2), TOWER_Z, tube);
        }
    }

    private void pipes() {
        for (int z : new int[] {-6, -4}) {
            this.plot.fill(-DEPTH - 1, 1, z, -DEPTH - 1, SHED_HEIGHT + 3, z, "waxed_copper_grate");
            this.plot.set(-DEPTH - 1, SHED_HEIGHT + 4, z, "campfire[facing=east,lit=true,signal_fire=false]");
        }
        this.plot.fill(-DEPTH - 1, 2, -5, -DEPTH - 1, 2, -5, "waxed_copper_grate");
        this.plot.set(0, SHED_HEIGHT + 4, -6, "lightning_rod[facing=up]");
    }

    /** A bent smokestack of bricks behind the shed: its smoke is seen from everywhere in the town. */
    private void stack() {
        int x = -DEPTH - 3;
        for (int y = 0; y <= STACK_HEIGHT; y++) {
            int z = STACK_Z - (y >= STACK_BEND && y < STACK_BEND + 4 ? 1 : 0);
            String wall = y % 5 == 4 ? "waxed_weathered_cut_copper" : "bricks";
            this.plot.fill(x, y, z, x + 1, y, z + 1, wall);
        }
        int top = STACK_HEIGHT + 1;
        for (int ring = -1; ring <= 2; ring++) {
            for (int side = -1; side <= 2; side++) {
                boolean isRim = ring == -1 || ring == 2 || side == -1 || side == 2;
                boolean isCorner = (ring == -1 || ring == 2) && (side == -1 || side == 2);
                if (isCorner) continue;
                // Hay below a fire makes the smoke rise higher
                this.plot.set(x + ring, top, STACK_Z + side, isRim ? "waxed_cut_copper" : "hay_block[axis=y]");
                if (!isRim) {
                    this.plot.set(
                            x + ring, top + 1, STACK_Z + side, "campfire[facing=east,lit=true,signal_fire=true]");
                }
            }
        }
        // From the furnace inside
        this.plot.fill(-DEPTH - 1, 3, STACK_Z, -DEPTH - 1, 3, STACK_Z, "waxed_copper_grate");
    }

    /** Flat against a wall that looks to the front, with teeth at its sides. */
    private void gear(int x, int y, int z, int radius) {
        for (int up = -radius - 1; up <= radius + 1; up++) {
            for (int across = -radius - 1; across <= radius + 1; across++) {
                double distance = Math.hypot(up, across);
                boolean isTooth = distance <= radius + 1 && (up == 0 || across == 0 || Math.abs(up) == Math.abs(across));
                // The holes between the spokes
                boolean isHole = radius > 1 && Math.abs(up) == 1 && Math.abs(across) == 1;
                if (isHole || distance > radius + 0.3 && !isTooth) continue;
                boolean isHub = up == 0 && across == 0;
                String metal = isTooth && distance > radius + 0.3 ? "waxed_weathered_copper" : "waxed_cut_copper";
                this.plot.set(x, y + up, z + across, isHub ? "waxed_chiseled_copper" : metal);
            }
        }
    }

    private void inside() {
        this.plot.set(-3, 1, -6, "blast_furnace[facing=east,lit=true]");
        this.plot.set(-3, 1, -5, "anvil[facing=south]");
        this.plot.set(-3, 1, -4, "smithing_table");
        this.plot.set(-3, 1, -3, "crafting_table");
        this.plot.set(-3, 1, -1, "cauldron");
        this.plot.set(3, 1, -6, "redstone_lamp[lit=true]");
        this.plot.set(3, 1, -5, "waxed_copper_bulb[lit=true,powered=false]");
        this.plot.set(-3, 1, 1, "waxed_copper_block");
        this.plot.set(-3, 2, 1, "lightning_rod[facing=up]");
        for (int z : new int[] {-5, 0}) this.plot.set(0, SHED_HEIGHT, z, "sea_lantern");
        this.plot.set(TOWER_X, 1, TOWER_Z + 1, "enchanting_table");
        this.plot.set(TOWER_X, TOWER_HEIGHT, TOWER_Z, "sea_lantern");
    }
}
