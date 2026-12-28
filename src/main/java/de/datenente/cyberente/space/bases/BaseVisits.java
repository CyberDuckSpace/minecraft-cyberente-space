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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Side bases are found by the first player who comes to them; from then on everybody can warp there. */
final class BaseVisits {

    private static final long PERIOD_TICKS = 20L;

    /** Blocks from the middle, at the edge of the base; and up and down. */
    private static final int DISTANCE = BasePlan.RADIUS;

    private static final int HEIGHT = 12;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BaseRegistry registry;
    private final BaseWarps warps;
    private final Predicate<Planet> enabled;
    private final BooleanSupplier canWarp;

    BaseVisits(
            TaskScheduler scheduler,
            Messages messages,
            BaseRegistry registry,
            BaseWarps warps,
            Predicate<Planet> enabled,
            BooleanSupplier canWarp) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.registry = registry;
        this.warps = warps;
        this.enabled = enabled;
        this.canWarp = canWarp;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> look(), PERIOD_TICKS, PERIOD_TICKS);
    }

    /** On the global region. */
    private void look() {
        for (World world : Bukkit.getWorlds()) {
            Planet planet = Planet.of(world).filter(this.enabled).orElse(null);
            if (planet == null) continue;
            this.warps.refresh(world, planet);
            world.getPlayers().forEach(player -> this.scheduler.runOn(player, () -> look(player), null));
        }
    }

    /** On the thread of the player. */
    private void look(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        World world = player.getWorld();
        at(player.getLocation()).ifPresent(base -> this.scheduler.runGlobal(() -> find(world, base, player)));
    }

    private Optional<SmallBase> at(Location place) {
        return this.registry
                .sideBaseAt(place.getWorld(), place.getBlockX(), place.getBlockZ(), DISTANCE)
                .filter(base -> base.isDone() && !base.isFound())
                .filter(base -> Math.abs(place.getBlockY() - base.floor()) <= HEIGHT);
    }

    /** On the global region. */
    private void find(World world, SmallBase base, Player player) {
        // Two players at once: only the first one
        if (!this.registry.of(world).contains(base)) return;
        this.registry.save(world, base.found());
        Planet.of(world).ifPresent(planet -> this.warps.refresh(world, planet));
        this.messages.send(player, "base.found", base.name());
        if (this.canWarp.getAsBoolean()) this.messages.send(player, "base.found-warp", BaseDirectory.warpId(base));
    }
}
