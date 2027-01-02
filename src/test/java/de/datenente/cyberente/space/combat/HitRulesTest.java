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
package de.datenente.cyberente.space.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartySetting;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HitRulesTest {
    /** The protected zone of these tests is everything west of 0. */
    private static final double INSIDE = -10;

    private static final double OUTSIDE = 10;

    private final World world = mock();
    private final Party party = mock();
    private final Player attacker = player(OUTSIDE);
    private final HitRules rules = new HitRules(
            place -> place.getX() < 0,
            player -> this.party.contains(player) ? Optional.of(this.party) : Optional.empty());

    @BeforeEach
    void theAttackerIsInAParty() {
        when(this.party.contains(this.attacker.getUniqueId())).thenReturn(true);
    }

    private <T extends LivingEntity> T at(Class<T> type, double x) {
        T entity = mock(type);
        when(entity.getLocation()).thenReturn(new Location(this.world, x, 64, 0));
        return entity;
    }

    private Player player(double x) {
        Player player = at(Player.class, x);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        return player;
    }

    private Player visible(double x) {
        Player player = player(x);
        when(this.attacker.canSee(player)).thenReturn(true);
        return player;
    }

    private boolean hits(Entity target) {
        return this.rules.isAllowed(this.attacker, this.attacker.getLocation(), target);
    }

    @Test
    void everybodyCanBeHit() {
        assertTrue(hits(at(Zombie.class, OUTSIDE)));
        assertTrue(hits(at(Pig.class, OUTSIDE)));
        assertTrue(hits(at(Villager.class, OUTSIDE)));
        assertTrue(hits(visible(OUTSIDE)));
    }

    @Test
    void nobodyIsHitInAProtectedZone() {
        assertFalse(hits(at(Zombie.class, INSIDE)));
        assertFalse(hits(visible(INSIDE)));
    }

    @Test
    void outOfAProtectedZoneOnlyMonstersAreHit() {
        when(this.attacker.getLocation()).thenReturn(new Location(this.world, INSIDE, 64, 0));
        assertOnlyMonsters();
    }

    /** The rocket is still on its way when its shooter leaves the zone. */
    @Test
    void whatWasShotInAProtectedZoneStaysHarmless() {
        Location start = new Location(this.world, INSIDE, 64, 0);
        assertFalse(this.rules.isAllowed(this.attacker, start, visible(OUTSIDE)));
        assertFalse(this.rules.isAllowed(this.attacker, start, at(Pig.class, OUTSIDE)));
        assertTrue(this.rules.isAllowed(this.attacker, start, at(Zombie.class, OUTSIDE)));
    }

    private void assertOnlyMonsters() {
        assertFalse(hits(visible(OUTSIDE)));
        assertFalse(hits(at(Pig.class, OUTSIDE)));
        assertFalse(hits(at(Villager.class, OUTSIDE)));
        assertFalse(hits(at(Zombie.class, INSIDE)));
        assertTrue(hits(at(Zombie.class, OUTSIDE)));
    }

    @Test
    void whatThePluginsNeedIsSafe() {
        Pig seat = at(Pig.class, OUTSIDE);
        when(seat.isInvulnerable()).thenReturn(true);
        Zombie dead = at(Zombie.class, OUTSIDE);
        when(dead.isDead()).thenReturn(true);
        assertFalse(hits(seat));
        assertFalse(hits(dead));
        assertFalse(hits(at(ArmorStand.class, OUTSIDE)));
        assertFalse(hits(mock(ItemDisplay.class)));
        assertFalse(hits(this.attacker));
    }

    @Test
    void armorAgainstLasersTakesItsShare() {
        Zombie plain = at(Zombie.class, OUTSIDE);
        Player armored = visible(OUTSIDE);
        HitRules armor = new HitRules(
                place -> false, player -> Optional.empty(), () -> true, target -> target == armored ? 0.25 : 1);
        assertEquals(8, armor.laserDamage(plain, 8));
        assertEquals(2, armor.laserDamage(armored, 8));
        assertEquals(8, this.rules.laserDamage(armored, 8), "without any armor known");
    }

    @Test
    void whoCannotFightOrIsHiddenIsSafe() {
        Player creative = visible(OUTSIDE);
        when(creative.getGameMode()).thenReturn(GameMode.CREATIVE);
        Player spectator = visible(OUTSIDE);
        when(spectator.getGameMode()).thenReturn(GameMode.SPECTATOR);
        assertFalse(hits(creative));
        assertFalse(hits(spectator));
        assertFalse(hits(player(OUTSIDE)), "the attacker does not see this one");
    }

    @Test
    void thePartyIsSafeUntilItAllowsDamage() {
        Player friend = visible(OUTSIDE);
        when(this.party.contains(friend.getUniqueId())).thenReturn(true);
        Wolf dog = pet(friend.getUniqueId());
        assertFalse(hits(friend));
        assertFalse(hits(dog));
        when(this.party.has(PartySetting.DAMAGE)).thenReturn(true);
        assertTrue(hits(friend));
        assertTrue(hits(dog));
    }

    @Test
    void theOwnPetIsAlwaysSafe() {
        when(this.party.has(PartySetting.DAMAGE)).thenReturn(true);
        assertFalse(hits(pet(this.attacker.getUniqueId())));
        assertTrue(hits(pet(UUID.randomUUID())));
        assertTrue(hits(at(Wolf.class, OUTSIDE)));
    }

    private Wolf pet(UUID owner) {
        Wolf wolf = at(Wolf.class, OUTSIDE);
        when(wolf.isTamed()).thenReturn(true);
        when(wolf.getOwnerUniqueId()).thenReturn(owner);
        return wolf;
    }

    @Test
    void aGuardHitsPlayersToo() {
        Zombie guard = at(Zombie.class, OUTSIDE);
        assertTrue(this.rules.isAllowed(guard, guard.getLocation(), player(OUTSIDE)));
        assertFalse(this.rules.isAllowed(guard, guard.getLocation(), player(INSIDE)));
        assertFalse(this.rules.isAllowed(guard, guard.getLocation(), guard));
    }

    @Test
    void theSpawnProtectionIsASquare() {
        Location spawn = new Location(this.world, 100, 64, -100);
        assertTrue(SpawnProtection.covers(spawn, 16, new Location(this.world, 116, 200, -116)));
        assertFalse(SpawnProtection.covers(spawn, 16, new Location(this.world, 117, 64, -100)));
        assertFalse(SpawnProtection.covers(spawn, 0, spawn), "switched off");
    }
}
