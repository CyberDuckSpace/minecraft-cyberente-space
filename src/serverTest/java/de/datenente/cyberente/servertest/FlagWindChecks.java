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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.SpaceServerTest.nearby;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.flags.WindDirection;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/** The wind of a world and the flags on every kind of mast. Nobody looks at them here. */
final class FlagWindChecks {

    private static final NamespacedKey SCALE_Y = new NamespacedKey("cyberente", "flag_scale_y");

    /** The wave and the steps of a flag nobody looks at. */
    private static final double TOLERANCE = Math.toRadians(8);

    /** The largest step of a flag nobody looks at. */
    private static final double LARGEST_STEP = Math.toRadians(5);

    /** So many steps of every flag in the wind are enough ... */
    private static final int STEPS = 4;

    /** ... and nobody waits longer for them, as the wind can be slow. */
    private static final long LONGEST_SECONDS = 35;

    private static final long SAMPLE_MILLIS = 100;

    /** Less is only the wave. */
    private static final double SAME = Math.toRadians(1);

    /** West: right of a player who looks south, and the face of the wall that is clicked. */
    private static final double PLACED = Math.PI;

    private enum Mast {
        FREE(136, true),
        /** With more mast above the flag, and stretched to twice its height. */
        LOWER_AND_STRETCHED(152, true),
        BESIDE_A_WALL(168, false),
        PILLAR(184, false),
        WALL(200, false);

        private final int x;
        private final boolean turns;

        Mast(int x, boolean turns) {
            this.x = x;
            this.turns = turns;
        }
    }

    private final SpaceServerTest server;
    private final World world;
    private final Player player;

    FlagWindChecks(SpaceServerTest server) {
        this.server = server;
        this.world = server.getServer().getWorlds().getFirst();
        this.player = FlagChecks.player(place(Mast.FREE));
    }

    void run() {
        this.server.check("without wind every flag points where it was placed", () -> {
            for (Mast mast : Mast.values()) place(mast, true);
            soon(this::allAsPlaced, "not as placed");
        });
        this.server.check("with wind only flags on free-standing masts turn", () -> {
            this.server.space("enable " + Feature.FLAG_WIND.word());
            soon(this::allInTheWind, "not in the wind");
            isTrue(this.server.answer("cyberente help flags").contains("dreht sich"), "no help");
        });
        this.server.check("the wind changes without jumps", this::changesWithoutJumps);
        this.server.check("a storm does not change the direction", () -> {
            weather(true);
            soon(this::allInTheWind, "not in the wind");
            weather(false);
        });
        this.server.check("the flags of loaded chunks are in the wind at once", this::reloaded);
        this.server.check("a flag gets out of the way of a new wall", () -> {
            Location wall = place(Mast.FREE).add(1, 0, 2);
            build(wall, Material.STONE);
            soon(() -> isAt(Mast.FREE, PLACED), "still in the wind");
            build(wall, Material.AIR);
            soon(this::allInTheWind, "not back in the wind");
        });
        this.server.check("without wind all flags turn back", () -> {
            this.server.space("disable " + Feature.FLAG_WIND.word());
            soon(this::allAsPlaced, "not as placed");
        });
        this.server.check("the flags are taken down", () -> {
            for (Mast mast : Mast.values()) {
                Location place = place(mast);
                this.server.at(place, () -> new BlockBreakEvent(place.getBlock(), this.player).callEvent());
                eventually(() -> displays(mast) == 0, mast + " is still there");
                place(mast, false);
            }
        });
    }

    // region Masts
    private Location place(Mast mast) {
        return new Location(this.world, mast.x, 210, 40);
    }

    private void place(Mast mast, boolean there) throws Exception {
        Location place = place(mast);
        if (there) keepLoaded(mast, true);
        Material material = mast == Mast.PILLAR || mast == Mast.WALL ? Material.STONE : Material.OAK_FENCE;
        for (int y = -2; y <= 0; y++) build(place.clone().add(0, y, 0), there ? material : Material.AIR);
        if (mast == Mast.LOWER_AND_STRETCHED) build(place.clone().add(0, 1, 0), there ? material : Material.AIR);
        if (mast == Mast.BESIDE_A_WALL) build(place.clone().add(2, 0, 0), there ? Material.STONE : Material.AIR);
        if (!there) {
            keepLoaded(mast, false);
            return;
        }

        ItemStack item = this.server.onServer(FlagChecks::item);
        if (mast == Mast.LOWER_AND_STRETCHED) {
            item.editPersistentDataContainer(data -> data.set(SCALE_Y, PersistentDataType.DOUBLE, 0.4));
        }
        BlockFace face = mast == Mast.WALL ? BlockFace.WEST : BlockFace.UP;
        this.server.at(place, () -> FlagChecks.rightClick(this.player, item, place.getBlock(), face));
        eventually(() -> displays(mast) > 0, mast + ": not placed");
    }

    private void build(Location block, Material material) throws Exception {
        this.server.at(block, () -> {
            block.getBlock().setType(material);
            return true;
        });
    }
    // endregion

    // region Directions
    private int displays(Mast mast) throws Exception {
        Location place = place(mast);
        return this.server.at(place, () -> nearby(place, BlockDisplay.class).size());
    }

    /** The middle of all columns, so the wave does not count. */
    private double direction(Mast mast) throws Exception {
        return await(startDirection(mast));
    }

    private CompletableFuture<Double> startDirection(Mast mast) {
        Location place = place(mast);
        return this.server.start(place, () -> {
            Vector3f sum = new Vector3f();
            Collection<BlockDisplay> displays = nearby(place, BlockDisplay.class);
            for (BlockDisplay display : displays) {
                sum.add(display.getTransformation().getLeftRotation().transform(new Vector3f(1, 0, 0)));
            }
            return Math.atan2(-sum.z, sum.x);
        });
    }

    private Map<Mast, Long> directions() {
        Map<Mast, Long> directions = new EnumMap<>(Mast.class);
        try {
            for (Mast mast : Mast.values()) directions.put(mast, Math.round(Math.toDegrees(direction(mast))));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        return directions;
    }

    private double wind() {
        return WindDirection.at(this.world.getName(), this.world.getGameTime());
    }

    private static double between(double one, double other) {
        return Math.abs(Math.IEEEremainder(one - other, 2 * Math.PI));
    }

    private boolean isAt(Mast mast, double direction) throws Exception {
        return displays(mast) > 0
                && between(direction(mast), direction) < TOLERANCE
                && between(bedrockDirection(mast), direction) < TOLERANCE;
    }

    /** Of the stand with the model for Bedrock players. */
    private double bedrockDirection(Mast mast) throws Exception {
        Location place = place(mast);
        return this.server.at(place, () -> {
            Vector facing = nearby(place, ArmorStand.class)
                    .iterator()
                    .next()
                    .getLocation()
                    .getDirection();
            return Math.atan2(-facing.getZ(), facing.getX());
        });
    }

    private boolean allAsPlaced() throws Exception {
        for (Mast mast : Mast.values()) if (!isAt(mast, PLACED)) return false;
        return true;
    }

    private boolean allInTheWind() throws Exception {
        isTrue(between(wind(), PLACED) > 2 * TOLERANCE, "the wind blows the way the flags were placed");
        for (Mast mast : Mast.values()) if (!isAt(mast, mast.turns ? wind() : PLACED)) return false;
        return true;
    }
    // endregion

    /** Says where the flags point in the end. */
    private void soon(Callable<Boolean> condition, String otherwise) throws Exception {
        try {
            eventually(condition, otherwise);
        } catch (AssertionError failure) {
            throw new AssertionError(failure.getMessage() + ": " + directions(), failure);
        }
    }

    private void changesWithoutJumps() throws Exception {
        Map<Mast, Double> last = new EnumMap<>(Mast.class);
        Map<Mast, Integer> steps = new EnumMap<>(Mast.class);
        double before = wind();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(LONGEST_SECONDS);
        while (System.nanoTime() < end && !haveTurned(steps)) {
            Map<Mast, CompletableFuture<Double>> now = new EnumMap<>(Mast.class);
            for (Mast mast : Mast.values()) now.put(mast, startDirection(mast));
            for (Mast mast : Mast.values()) {
                double direction = await(now.get(mast));
                Double previous = last.put(mast, direction);
                double step = previous == null ? 0 : between(direction, previous);
                isTrue(step < LARGEST_STEP, mast + " jumped by " + Math.toDegrees(step) + " degrees");
                if (step > SAME) steps.merge(mast, 1, Integer::sum);
            }
            Thread.sleep(SAMPLE_MILLIS);
        }
        isTrue(wind() != before, "no change");
        isTrue(allInTheWind(), "not in the wind: " + directions());
    }

    private static boolean haveTurned(Map<Mast, Integer> steps) {
        return Stream.of(Mast.values())
                .filter(mast -> mast.turns)
                .allMatch(mast -> steps.getOrDefault(mast, 0) >= STEPS);
    }

    private void weather(boolean storm) throws Exception {
        this.server.onServer(() -> {
            this.world.setStorm(storm);
            this.world.setThundering(storm);
            return true;
        });
    }

    /** All chunks: one that is kept loaded keeps those around it. */
    private void reloaded() throws Exception {
        for (Mast mast : Mast.values()) keepLoaded(mast, false);
        for (Mast mast : Mast.values()) eventually(() -> !isLoaded(mast), "the chunk stays: " + mast);
        for (Mast mast : Mast.values()) keepLoaded(mast, true);
        for (Mast mast : Mast.values()) {
            eventually(() -> isLoaded(mast) && displays(mast) > 0, "the flag is not back: " + mast);
            // Not on its way there
            isTrue(isAt(mast, mast.turns ? wind() : PLACED), "not in the wind: " + directions());
            Location place = place(mast);
            isTrue(this.server.at(place, () -> !nearby(place, Interaction.class).isEmpty()), "no hitbox: " + mast);
        }
    }

    private boolean isLoaded(Mast mast) {
        return this.world.isChunkLoaded(mast.x >> 4, place(mast).getBlockZ() >> 4);
    }

    private void keepLoaded(Mast mast, boolean loaded) throws Exception {
        this.server.onServer(() -> {
            this.world.setChunkForceLoaded(mast.x >> 4, place(mast).getBlockZ() >> 4, loaded);
            return true;
        });
    }
}
