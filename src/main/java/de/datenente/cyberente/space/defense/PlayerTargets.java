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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Other players, only where the world allows it. The owner and the party are safe, whatever the party allows. */
final class PlayerTargets extends CreatureTargets<Player> {

    private final Function<UUID, Optional<Party>> partyOf;
    private final Predicate<Player> isVanished;

    PlayerTargets(
            HitRules rules, LaserBolts bolts, Function<UUID, Optional<Party>> partyOf, Predicate<Player> isVanished) {
        super(Player.class, rules, bolts);
        this.partyOf = partyOf;
        this.isVanished = isVanished;
    }

    @Override
    public String id() {
        return "players";
    }

    @Override
    public String nameKey() {
        return "defense.target.players";
    }

    @Override
    public String hintKey() {
        return "defense.target.players.hint";
    }

    @Override
    public Material icon() {
        return Material.PLAYER_HEAD;
    }

    @Override
    public boolean isForStations(World world) {
        return false;
    }

    @Override
    public boolean isUsual() {
        return false;
    }

    @Override
    boolean isTarget(LaserPost laser, Player player) {
        UUID owner = laser.owner();
        return owner != null
                && player.getWorld().getPVP()
                && !isFriend(this.partyOf, owner, player.getUniqueId())
                && !this.isVanished.test(player)
                && rules().canHit(laser.body(), player);
    }

    /** The owner himself, and everybody in his party. */
    static boolean isFriend(Function<UUID, Optional<Party>> partyOf, UUID owner, UUID player) {
        return owner.equals(player)
                || partyOf.apply(owner).filter(party -> party.contains(player)).isPresent();
    }
}
