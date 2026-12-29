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

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Nothing to gain from those the guards shoot, and no guard is left behind. */
public final class GuardListener implements Listener {

    /** From here on an item is dropped for sure: the monster has picked it up. */
    private static final float SURE = 1;

    private final Guards guards;

    /** Monsters a guard has hit. */
    private final Set<UUID> wounded = ConcurrentHashMap.newKeySet();

    public GuardListener(Guards guards) {
        this.guards = guards;
    }

    // region Figures
    /** No lead, no name tag. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(PlayerInteractEntityEvent event) {
        if (this.guards.isGuard(event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        this.guards.removeStray(event.getEntity());
    }

    /** Also with its chunk. */
    @EventHandler
    public void onRemove(EntityRemoveEvent event) {
        this.guards.forget(event.getEntity());
        this.wounded.remove(event.getEntity().getUniqueId());
    }
    // endregion

    // region Spoils
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShot(EntityDamageEvent event) {
        if (this.guards.isGuard(event.getDamageSource().getCausingEntity())) {
            this.wounded.add(event.getEntity().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Entity killer = event.getDamageSource().getCausingEntity();
        boolean wasShot = this.wounded.contains(dead.getUniqueId());
        if (this.guards.isGuard(dead)) {
            event.getDrops().clear();
        } else if (Intruders.isWorthless(killer, this.guards.isGuard(killer), wasShot)) {
            Intruders.clear(event.getDrops(), pickedUp(dead));
            event.setDroppedExp(0);
        }
    }

    private static List<ItemStack> pickedUp(LivingEntity dead) {
        if (!(dead instanceof Mob mob)) return List.of();
        return Arrays.stream(EquipmentSlot.values())
                .filter(mob::canUseEquipmentSlot)
                .filter(slot -> mob.getEquipment().getDropChance(slot) >= SURE)
                .map(mob.getEquipment()::getItem)
                .filter(item -> !item.isEmpty())
                .toList();
    }
    // endregion
}
