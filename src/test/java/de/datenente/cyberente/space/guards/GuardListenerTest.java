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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GuardListenerTest {

    private final Guards guards = mock();
    private final IronGolem guard = mock();
    private final Zombie zombie = mock();
    private final GuardListener listener = new GuardListener(this.guards);

    @BeforeEach
    void aGuardAndAMonster() {
        when(this.zombie.getUniqueId()).thenReturn(UUID.randomUUID());
        when(this.zombie.getEquipment()).thenReturn(mock(EntityEquipment.class));
        when(this.guards.isGuard(this.guard)).thenReturn(true);
    }

    private static DamageSource by(Entity cause) {
        DamageSource source = mock();
        when(source.getCausingEntity()).thenReturn(cause);
        return source;
    }

    private void isShot() {
        EntityDamageEvent event = mock();
        DamageSource source = by(this.guard);
        when(event.getEntity()).thenReturn(this.zombie);
        when(event.getDamageSource()).thenReturn(source);
        this.listener.onShot(event);
    }

    /** @return how many items it drops */
    private int dies(Entity killer) {
        EntityDeathEvent event = mock();
        DamageSource source = by(killer);
        List<ItemStack> drops = new ArrayList<>(List.of(mock(ItemStack.class)));
        when(event.getEntity()).thenReturn(this.zombie);
        when(event.getDamageSource()).thenReturn(source);
        when(event.getDrops()).thenReturn(drops);
        this.listener.onDeath(event);
        return drops.size();
    }

    @Test
    void whatAGuardKillsDropsNothing() {
        assertEquals(0, dies(this.guard));
        assertEquals(1, dies(null));
    }

    @Test
    void whatAGuardHitDropsOnlyForPlayers() {
        isShot();
        assertEquals(0, dies(null));
        assertEquals(1, dies(mock(Player.class)));
    }

    @Test
    void whatIsGoneIsForgotten() {
        isShot();
        EntityRemoveEvent event = mock();
        when(event.getEntity()).thenReturn(this.zombie);
        this.listener.onRemove(event);
        verify(this.guards).forget(this.zombie);
        assertEquals(1, dies(null));
    }
}
