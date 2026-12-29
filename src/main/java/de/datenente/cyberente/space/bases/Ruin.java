/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.moon.station.AirBlocks;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Stream;

/**
 * A broken base: the same buildings with holes, dark lamps and cobwebs, and hardly any furniture. The same seed gives the
 * same ruin, so a build that was interrupted goes on with it.
 *
 * @param chests with loot
 * @param coins the one of them that also has Space Coins
 */
record Ruin(Map<BlockPos, String> blocks, List<BlockPos> chests, BlockPos coins) {

    private static final String AIR = StationCanvas.AIR;

    /** Nothing of it is left. */
    private static final Set<String> GONE = Set.of(
            "ender_chest",
            "water",
            "wheat",
            "potatoes",
            "farmland",
            "potted_fern",
            "stone_button",
            "iron_door",
            "end_rod",
            "sea_lantern");

    /** What may still stand there. */
    private static final Set<String> FURNITURE = Set.of(
            "furnace",
            "crafting_table",
            "bookshelf",
            "smooth_quartz",
            "composter",
            "daylight_detector",
            "quartz_pillar");

    private static final double KEEPS_GENERATOR = 0.4;
    private static final double KEEPS_FURNITURE = 0.6;
    private static final double KEEPS_LAMP = 0.2;
    private static final double KEEPS_GLASS = 0.7;
    private static final double KEEPS_BED = 0.5;
    private static final double CRACKED_FLOOR = 0.12;
    private static final double COBWEB = 0.12;

    /** What is left on the floor below a hole. */
    private static final double RUBBLE = 0.15;

    /** @param base a side base, see {@link BasePlan} */
    static Ruin of(Map<BlockPos, String> base, long seed) {
        Work work = new Work(base, new SplittableRandom(seed));
        work.decay();
        work.holes();
        work.furniture();
        work.cobwebs();
        List<BlockPos> chests = work.loot();
        return new Ruin(Map.copyOf(work.blocks), chests, chests.getFirst());
    }

    /** Where the air generator still stands. */
    Optional<BlockPos> generator() {
        return this.blocks.entrySet().stream()
                .filter(block -> block.getValue().equals(BaseLayout.GENERATOR))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    static String name(String block) {
        int properties = block.indexOf('[');
        return properties < 0 ? block : block.substring(0, properties);
    }

    private static final class Work {

        private final Map<BlockPos, String> before;
        private final Map<BlockPos, String> blocks;
        private final SplittableRandom random;

        /** In a fixed order: the order of a map is another one after a restart. */
        private final List<BlockPos> places;

        private Work(Map<BlockPos, String> base, SplittableRandom random) {
            this.before = base;
            this.blocks = new HashMap<>(base);
            this.random = random;
            this.places = base.keySet().stream()
                    .sorted(Comparator.comparingInt(BlockPos::y)
                            .thenComparingInt(BlockPos::x)
                            .thenComparingInt(BlockPos::z))
                    .toList();
        }

        private boolean keeps(double chance) {
            return this.random.nextDouble() < chance;
        }

        private Stream<BlockPos> all(String name) {
            return this.places.stream().filter(pos -> name(this.before.get(pos)).equals(name));
        }

        // region Decay
        private void decay() {
            for (BlockPos pos : this.places) {
                if (pos.y() < 0) continue;
                String block = this.before.get(pos);
                String name = name(block);
                if (GONE.contains(name)) this.blocks.put(pos, gone(pos, block, name));
                else if (name.endsWith("glass") && !keeps(KEEPS_GLASS)) this.blocks.put(pos, AIR);
                else if (pos.y() == 0 && !name.equals("iron_block") && keeps(CRACKED_FLOOR)) {
                    this.blocks.put(pos, this.random.nextBoolean() ? "andesite" : "cobbled_deepslate");
                }
            }
            if (!keeps(KEEPS_GENERATOR)) {
                all(BaseLayout.GENERATOR).forEach(generator -> {
                    this.blocks.put(generator, AIR);
                    AirBlocks.base(generator).forEach(metal -> this.blocks.put(metal, "andesite"));
                });
            }
        }

        private String gone(BlockPos pos, String block, String name) {
            if (name.equals(StationCanvas.LAMP)) return keeps(KEEPS_LAMP) ? block : "gray_concrete";
            // The floor stays closed
            return pos.y() == 0 ? "coarse_dirt" : AIR;
        }

        /** Through walls and roof, never into the ground. */
        private void holes() {
            List<BlockPos> shell = this.places.stream()
                    .filter(pos -> pos.y() >= 2)
                    .filter(pos -> {
                        String name = name(this.before.get(pos));
                        return name.equals(StationCanvas.WALL) || name.equals(StationCanvas.GLASS);
                    })
                    .toList();
            int count = this.random.nextInt(2, 5);
            for (int hole = 0; hole < count; hole++) {
                BlockPos middle = shell.get(this.random.nextInt(shell.size()));
                double radius = this.random.nextDouble(2, 4);
                for (BlockPos pos : this.places) {
                    if (pos.y() > 0 && distance(pos, middle) <= radius) this.blocks.put(pos, AIR);
                }
                rubble(middle, radius);
            }
        }

        private void rubble(BlockPos hole, double radius) {
            for (BlockPos pos : this.places) {
                boolean below = pos.y() == 1 && Math.hypot(pos.x() - hole.x(), pos.z() - hole.z()) <= radius + 1;
                if (below && isAir(pos) && keeps(RUBBLE)) {
                    this.blocks.put(pos, this.random.nextBoolean() ? "cobbled_deepslate_slab" : "andesite_slab");
                }
            }
        }

        private static double distance(BlockPos a, BlockPos b) {
            return Math.sqrt(square(a.x() - b.x()) + square(a.y() - b.y()) + square(a.z() - b.z()));
        }

        private static double square(int length) {
            return (double) length * length;
        }
        // endregion

        // region Rooms
        private void furniture() {
            for (BlockPos pos : this.places) {
                if (pos.y() < 1) continue;
                String name = name(this.before.get(pos));
                boolean isBroken = FURNITURE.contains(name) && !keeps(KEEPS_FURNITURE);
                if (isBroken || !stands(pos)) this.blocks.put(pos, AIR);
            }
            beds();
        }

        /** Nothing hangs in the air where a hole or a missing part is below. */
        private boolean stands(BlockPos pos) {
            String before = name(this.before.get(pos));
            boolean isOnMast = name(this.before.getOrDefault(pos.up(-1), AIR)).equals("quartz_pillar");
            if (!FURNITURE.contains(before) && !isOnMast) return true;
            // The solar panels reach out to all sides
            return before.equals("daylight_detector") || !isAir(pos.up(-1));
        }

        /** Both halves or none. */
        private void beds() {
            for (BlockPos head : this.places) {
                String block = this.before.get(head);
                if (!block.contains("part=head")) continue;
                BlockPos foot = Stream.of(1, -1)
                        .flatMap(step ->
                                Stream.of(head.plus(new BlockPos(step, 0, 0)), head.plus(new BlockPos(0, 0, step))))
                        .filter(pos ->
                                this.before.getOrDefault(pos, AIR).equals(block.replace("part=head", "part=foot")))
                        .findFirst()
                        .orElseThrow();
                // Holes and rubble may have taken one of them
                boolean isWhole = isUnchanged(head) && isUnchanged(foot);
                if (isWhole && keeps(KEEPS_BED)) continue;
                this.blocks.put(head, AIR);
                this.blocks.put(foot, AIR);
            }
        }

        private void cobwebs() {
            for (BlockPos pos : this.places) {
                if (pos.y() < 1 || !this.before.get(pos).equals(AIR) || !isAir(pos)) continue;
                long walls = Stream.of(
                                new BlockPos(1, 0, 0),
                                new BlockPos(-1, 0, 0),
                                new BlockPos(0, 0, 1),
                                new BlockPos(0, 0, -1),
                                new BlockPos(0, 1, 0))
                        .map(pos::plus)
                        .filter(side ->
                                name(this.blocks.getOrDefault(side, AIR)).equals(StationCanvas.WALL))
                        .count();
                if (walls >= 2 && keeps(COBWEB * walls)) this.blocks.put(pos, "cobweb");
            }
        }

        /** At the places of the storage chests and the barrel; at least one is left, whatever has hit the base. */
        private List<BlockPos> loot() {
            List<BlockPos> chests = new ArrayList<>(
                    Stream.concat(all("chest"), all("trapped_chest")).toList());
            List<BlockPos> barrels = all(name(BaseLayout.LOOT)).toList();
            int missing = this.random.nextInt(chests.size());
            this.blocks.put(chests.remove(missing), AIR);
            barrels.forEach(barrel -> this.blocks.put(barrel, AIR));
            if (this.random.nextBoolean()) chests.addAll(barrels);
            for (BlockPos chest : chests) {
                String block = this.before.get(chest).replace("trapped_chest", "chest");
                this.blocks.put(chest, name(block).equals("chest") ? block : "chest[facing=west,type=single]");
            }
            return List.copyOf(chests);
        }

        private boolean isUnchanged(BlockPos pos) {
            return this.before.get(pos).equals(this.blocks.get(pos));
        }

        private boolean isAir(BlockPos pos) {
            return this.blocks.getOrDefault(pos, AIR).equals(AIR);
        }
        // endregion
    }
}
