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
package de.datenente.cyberente.space.moon.meteor;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Now and then many meteoroids fall on a moon within a minute. Everybody there is told before. */
public final class MeteorShowers {

    /**
     * @param everyMinutes one in about this time for each moon with players
     * @param rocks how many fall, for each player up to {@link #MAX_TARGETS}
     */
    public record Plan(int everyMinutes, int rocks) {}

    private static final long PERIOD_TICKS = 60 * 20L;

    /** Time to find a roof. */
    static final long WARNING_TICKS = 15 * 20L;

    static final long DURATION_TICKS = 60 * 20L;

    /** More players on a moon do not make it worse for each of them. */
    static final int MAX_TARGETS = 4;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Meteoroids meteoroids;
    private final Plan plan;
    private final BooleanSupplier enabled;

    /** Moons with a shower right now. */
    private final Set<UUID> active = ConcurrentHashMap.newKeySet();

    public MeteorShowers(
            TaskScheduler scheduler, Messages messages, Meteoroids meteoroids, Plan plan, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.meteoroids = meteoroids;
        this.plan = plan;
        this.enabled = enabled;
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    if (this.enabled.getAsBoolean()) Bukkit.getWorlds().forEach(this::tryBegin);
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    private void tryBegin(World world) {
        if (!MoonRules.isMoon(world) || players(world).isEmpty()) return;
        if (ThreadLocalRandom.current().nextInt(this.plan.everyMinutes()) == 0) begin(world);
    }

    /** One on this moon, if there is none. On the global region. */
    public void begin(World world) {
        if (!MoonRules.isMoon(world) || !this.active.add(world.getUID())) return;
        tell(world, "meteor.shower.warning", Sound.BLOCK_BELL_USE);
        long period = period(this.plan.rocks(), Math.clamp(players(world).size(), 1, MAX_TARGETS));
        long[] left = {DURATION_TICKS / period};
        this.scheduler.runGlobalTimer(task -> fall(task, world, left), WARNING_TICKS, period);
    }

    /** Ticks between two meteoroids. */
    static long period(int rocks, int targets) {
        return Math.max(1, DURATION_TICKS / ((long) rocks * targets));
    }

    private void fall(TaskHandle task, World world, long[] left) {
        List<Player> players = players(world);
        boolean isOver = left[0]-- <= 0;
        if (isOver || players.isEmpty() || !this.enabled.getAsBoolean()) {
            task.cancel();
            this.active.remove(world.getUID());
            tell(world, "meteor.shower.over", Sound.BLOCK_NOTE_BLOCK_CHIME);
            return;
        }
        Player target = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        this.scheduler.runOn(target, () -> this.meteoroids.rain(target), null);
    }

    private static List<Player> players(World world) {
        return List.copyOf(world.getPlayers());
    }

    private void tell(World world, String key, Sound sound) {
        for (Player player : players(world)) {
            this.messages.send(player, key);
            this.scheduler.runOn(
                    player,
                    () -> SoundGroup.WARNINGS.play(
                            player, player.getLocation(), sound, SoundCategory.WEATHER, 1f, 0.6f),
                    null);
        }
    }
}
