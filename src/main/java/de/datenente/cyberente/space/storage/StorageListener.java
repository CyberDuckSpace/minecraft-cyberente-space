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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.messages.Messages;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

/** The chests and ender chests of the stations open the storage. While it is off, they are what they look like. */
final class StorageListener implements Listener {

    private final Messages messages;
    private final StationBases bases;
    private final StorageMenu menu;
    private final StorageDesk desk;
    private final BooleanSupplier enabled;

    StorageListener(
            Messages messages, StationBases bases, StorageMenu menu, StorageDesk desk, BooleanSupplier enabled) {
        this.messages = messages;
        this.bases = bases;
        this.menu = menu;
        this.desk = desk;
        this.enabled = enabled;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK || !this.enabled.getAsBoolean()) return;
        boolean isEnderChest = block.getType() == Material.ENDER_CHEST;
        if (!isEnderChest && block.getType() != Material.CHEST) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.SPECTATOR || wantsToPlace(player)) return;
        Optional<StationBase> base = this.bases.at(block);
        if (base.isEmpty()) return;
        boolean isStorage = isEnderChest ? this.bases.isInStation(block) : this.bases.isStorageChest(block);
        if (!isStorage) return;
        boolean isMainHand = event.getHand() == EquipmentSlot.HAND;
        if (!isEnderChest && hasContent(block)) {
            if (isMainHand) player.sendActionBar(this.messages.text("storage.old-content"));
            return;
        }
        event.setCancelled(true);
        if (!isMainHand) return;
        Location place = block.getLocation().toCenterLocation();
        if (isEnderChest) this.menu.openAll(player, place);
        else this.menu.open(player, base.get(), place);
    }

    /** Sneaking with something in a hand uses that and not the block. */
    private static boolean wantsToPlace(Player player) {
        PlayerInventory items = player.getInventory();
        return player.isSneaking()
                && !(items.getItemInMainHand().isEmpty()
                        && items.getItemInOffHand().isEmpty());
    }

    /** Items from before the storage, or loot nobody has seen yet: until they are taken it is a chest. */
    private static boolean hasContent(Block block) {
        return block.getState(false) instanceof Chest chest
                && (chest.hasLootTable() || !chest.getInventory().isEmpty());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getInventory().getHolder(false) instanceof StorageView view) {
            this.desk.closed(player, view, event.getReason());
            ChestSound.at(view.place()).close(player);
        }
    }
}
