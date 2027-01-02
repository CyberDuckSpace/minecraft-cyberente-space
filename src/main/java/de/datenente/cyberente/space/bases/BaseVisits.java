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
import de.datenente.cyberente.space.bases.discovery.Discoveries;
import de.datenente.cyberente.space.missions.Planet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Notices who comes to a base. The first visitor of a side base opens its warp for everybody; if bases have to be found, each
 * player finds them on their own, see {@link Discoveries}.
 */
final class BaseVisits {

    private static final long PERIOD_TICKS = 20L;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BaseRegistry registry;
    private final BaseWarps warps;
    private final BaseExplorer explorer;
    private final Discoveries discoveries;
    private final Predicate<Planet> enabled;
    private final BooleanSupplier canWarp;

    BaseVisits(
            TaskScheduler scheduler,
            Messages messages,
            BaseRegistry registry,
            BaseWarps warps,
            BaseExplorer explorer,
            Discoveries discoveries,
            Predicate<Planet> enabled,
            BooleanSupplier canWarp) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.registry = registry;
        this.warps = warps;
        this.explorer = explorer;
        this.discoveries = discoveries;
        this.enabled = enabled;
        this.canWarp = canWarp;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> look(), PERIOD_TICKS, PERIOD_TICKS);
    }

    /** On the global region. */
    private void look() {
        List<OfficialBase> bases = this.explorer.all();
        for (World world : Bukkit.getWorlds()) {
            Planet planet = Planet.of(world).orElse(null);
            if (planet == null) continue;
            this.discoveries.look(world, openIn(world, bases));
            if (this.enabled.test(planet)) this.warps.refresh(world, planet);
            world.getPlayers().forEach(player -> this.scheduler.runOn(player, () -> look(player), null));
        }
    }

    private static Set<String> openIn(World world, List<OfficialBase> bases) {
        return bases.stream()
                .filter(base -> base.isFound() && base.place().getWorld().equals(world))
                .map(OfficialBase::id)
                .collect(Collectors.toSet());
    }

    /** On the thread of the player. */
    private void look(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        World world = player.getWorld();
        this.explorer.at(player.getLocation()).ifPresent(base -> {
            if (!base.isFound()) this.scheduler.runGlobal(() -> find(world, base, player));
            this.discoveries.find(player.getUniqueId(), base);
        });
    }

    /** On the global region. */
    private void find(World world, OfficialBase found, Player player) {
        SmallBase base = this.registry
                .sideBases(world)
                .filter(side -> BaseDirectory.warpId(side).equals(found.id()))
                .findFirst()
                .orElse(null);
        // Two players at once: only the first one
        if (base == null || base.isFound()) return;
        this.registry.save(world, base.found());
        Planet.of(world).ifPresent(planet -> this.warps.refresh(world, planet));
        // They are told that it is theirs
        if (this.discoveries.isOn()) return;
        this.messages.send(player, "base.found", base.name());
        if (this.canWarp.getAsBoolean()) this.messages.send(player, "base.found-warp", BaseDirectory.warpId(base));
    }
}
