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
package de.datenente.cyberente.space.missions.explore;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import de.datenente.cyberente.space.bases.BaseExplorer;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Planet;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Which base a mission leads to. It names one of them, or a planet for any base there that the player has not found. From any
 * thread.
 */
public final class ExploreGoals {

    /** The bases are in the order they were built, so the first ones are not so far from where somebody has been. */
    private static final int NEAR = 3;

    private final BaseExplorer bases;

    /**
     * What was chosen for a step: as soon as the player is there he knows the base, and would be led to another one. After a
     * restart it is chosen anew.
     */
    private final Cache<String, String> chosen =
            CacheBuilder.newBuilder().expireAfterAccess(Duration.ofHours(12)).build();

    public ExploreGoals(BaseExplorer bases) {
        this.bases = bases;
    }

    /** Whether there is such a base, and bases have to be found. */
    boolean isOpen(String target) {
        return this.bases.isOn() && named(target).stream().findFirst().isPresent();
    }

    /** Whether the player knows all of them. */
    boolean areFound(UUID uuid, String target) {
        Player player = Bukkit.getPlayer(uuid);
        return player != null && named(target).stream().allMatch(base -> this.bases.hasFound(player, base));
    }

    /**
     * The base for a step.
     *
     * @param seed the same for everybody who does it together
     * @param here this world is taken if it has one
     */
    Optional<OfficialBase> find(UUID uuid, String target, String seed, World here) {
        List<OfficialBase> named = named(target).stream()
                .sorted(Comparator.comparing(base -> !base.place().getWorld().equals(here)))
                .toList();
        String before = this.chosen.getIfPresent(seed);
        Optional<OfficialBase> same =
                named.stream().filter(base -> base.id().equals(before)).findFirst();
        if (same.isPresent() || named.isEmpty()) return same;
        Player player = Bukkit.getPlayer(uuid);
        List<OfficialBase> unknown = named.stream()
                .filter(base -> player != null && !this.bases.hasFound(player, base))
                .toList();
        List<OfficialBase> choice = unknown.isEmpty() ? named : unknown;
        OfficialBase base = choice.get(Math.floorMod(seed.hashCode(), Math.min(NEAR, choice.size())));
        // Somebody asked at the same time
        String first = this.chosen.asMap().putIfAbsent(seed, base.id());
        return Optional.of(named.stream()
                .filter(other -> other.id().equals(first))
                .findFirst()
                .orElse(base));
    }

    /** The one a mission names, for its texts. */
    Optional<OfficialBase> single(String target) {
        return planet(target).isPresent()
                ? Optional.empty()
                : named(target).stream().findFirst();
    }

    /** Whether the player stands in this base. On the player's thread. */
    boolean isIn(Player player, OfficialBase base) {
        return this.bases
                .at(player.getLocation())
                .filter(here -> here.id().equals(base.id()))
                .isPresent();
    }

    void reveal(UUID player, OfficialBase base) {
        this.bases.reveal(player, base);
    }

    /** Main stations are known to everybody. */
    private List<OfficialBase> named(String target) {
        Predicate<OfficialBase> isMeant = planet(target)
                .<Predicate<OfficialBase>>map(planet -> base -> isSmallBaseOn(planet, base))
                .orElse(base -> this.bases.isCalled(base, target));
        return this.bases.all().stream()
                .filter(base -> base.kind() != OfficialBase.Kind.MAIN && isMeant.test(base))
                .toList();
    }

    private static boolean isSmallBaseOn(Planet planet, OfficialBase base) {
        boolean isSmall = base.kind() == OfficialBase.Kind.SIDE || base.kind() == OfficialBase.Kind.OWN;
        return isSmall
                && Planet.of(base.place().getWorld()).filter(planet::equals).isPresent();
    }

    static Optional<Planet> planet(String target) {
        for (Planet planet : Planet.values()) {
            if (planet.name().toLowerCase(Locale.ROOT).equals(target)) return Optional.of(planet);
        }
        return Optional.empty();
    }
}
