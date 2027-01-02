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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.worlds.SafeFall;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

/** Looks after the items of the spaceships, those from old versions too. */
final class ShipItemListener implements Listener {

    /** Up to 0.2.3 a UFO was gone while its pilot was offline, and they were owed the item. */
    private static final NamespacedKey OWED = SpaceKeys.of("ufo_owed");

    private final TaskScheduler scheduler;
    private final ShipItems items;

    ShipItemListener(TaskScheduler scheduler, ShipItems items) {
        this.scheduler = scheduler;
        this.items = items;
    }

    /** The item is a nether star: it must not become a beacon. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (ShipItems.isShip(ingredient)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        giveBackOwed(player);
        this.items.renew(player.getInventory());
        // Left the server on the way down
        if (player.hasPotionEffect(PotionEffectType.SLOW_FALLING)) SafeFall.start(this.scheduler, player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        this.items.renew(event.getInventory());
        this.items.renew(event.getPlayer().getInventory());
    }

    /** Lost their UFO before UFOs stayed in the world: they get the item. */
    private void giveBackOwed(Player player) {
        if (!player.getPersistentDataContainer().has(OWED)) return;
        player.getPersistentDataContainer().remove(OWED);
        SafeFall.start(this.scheduler, player);
        Location location = player.getLocation();
        player.getInventory()
                .addItem(this.items.create(ShipKind.UFO))
                .values()
                .forEach(rest -> location.getWorld().dropItemNaturally(location, rest));
    }
}
