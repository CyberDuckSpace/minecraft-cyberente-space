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
package de.datenente.cyberente.space.guns;

import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** A gun can be a crossbow inside, see {@link GunBody}, but it does nothing of what a crossbow does. */
final class CrossbowGuard implements Listener {

    private final Predicate<@Nullable ItemStack> isGun;

    /** @param isGun finds all guns */
    CrossbowGuard(Predicate<@Nullable ItemStack> isGun) {
        this.isGun = isGun;
    }

    /** From the other hand it would shoot its arrow. The main hand belongs to the {@link GunListener}. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND
                && event.getAction().isRightClick()
                && this.isGun.test(event.getItem())) event.setUseItemInHand(Event.Result.DENY);
    }

    /** Also monsters that have picked one up. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!this.isGun.test(event.getBow())) return;
        event.setCancelled(true);
        if (event.getEntity() instanceof Player player) player.updateInventory();
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (this.isGun.test(event.getFuel())) event.setCancelled(true);
    }

    /** No enchantments of a crossbow. A new name is fine. */
    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack second = event.getInventory().getSecondItem();
        boolean isAlone = second == null || second.isEmpty();
        if (!isAlone && this.isGun.test(event.getInventory().getFirstItem())) event.setResult(null);
    }
}
