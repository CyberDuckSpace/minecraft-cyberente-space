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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.SignText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationChunks.Placement;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import de.datenente.cyberente.space.town.build.CableCar;
import de.datenente.cyberente.space.town.build.LetterBoxes;
import de.datenente.cyberente.space.town.build.Refit;
import de.datenente.cyberente.space.town.build.Refit.Change;
import de.datenente.cyberente.space.town.cable.CableStation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.jspecify.annotations.Nullable;

/**
 * Brings finished towns up to what new ones have, in {@link #STEPS}: each of them once in each town. What somebody has changed stays as
 * it is.
 */
public final class TownRefit {

    /** Written on the old signs, also in the texts that a server has changed around it. */
    private static final String OLD_SIGN = "zum Anschauen";

    private static final int CHUNK_MASK = 15;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final Messages messages;
    private final Towns towns;
    private final BooleanSupplier enabled;
    private final Consumer<TownPlace> onDone;

    /**
     * Something that towns did not have from the beginning.
     *
     * @param marker remembers in the world that it is done
     * @param signs that may still have their old text
     */
    private record Step(StationMarker marker, List<Refit> refits, List<BlockPos> signs) {

        static Step of(String name, List<Refit> refits) {
            return new Step(new StationMarker(name), refits, List.of());
        }

        Stream<BlockPos> places() {
            return Stream.concat(
                    this.refits.stream()
                            .flatMap(refit -> refit.changes().stream())
                            .map(Change::pos),
                    this.signs.stream());
        }
    }

    /** The oldest first: what it builds is what is there now, so nothing is left for the later ones. */
    private static final List<Step> STEPS = List.of(
            new Step(
                    new StationMarker("quakenburg_cable_car"),
                    CableCar.refits(),
                    Stream.of(CableStation.values())
                            .flatMap(station -> station.signs().stream())
                            .toList()),
            Step.of("quakenburg_cable_ledge", CableCar.ledges()),
            Step.of("quakenburg_letter_boxes", LetterBoxes.refits()));

    /** Worlds in which it is being built. */
    private final Set<UUID> working = new HashSet<>();

    /**
     * @param enabled while it is off nothing is built
     * @param onDone runs on the global region for each town that has everything, also after a restart
     */
    public TownRefit(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            Towns towns,
            BooleanSupplier enabled,
            Consumer<TownPlace> onDone) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.messages = messages;
        this.towns = towns;
        this.enabled = enabled;
        this.onDone = onDone;
        towns.onReady(this::start);
    }

    /** The town was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().stream()
                .flatMap(world -> this.towns.in(world).stream())
                .forEach(this::start);
    }

    private void start(TownPlace town) {
        World world = Bukkit.getWorld(town.world());
        if (world == null) return;
        List<Step> open = STEPS.stream()
                .filter(step -> step.marker().read(world).isEmpty())
                .toList();
        if (open.isEmpty()) {
            this.onDone.accept(town);
            return;
        }
        if (!this.enabled.getAsBoolean() || !this.working.add(town.world())) return;
        CompletableFuture<Void> work = CompletableFuture.completedFuture(null);
        for (Step step : open) work = work.thenCompose(ignored -> build(world, town, step));
        work.whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> end(world, town, error)));
    }

    private CompletableFuture<Void> build(World world, TownPlace town, Step step) {
        List<ChunkPos> around = step.places()
                .map(pos -> ChunkPos.of(pos.plus(town.middle())))
                .distinct()
                .toList();
        CompletableFuture<Void> done = new CompletableFuture<>();
        this.chunks
                .snapshots(world, around)
                .thenCompose(snapshots -> change(world, town, around, step, snapshots))
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    if (error != null) {
                        done.completeExceptionally(error);
                        return;
                    }
                    StationSite site =
                            new StationSite(town.middle().x(), town.middle().z(), false);
                    step.marker().write(world, new Entry(site, town.middle().y(), true));
                    done.complete(null);
                }));
        return done;
    }

    private void end(World world, TownPlace town, @Nullable Throwable error) {
        this.working.remove(town.world());
        if (error != null) {
            this.logger.log(
                    Level.WARNING,
                    "The town in world " + world.getName() + " could not be changed, next try on the next start",
                    error);
            return;
        }
        this.onDone.accept(town);
    }

    private CompletableFuture<Void> change(
            World world, TownPlace town, List<ChunkPos> around, Step step, Map<ChunkPos, ChunkSnapshot> snapshots) {
        Map<ChunkPos, List<Placement>> placements = new HashMap<>();
        around.forEach(chunk -> placements.put(chunk, new ArrayList<>()));
        for (Refit refit : step.refits()) {
            List<Placement> missing = missing(town, refit, snapshots);
            if (missing == null) {
                this.logger.warning("Not changing " + refit.name() + " of the town in world " + world.getName()
                        + ": somebody has built there. If it is in the way, an admin can take it away with /build");
                continue;
            }
            missing.forEach(
                    placement -> placements.get(ChunkPos.of(placement.pos())).add(placement));
        }
        return this.chunks.place(world, placements, chunk -> renewSigns(chunk, step.signs(), town.middle()));
    }

    /** What still has to be placed, null if a block is neither as it was built nor as it should be. */
    private static @Nullable List<Placement> missing(
            TownPlace town, Refit refit, Map<ChunkPos, ChunkSnapshot> snapshots) {
        List<Placement> missing = new ArrayList<>();
        for (Change change : refit.changes()) {
            BlockPos pos = change.pos().plus(town.middle());
            BlockData present =
                    snapshots.get(ChunkPos.of(pos)).getBlockData(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK);
            BlockData now = Bukkit.createBlockData(change.now());
            // The server stopped before it was remembered
            if (present.equals(now)) continue;
            if (!present.equals(Bukkit.createBlockData(change.before()))) return null;
            missing.add(new Placement(pos, now));
        }
        return missing;
    }

    /** On the thread of the region. */
    private void renewSigns(Chunk chunk, List<BlockPos> signs, BlockPos middle) {
        signs.stream()
                .map(middle::plus)
                .filter(pos -> pos.x() >> 4 == chunk.getX() && pos.z() >> 4 == chunk.getZ())
                .map(pos -> chunk.getBlock(pos.x() & CHUNK_MASK, pos.y(), pos.z() & CHUNK_MASK)
                        .getState())
                .filter(Sign.class::isInstance)
                .map(Sign.class::cast)
                .filter(TownRefit::isOld)
                .forEach(sign -> SignText.write(sign, this.messages.lines(CableCar.SIGN_TEXT)));
    }

    private static boolean isOld(Sign sign) {
        return sign.getSide(Side.FRONT).lines().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .anyMatch(OLD_SIGN::equals);
    }
}
