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
package de.datenente.cyberente.space.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Cow;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Villager;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class IntrudersTest {

    private static <T extends Mob> T thinking(Class<T> type) {
        T mob = mock(type);
        when(mob.hasAI()).thenReturn(true);
        when(mob.isAware()).thenReturn(true);
        PersistentDataContainer data = mock();
        when(mob.getPersistentDataContainer()).thenReturn(data);
        return mob;
    }

    private static boolean isShot(Class<? extends Mob> type) {
        return Intruders.isIntruder(thinking(type));
    }

    private static boolean isZombieShot(Consumer<Zombie> special) {
        Zombie zombie = thinking(Zombie.class);
        special.accept(zombie);
        return Intruders.isIntruder(zombie);
    }

    @Test
    void monstersAreShot() {
        assertTrue(isShot(Zombie.class));
        assertTrue(isShot(Slime.class));
        assertTrue(isShot(Phantom.class));
    }

    @Test
    void everybodyElseIsSpared() {
        assertFalse(isShot(Cow.class));
        assertFalse(isShot(Villager.class));
        assertFalse(isShot(WanderingTrader.class));
        assertFalse(isShot(IronGolem.class));
        assertFalse(Intruders.isIntruder(mock(Player.class)));
    }

    @Test
    void strongOnesAreShotToo() {
        assertTrue(isShot(Wither.class));
        assertTrue(isShot(Warden.class));
        assertFalse(isShot(EnderDragon.class));
    }

    @Test
    void monstersOfSomebodyAreSpared() {
        assertFalse(isZombieShot(zombie -> when(zombie.customName()).thenReturn(Component.text("Pirat"))));
        assertFalse(isZombieShot(zombie -> when(zombie.isLeashed()).thenReturn(true)));
        assertFalse(isZombieShot(zombie -> when(zombie.isAware()).thenReturn(false)), "in the gravity laser");
        assertFalse(isZombieShot(zombie -> when(zombie.hasAI()).thenReturn(false)));
        assertFalse(isZombieShot(zombie -> when(zombie.isInvulnerable()).thenReturn(true)));
        assertFalse(isZombieShot(zombie -> when(zombie.isDead()).thenReturn(true)));
    }

    /** Raiders and the like have a name from the start. */
    @Test
    void monstersOfThePlanetsAreShotInSpiteOfTheirName() {
        assertTrue(isZombieShot(zombie -> {
            when(zombie.customName()).thenReturn(Component.text("Raider"));
            PersistentDataContainer data = zombie.getPersistentDataContainer();
            when(data.get(SpaceKeys.of("planet_monster"), PersistentDataType.STRING))
                    .thenReturn("raider");
        }));
    }

    @Test
    void onlyMonstersThatNobodyCalledStayAway() {
        assertTrue(Intruders.isUncalled(mock(Zombie.class), SpawnReason.NATURAL));
        assertTrue(Intruders.isUncalled(mock(Zombie.class), SpawnReason.SPAWNER));
        assertFalse(Intruders.isUncalled(mock(Cow.class), SpawnReason.NATURAL));
        assertFalse(Intruders.isUncalled(mock(Zombie.class), SpawnReason.CUSTOM), "of a mission");
        assertFalse(Intruders.isUncalled(mock(Zombie.class), SpawnReason.COMMAND));
        assertFalse(Intruders.isUncalled(mock(Zombie.class), SpawnReason.SPAWNER_EGG));
    }

    @Test
    void nobodyGainsFromTheGuards() {
        IronGolem guard = mock();
        Player player = mock();
        assertTrue(Intruders.isWorthless(guard, true, false), "shot at once");
        assertTrue(Intruders.isWorthless(null, false, true), "falls after a shot");
        assertFalse(Intruders.isWorthless(player, false, true), "a player did the rest");
        assertFalse(Intruders.isWorthless(null, false, false), "no guard was there");
    }

    @Test
    void whatItPickedUpStays() {
        ItemStack flesh = mock();
        ItemStack sword = mock();
        List<ItemStack> drops = new ArrayList<>(List.of(flesh, sword));
        Intruders.clear(drops, List.of(sword));
        assertEquals(List.of(sword), drops);
    }
}
