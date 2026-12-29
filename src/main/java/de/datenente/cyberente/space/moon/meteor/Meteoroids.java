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
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Now and then a meteoroid falls near a player on the moon. It never comes down near buildings and protected zones, unless a
 * laser protects them: that one shoots it down.
 */
public final class Meteoroids {

    static final long PERIOD_TICKS = 60 * 20L;

    static final double MIN_DISTANCE = 16;
    static final double MAX_DISTANCE = 48;

    /** Those of a shower also come down right at the player. */
    static final double RAIN_DISTANCE = 36;

    /** Meteoroids of a mission come down at most this far away. */
    static final double THREAT_DISTANCE = 20;

    private final TaskScheduler scheduler;
    private final MoonLasers lasers;
    private final BooleanSupplier enabled;
    private final Supplier<MeteorWeather> weather;
    private final ZoneCheck zones;

    /** The protected zones. */
    @FunctionalInterface
    public interface ZoneCheck {
        /** Whether one can be this close (blocks), from any thread. */
        boolean isNear(Location place, int range);
    }

    /** @param weather what it is like at the moment */
    public Meteoroids(
            TaskScheduler scheduler,
            MoonLasers lasers,
            BooleanSupplier enabled,
            Supplier<MeteorWeather> weather,
            ZoneCheck zones) {
        this.weather = weather;
        this.zones = zones;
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
        ThreadLocalRandom random = ThreadLocalRandom.current();
        MeteorWeather now = this.weather.get();
        if (random.nextInt(now.everyMinutes()) != 0) return;
        Impact impact = random.nextInt(now.craterOneIn()) == 0 ? Impact.CRATER : Impact.BLAST;
        fallAround(player.getLocation(), MIN_DISTANCE, MAX_DISTANCE, impact, now.power());
    }

    /** One of a shower: around the player, without a crater. On the player's region. */
    void rain(Player player) {
        if (!this.enabled.getAsBoolean() || !MoonRules.isMoon(player.getWorld())) return;
        fallAround(
                player.getLocation(),
                0,
                RAIN_DISTANCE,
                Impact.BLAST,
                this.weather.get().power());
    }

    /**
     * A meteoroid of a mission comes down around this place. It leaves no crater and no ore, and is always a light
     * one: the animals have to get home.
     */
    public void threaten(Location around) {
        if (this.enabled.getAsBoolean()) fallAround(around, 0, THREAT_DISTANCE, Impact.BLAST, MeteorPower.LIGHT);
    }

    /**
     * One comes down exactly here, in any world. A crater stays only on natural moon
     * ground, and a laser nearby shoots at it. On the region of the place.
     */
    public void summon(Location place) {
        ImpactSite site = new ImpactSite(place.getWorld(), place.getBlockX(), place.getBlockZ());
        if (!site.isLoaded()) return;
        Impact impact = site.isNatural() ? Impact.CRATER : Impact.BLAST;
        MeteorPower power = this.weather.get().power();
        Optional<LaserPos> laser = this.lasers.near(place);
        if (laser.isEmpty()) {
            launch(site, impact, power, null);
            return;
        }
        this.lasers.whenChecked(
                laser.get(),
                ready -> this.scheduler.runAt(place, () -> launch(site, impact, power, ready ? laser.get() : null)));
    }

    private void fallAround(Location middle, double min, double max, Impact impact, MeteorPower power) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(2 * Math.PI);
        double distance = random.nextDouble(min, max);
        Location place = middle.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        this.scheduler.runAt(place, () -> approach(place, impact, power));
    }

    /** On the region of the impact. */
    private void approach(Location place, Impact impact, MeteorPower power) {
        ImpactSite site = new ImpactSite(place.getWorld(), place.getBlockX(), place.getBlockZ());
        if (!site.isLoaded()) return;
        boolean isFree = !isNearZone(place, power) && site.isNatural();
        Optional<LaserPos> laser = this.lasers.near(place);
        if (laser.isEmpty()) {
            if (isFree) launch(site, impact, power, null);
            return;
        }
        this.lasers.whenChecked(
                laser.get(),
                ready -> this.scheduler.runAt(place, () -> {
                    if (!site.isLoaded() || !ready && !isFree) return;
                    launch(site, impact, power, ready ? laser.get() : null);
                }));
    }

    private boolean isNearZone(Location place, MeteorPower power) {
        return this.zones.isNear(place, (int) Math.ceil(power.radius()));
    }

    /** One that a laser misses does nothing in a protected zone. */
    private void launch(ImpactSite site, Impact impact, MeteorPower power, @Nullable LaserPos laser) {
        boolean isSafe = isNearZone(site.center(), power);
        MeteorPower felt = isSafe ? power.harmless() : power;
        Impact left = isSafe ? Impact.BLAST : impact;
        FallPath path = FallPath.random(ThreadLocalRandom.current());
        new MeteoroidFall(site, left, felt, path, this.scheduler, this.lasers, laser).start();
    }
}
