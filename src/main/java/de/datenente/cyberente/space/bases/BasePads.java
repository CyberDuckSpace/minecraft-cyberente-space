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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.AirBlocks;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.PadBuilder;
import de.datenente.cyberente.space.moon.station.PadPlaces;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.World;

/**
 * Gives each finished side base a charging pad, new ones and those from before; broken bases have none. One after the other, on
 * the global region.
 */
final class BasePads {

    private static final long PERIOD_TICKS = 60L;

    /** No dome is higher. */
    private static final int MAX_HEIGHT = 12;

    private final TaskScheduler scheduler;
    private final BaseRegistry registry;
    private final PadBuilder builder;
    private final Predicate<Planet> enabled;

    /** Those that are done or could not be built, so each is only tried once. */
    private final Set<Key> tried = new HashSet<>();

    private boolean working;

    private record Key(UUID world, String base) {}

    private record Job(World world, Planet planet, SmallBase base) {}

    /** @param enabled whether the side bases of a planet get pads now */
    BasePads(TaskScheduler scheduler, BaseRegistry registry, PadBuilder builder, Predicate<Planet> enabled) {
        this.scheduler = scheduler;
        this.registry = registry;
        this.builder = builder;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> look(), PERIOD_TICKS, PERIOD_TICKS);
    }

    /** Clear of generator and ducts, so the base keeps its air, and of whoever arrives. The best one comes first. */
    static List<BlockPos> floors(BasePlan plan) {
        List<BlockPos> needed = new ArrayList<>();
        plan.blocks().forEach((pos, block) -> {
            if (block.startsWith(BaseLayout.GENERATOR)) needed.addAll(AirBlocks.base(pos));
            if (block.equals(BaseLayout.DUCT)) needed.add(pos);
        });
        return PadPlaces.near(plan.blocks(), plan.arrival(), List.of(plan.arrival())).stream()
                .filter(floor -> !needed.contains(floor) && isInside(plan, floor))
                .toList();
    }

    /** Below a roof: not on the paved ground in front of the door. */
    private static boolean isInside(BasePlan plan, BlockPos floor) {
        return IntStream.rangeClosed(1, MAX_HEIGHT)
                .anyMatch(above -> plan.solid().containsKey(floor.up(above)));
    }

    private void look() {
        if (this.working) return;
        for (World world : Bukkit.getWorlds()) {
            Optional<Job> job = Planet.of(world)
                    .filter(Planet::isAirless)
                    .filter(this.enabled)
                    .flatMap(planet -> next(world, planet));
            if (job.isPresent()) {
                build(job.get());
                return;
            }
        }
    }

    private Optional<Job> next(World world, Planet planet) {
        return this.registry.load(world).stream()
                .filter(base -> base.isSide() && base.isDone())
                .filter(base -> this.tried.add(new Key(world.getUID(), base.id())))
                .filter(base -> marker(base).read(world).isEmpty())
                .findFirst()
                .map(base -> new Job(world, planet, base));
    }

    private void build(Job job) {
        SmallBase base = job.base();
        BasePlan plan = base.plan(job.planet());
        PadBuilder.Building building = new PadBuilder.Building(
                "side base " + base.name(), base.inWorld(new BlockPos(0, 0, 0)), plan.blocks(), floors(plan));
        Entry entry = new Entry(base.site(), base.floor(), true);
        this.working = true;
        this.builder
                .build(job.world(), building, () -> marker(base).write(job.world(), entry))
                .thenRun(() -> this.working = false);
    }

    private static StationMarker marker(SmallBase base) {
        return new StationMarker("side_base_pad_" + base.id());
    }
}
