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

import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.Comparator;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/** Whom roaming monsters hunt: only players, and nobody in a protected zone. On the region of the monster. */
final class Prey {

    /** They notice players this close (blocks). */
    static final double SIGHT = 32;

    /** Further away they lose them. */
    static final double REACH = 48;

    private final StationZone zone;

    Prey(StationZone zone) {
        this.zone = zone;
    }

    boolean isPrey(Mob hunter, Player player, double range) {
        // On Folia a player in another region is far away
        return Bukkit.isOwnedByCurrentRegion(player)
                && player.getWorld().equals(hunter.getWorld())
                && !player.isDead()
                && !player.getGameMode().isInvulnerable()
                && player.getLocation().distanceSquared(hunter.getLocation()) <= range * range
                && !isSafe(player);
    }

    boolean isSafe(Player player) {
        return this.zone.isProtected(player.getLocation().getBlock());
    }

    /** Whether somebody is around for whom it stays, also in a zone. */
    static boolean isAnybodyNear(Mob mob, double range) {
        Location place = mob.getLocation();
        return mob.getWorld().getPlayers().stream()
                .filter(Bukkit::isOwnedByCurrentRegion)
                .anyMatch(player -> player.getLocation().distanceSquared(place) <= range * range);
    }

    /** The one it already hunts, or the nearest it can see. */
    Optional<Player> find(Mob hunter) {
        if (hunter.getTarget() instanceof Player player && isPrey(hunter, player, REACH)) return Optional.of(player);
        return hunter.getWorld().getPlayers().stream()
                .filter(player -> isPrey(hunter, player, SIGHT) && hunter.hasLineOfSight(player))
                .min(Comparator.comparingDouble(player -> player.getLocation().distanceSquared(hunter.getLocation())));
    }
}
