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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.laser.LaserPos;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Now and then a meteoroid falls near a player on the moon. It never comes down near buildings, unless a laser protects
 * them: that one shoots it down.
 */
public final class Meteoroids {

    static final long PERIOD_TICKS = 60 * 20L;

    /** One of this many minutes brings a meteoroid to a player: about every ten minutes. */
    static final int CHANCE = 10;

    static final double MIN_DISTANCE = 16;
    static final double MAX_DISTANCE = 48;

    /** Meteoroids of a mission come down at most this far away. */
    static final double THREAT_DISTANCE = 20;

    private final TaskScheduler scheduler;
    private final MoonLasers lasers;
    private final BooleanSupplier enabled;

    public Meteoroids(TaskScheduler scheduler, MoonLasers lasers, BooleanSupplier enabled) {
        this.enabled = enabled;
        this.scheduler = scheduler;
        this.lasers = lasers;
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> tryNear(player), null);
                    }
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    private void tryNear(Player player) {
        if (!this.enabled.getAsBoolean() || !MoonRules.isMoon(player.getWorld())) return;
        if (ThreadLocalRandom.current().nextInt(CHANCE) != 0) return;
        fallAround(player.getLocation(), MIN_DISTANCE, MAX_DISTANCE, Impact.CRATER);
    }

    /** A meteoroid of a mission comes down around this place. It leaves no crater and no ore. */
    public void threaten(Location around) {
        if (this.enabled.getAsBoolean()) fallAround(around, 0, THREAT_DISTANCE, Impact.BLAST);
    }

    /**
     * One comes down exactly here, in any world. A crater stays only on natural moon
     * ground, and a laser nearby shoots at it. On the region of the place.
     */
    public void summon(Location place) {
        ImpactSite site = new ImpactSite(place.getWorld(), place.getBlockX(), place.getBlockZ());
        if (!site.isLoaded()) return;
        Impact impact = site.isNatural() ? Impact.CRATER : Impact.BLAST;
        Optional<LaserPos> laser = this.lasers.near(place);
        if (laser.isEmpty()) {
            launch(site, impact, null);
            return;
        }
        this.lasers.whenChecked(
                laser.get(),
                ready -> this.scheduler.runAt(place, () -> launch(site, impact, ready ? laser.get() : null)));
    }

    private void fallAround(Location middle, double min, double max, Impact impact) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(2 * Math.PI);
        double distance = random.nextDouble(min, max);
        Location place = middle.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        this.scheduler.runAt(place, () -> approach(place, impact));
    }

    /** On the region of the impact. */
    private void approach(Location place, Impact impact) {
        ImpactSite site = new ImpactSite(place.getWorld(), place.getBlockX(), place.getBlockZ());
        if (!site.isLoaded()) return;
        boolean natural = site.isNatural();
        Optional<LaserPos> laser = this.lasers.near(place);
        if (laser.isEmpty()) {
            if (natural) launch(site, impact, null);
            return;
        }
        this.lasers.whenChecked(
                laser.get(),
                ready -> this.scheduler.runAt(place, () -> {
                    if (!site.isLoaded() || !ready && !natural) return;
                    launch(site, impact, ready ? laser.get() : null);
                }));
    }

    private void launch(ImpactSite site, Impact impact, @Nullable LaserPos laser) {
        FallPath path = FallPath.random(ThreadLocalRandom.current());
        new MeteoroidFall(site, impact, path, this.scheduler, this.lasers, laser).start();
    }
}
