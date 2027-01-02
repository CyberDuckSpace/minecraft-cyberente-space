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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BenchBuilder;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchLook;
import de.datenente.cyberente.space.suit.bench.BenchPack;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Puts an upgrade bench into the workshop, once in each finished town, also in those from before there was one. It gets its own
 * look as soon as the resource pack has it, see {@link BenchPack}. Everything on the global region.
 */
public final class TownBench {

    /** The look the bench of a world has, by its name; missing as long as there is none. */
    private static final NamespacedKey LOOK = SpaceKeys.of("quakenburg_bench_look");

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BenchBuilder builder;
    private final Towns towns;
    private final Supplier<TownBlueprint> blueprint;
    private final BenchPack pack;
    private final BooleanSupplier enabled;

    /** Worlds in which it is being built. */
    private final Set<UUID> working = new HashSet<>();

    /**
     * @param pack once it is known, {@link #buildMissing} has to be called again
     * @param enabled while it is off nothing is built
     */
    public TownBench(
            Logger logger,
            TaskScheduler scheduler,
            BenchBuilder builder,
            Towns towns,
            Supplier<TownBlueprint> blueprint,
            BenchPack pack,
            BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.builder = builder;
        this.towns = towns;
        this.blueprint = blueprint;
        this.pack = pack;
        this.enabled = enabled;
        towns.onReady(this::start);
    }

    /** It was switched on, or the pack is known now. */
    public void buildMissing() {
        Bukkit.getWorlds().stream()
                .flatMap(world -> this.towns.in(world).stream())
                .forEach(this::start);
    }

    private void start(TownPlace town) {
        World world = Bukkit.getWorld(town.world());
        if (world == null || !this.enabled.getAsBoolean()) return;
        String shown = world.getPersistentDataContainer().get(LOOK, PersistentDataType.STRING);
        BenchLook wanted = this.pack.townLook().orElse(null);
        boolean isCurrent = shown != null && (wanted == null || wanted.name().equals(shown));
        if (isCurrent || !this.working.add(town.world())) return;
        BenchLook look = wanted == null ? BenchLook.NORMAL : wanted;
        work(world, town, look, shown != null)
                .whenComplete((ignored, error) -> this.scheduler.runGlobal(() -> {
                    this.working.remove(town.world());
                    end(world, town, look, error);
                }));
    }

    private CompletableFuture<Void> work(World world, TownPlace town, BenchLook look, boolean isBuilt) {
        List<Spot> places = spots(town);
        if (isBuilt) return this.builder.renew(world, places, look);
        Map<BlockPos, String> blocks = this.blueprint.get().blocks();
        Map<Spot, Material> floors = TownBlueprint.benches().stream()
                .collect(Collectors.toMap(
                        spot -> inWorld(spot, town),
                        spot -> material(blocks.get(spot.feet().up(-1)))));
        return this.builder.build(world, new BenchBuilder.Building("the town", places, floors), look);
    }

    private static List<Spot> spots(TownPlace town) {
        return TownBlueprint.benches().stream().map(spot -> inWorld(spot, town)).toList();
    }

    /** Where the bench in the town of a world can stand. On the global region. */
    public List<Block> blocks(World world) {
        return this.towns.in(world).map(TownBench::spots).orElse(List.of()).stream()
                .map(Spot::feet)
                .map(feet -> world.getBlockAt(feet.x(), feet.y(), feet.z()))
                .toList();
    }

    private static Spot inWorld(Spot spot, TownPlace town) {
        return new Spot(spot.feet().plus(town.middle()), spot.yaw());
    }

    /** @param block as in the blueprint, with its states */
    private static Material material(String block) {
        return Objects.requireNonNull(Material.matchMaterial(block.replaceFirst("\\[.*", "")), block);
    }

    private void end(World world, TownPlace town, BenchLook look, @Nullable Throwable error) {
        if (error != null) {
            this.logger.log(
                    Level.WARNING,
                    "The suit bench in the town in world " + world.getName()
                            + " could not be built, next try on the next start",
                    error);
            return;
        }
        world.getPersistentDataContainer().set(LOOK, PersistentDataType.STRING, look.name());
        // The pack may be known by now
        start(town);
    }
}
