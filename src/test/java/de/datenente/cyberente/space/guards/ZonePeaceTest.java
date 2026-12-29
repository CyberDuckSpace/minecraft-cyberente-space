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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Zombie;
import org.bukkit.event.Cancellable;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.Test;

class ZonePeaceTest {

    private boolean isInside = true;
    private boolean isSafe = true;
    private boolean isGuarded = true;
    private final ZonePeace peace = new ZonePeace(block -> this.isInside, () -> this.isSafe, () -> this.isGuarded);

    private <T extends Entity> EntityDamageEvent hurt(Class<T> type, DamageCause cause) {
        T victim = mock(type);
        Location place = mock();
        when(victim.getLocation()).thenReturn(place);
        EntityDamageEvent event = mock();
        when(event.getEntity()).thenReturn(victim);
        when(event.getCause()).thenReturn(cause);
        this.peace.onDamage(event);
        return event;
    }

    private CreatureSpawnEvent appears(SpawnReason reason) {
        CreatureSpawnEvent event = mock();
        Zombie zombie = mock();
        Location place = mock();
        when(event.getEntity()).thenReturn(zombie);
        when(event.getSpawnReason()).thenReturn(reason);
        when(event.getLocation()).thenReturn(place);
        this.peace.onSpawn(event);
        return event;
    }

    private static void isStopped(Cancellable event) {
        verify(event).setCancelled(true);
    }

    private static void goesOn(Cancellable event) {
        verify(event, never()).setCancelled(true);
    }

    @Test
    void nobodyIsHurtByAnything() {
        isStopped(hurt(Player.class, DamageCause.FALL));
        isStopped(hurt(Player.class, DamageCause.ENTITY_ATTACK));
        isStopped(hurt(Cow.class, DamageCause.ENTITY_EXPLOSION));
        isStopped(hurt(Villager.class, DamageCause.CUSTOM));
    }

    @Test
    void monstersAre() {
        goesOn(hurt(Zombie.class, DamageCause.ENTITY_ATTACK));
    }

    @Test
    void hitsOnVehiclesAndDecorationArrive() {
        goesOn(hurt(Interaction.class, DamageCause.ENTITY_ATTACK));
        goesOn(hurt(ArmorStand.class, DamageCause.ENTITY_ATTACK));
    }

    @Test
    void killAndTheVoidStillWork() {
        goesOn(hurt(Player.class, DamageCause.KILL));
        goesOn(hurt(Player.class, DamageCause.VOID));
    }

    @Test
    void onlyInTheZonesAndEachWithItsOwnSwitch() {
        this.isInside = false;
        goesOn(hurt(Player.class, DamageCause.FALL));
        goesOn(appears(SpawnReason.NATURAL));
        this.isInside = true;
        this.isSafe = false;
        goesOn(hurt(Player.class, DamageCause.FALL));
        isStopped(appears(SpawnReason.NATURAL));
        this.isSafe = true;
        this.isGuarded = false;
        isStopped(hurt(Player.class, DamageCause.FALL));
        goesOn(appears(SpawnReason.NATURAL));
    }

    @Test
    void monstersComeOnlyIfSomebodyCallsThem() {
        isStopped(appears(SpawnReason.NATURAL));
        goesOn(appears(SpawnReason.CUSTOM));
    }
}
