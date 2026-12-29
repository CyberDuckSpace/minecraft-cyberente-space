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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.backpack.BackpackContents;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import java.util.Arrays;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Keeps modules, improvements and the content of backpacks from being lost where the game destroys or merges items. Also while modules
 * are switched off: then there may still be some.
 */
final class SuitGuard implements Listener {

    private final SuitItems items;
    private final Messages messages;

    SuitGuard(SuitItems items, Messages messages) {
        this.items = items;
        this.messages = messages;
    }

    // region Workshops
    /** The second item is used up. */
    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        if (SuitItems.isUpgraded(event.getInventory().getSecondItem())) event.setResult(null);
    }

    /** Of two items only one is left. */
    @EventHandler
    public void onGrindstone(PrepareGrindstoneEvent event) {
        ItemStack upper = event.getInventory().getUpperItem();
        ItemStack lower = event.getInventory().getLowerItem();
        if (upper == null || upper.isEmpty() || lower == null || lower.isEmpty()) return;
        if (SuitItems.isUpgraded(upper) || SuitItems.isUpgraded(lower)) event.setResult(null);
    }

    /** From diamond to netherite. */
    @EventHandler
    public void onSmithing(PrepareSmithingEvent event) {
        ItemStack before = event.getInventory().getInputEquipment();
        ItemStack result = event.getResult();
        if (before == null || result == null || !SuitItems.isSuit(result)) return;
        if (before.getType() != result.getType()) event.setResult(this.items.afterSmithing(result));
    }

    /** Modules are made of something the game has recipes for. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        boolean hasModule = Arrays.stream(event.getInventory().getMatrix())
                .filter(Objects::nonNull)
                .anyMatch(item -> ModuleItems.kindOf(item).isPresent()
                        || UpgradeKits.of(item).isPresent());
        if (hasModule) event.getInventory().setResult(null);
    }
    // endregion

    /** Like elytra: the last point of durability stays, see {@link SuitItems#isWornOut}. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(PlayerItemDamageEvent event) {
        ItemStack item = event.getItem();
        if (!SuitItems.isUpgraded(item)) return;
        int left = SuitItems.spareDurability(item);
        if (event.getDamage() < left) return;
        if (left <= 0) {
            event.setCancelled(true);
            return;
        }
        event.setDamage(left);
        this.messages.send(event.getPlayer(), "suit.worn-out", item.effectiveName());
    }

    // region On the ground
    /** On a zombie it could break. */
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        boolean isPlayer = event.getEntity() instanceof Player;
        if (!isPlayer && SuitItems.isUpgraded(event.getItem().getItemStack())) event.setCancelled(true);
    }

    /** A full backpack survives fire, explosions and a long time on the ground, also after a death. */
    @EventHandler(ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        ItemStack item = event.getEntity().getItemStack();
        if (!BackpackContents.isLoaded(item)) return;
        event.getEntity().setUnlimitedLifetime(true);
        event.getEntity().setInvulnerable(true);
    }
    // endregion
}
