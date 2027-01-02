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
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

/** Finds the clicks on the chests that open something of ours, see {@link StorageChests}. All others stay ordinary chests. */
public final class ChestClicks {

    /** Whoever is further away from the chest cannot reach into it. */
    private static final double REACH = 8;

    private final Messages messages;
    private final StationBases bases;
    private final StorageChests chests;

    public ChestClicks(Messages messages, StationBases bases) {
        this.messages = messages;
        this.bases = bases;
        this.chests = new StorageChests(bases);
    }

    /** @param place the middle of the chest */
    public record Click(Player player, StationBase base, Location place) {}

    /** Whether the player can still use this chest. On the player's thread. */
    public static boolean canReach(Player player, Location place) {
        Location here = player.getLocation();
        return !player.isDead()
                && here.getWorld().equals(place.getWorld())
                && here.distanceSquared(place) <= REACH * REACH;
    }

    /**
     * A click that opens something of ours, the block itself stays closed then.
     *
     * @param oldContent what the player is told if something from before is in the chest: until it is empty it is a chest
     */
    public Optional<Click> on(PlayerInteractEvent event, Material chest, String oldContent) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK || block.getType() != chest) {
            return Optional.empty();
        }
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.SPECTATOR || wantsToPlace(player)) return Optional.empty();
        Optional<StationBase> base = baseOf(block);
        if (base.isEmpty()) return Optional.empty();
        boolean isMainHand = event.getHand() == EquipmentSlot.HAND;
        if (hasContent(block)) {
            if (isMainHand) player.sendActionBar(this.messages.text(oldContent));
            return Optional.empty();
        }
        event.setCancelled(true);
        if (!isMainHand) return Optional.empty();
        return Optional.of(new Click(player, base.get(), block.getLocation().toCenterLocation()));
    }

    /** The chest for all belongs to the station that was built with it. */
    private Optional<StationBase> baseOf(Block block) {
        if (block.getType() != Material.TRAPPED_CHEST) return this.chests.baseOf(block);
        return this.bases.at(block).filter(found -> this.bases.isStorageChest(block));
    }

    /** Sneaking with something in a hand uses that and not the block. */
    private static boolean wantsToPlace(Player player) {
        PlayerInventory items = player.getInventory();
        return player.isSneaking()
                && !(items.getItemInMainHand().isEmpty()
                        && items.getItemInOffHand().isEmpty());
    }

    /** Items from before the storage, or loot nobody has seen yet. */
    private static boolean hasContent(Block block) {
        return block.getState(false) instanceof Chest chest
                && (chest.hasLootTable() || !chest.getInventory().isEmpty());
    }
}
