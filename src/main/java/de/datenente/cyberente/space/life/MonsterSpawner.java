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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Lets groups of monsters appear around players on Mars and rarely on the moon: at a distance, never near a protected zone or
 * the place of a mission.
 */
final class MonsterSpawner {

    static final long PERIOD_TICKS = 60 * 20L;

    /** Players are asked one after the other, not all in the same tick. */
    private static final int SPREAD_TICKS = 20 * 20;

    static final double MIN_DISTANCE = 28;
    static final double MAX_DISTANCE = 40;

    /** The others stand at most this far from the first one. */
    private static final int GROUP_SPREAD = 4;

    /** Tries to find natural ground for one. */
    private static final int ATTEMPTS = 6;

    /** Whoever flies higher above the ground is left alone. */
    private static final double MAX_HEIGHT = 24;

    /** Monsters this close to a player count for the limit. */
    static final double CROWD_RADIUS = 56;

    /** Chunks around the player that must belong to the current region (Folia); covers {@link #CROWD_RADIUS}. */
    private static final int REGION_CHUNKS = 4;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Map<Planet, LifeConfig.Monsters> planets;
    private final RoamingMonsters monsters;
    private final StationZone zone;
    private final BiPredicate<Player, Location> isMission;
    private final Predicate<World> enabled;

    /** @param isMission whether the player works on something at this place */
    MonsterSpawner(
            TaskScheduler scheduler,
            Messages messages,
            Map<Planet, LifeConfig.Monsters> planets,
            RoamingMonsters monsters,
            StationZone zone,
            BiPredicate<Player, Location> isMission,
            Predicate<World> enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.planets = planets;
        this.monsters = monsters;
        this.zone = zone;
        this.isMission = isMission;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> askEverybody(), PERIOD_TICKS, PERIOD_TICKS);
    }

    private void askEverybody() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!this.enabled.test(player.getWorld())) continue;
            long delay = 1L + ThreadLocalRandom.current().nextInt(SPREAD_TICKS);
            this.scheduler.runOnLater(player, () -> tryNear(player), null, delay);
        }
    }

    /** On the region of the player. */
    private void tryNear(Player player) {
        World world = player.getWorld();
        Planet planet = Planet.of(world).orElse(null);
        if (planet == null || !planet.isAirless() || !this.enabled.test(world) || !isWanted(player)) return;
        LifeConfig.Monsters settings = this.planets.get(planet);
        Location middle = player.getLocation();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Danger danger = danger(planet, middle);
        if (random.nextDouble(Loot.CERTAIN) >= danger.chance(settings.chance())) return;
        if (!Bukkit.isOwnedByCurrentRegion(middle, REGION_CHUNKS)) return;
        int near = world.getNearbyEntitiesByType(Mob.class, middle, CROWD_RADIUS, PlanetMonsters::isOne)
                .size();
        int room = (int) Math.min(settings.maxNearPlayer() - near, settings.maxPerWorld() - this.monsters.count(world));
        double angle = random.nextDouble(2 * Math.PI);
        double distance = random.nextDouble(MIN_DISTANCE, MAX_DISTANCE);
        Location place = middle.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        if (!isFree(player, middle, settings) || !isFree(player, place, settings)) return;
        MonsterGroup group = MonsterGroup.random(planet, random);
        if (gather(planet, group.members(settings, danger, room, random), place, middle.getY()))
            announce(player, group);
    }

    private static boolean isWanted(Player player) {
        World world = player.getWorld();
        return !player.isDead()
                && !player.getGameMode().isInvulnerable()
                && world.getDifficulty() != Difficulty.PEACEFUL
                && Boolean.TRUE.equals(world.getGameRuleValue(GameRules.SPAWN_MOBS));
    }

    /** The moon has no night. */
    private Danger danger(Planet planet, Location place) {
        boolean isFar = !this.zone.isNearMainStation(
                place.getWorld(),
                place.getBlockX(),
                place.getBlockZ(),
                this.planets.get(planet).farDistance());
        return new Danger(
                planet == Planet.MARS && Danger.isNight(place.getWorld().getTime()), isFar);
    }

    private boolean isFree(Player player, Location place, LifeConfig.Monsters settings) {
        return !this.zone.isNear(place, settings.zoneDistance()) && !this.isMission.test(player, place);
    }

    /**
     * On the region of the place.
     *
     * @return whether there is at least one
     */
    private boolean gather(Planet planet, List<MonsterKind> members, Location place, double height) {
        boolean isSomebodyThere = false;
        for (MonsterKind kind : members) {
            Location ground = ground(planet, place, height);
            if (ground != null && this.monsters.spawn(kind, ground).isValid()) isSomebodyThere = true;
        }
        return isSomebodyThere;
    }

    private static @Nullable Location ground(Planet planet, Location place, double height) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int x = place.getBlockX() + random.nextInt(-GROUP_SPREAD, GROUP_SPREAD + 1);
            int z = place.getBlockZ() + random.nextInt(-GROUP_SPREAD, GROUP_SPREAD + 1);
            Location ground = planet.ground(place.getWorld(), x, z).orElse(null);
            if (ground != null && Math.abs(ground.getY() - height) <= MAX_HEIGHT) return ground;
        }
        return null;
    }

    private void announce(Player player, MonsterGroup group) {
        player.sendActionBar(this.messages.text(group.messageKey()));
        SoundGroup.WARNINGS.play(player, player.getLocation(), Sound.EVENT_RAID_HORN, SoundCategory.HOSTILE, 24f, 1.2f);
    }
}
