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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.charging.EnergyCell;
import de.datenente.cyberente.space.guards.Intruders;
import de.datenente.cyberente.space.moon.laser.LaserHead;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** Gives a laser its owner, and everybody only so many of them. */
final class DefenseListener implements Listener {

    private final Messages messages;
    private final LaserItem item;
    private final LaserOwners owners;
    private final LaserBattery battery;
    private final BooleanSupplier enabled;
    private final Supplier<Set<String>> usualTargets;
    private final int perPlayer;

    /** @param perPlayer lasers on this server */
    DefenseListener(
            Messages messages,
            LaserItem item,
            LaserOwners owners,
            LaserBattery battery,
            BooleanSupplier enabled,
            Supplier<Set<String>> usualTargets,
            int perPlayer) {
        this.messages = messages;
        this.item = item;
        this.owners = owners;
        this.battery = battery;
        this.enabled = enabled;
        this.usualTargets = usualTargets;
        this.perPlayer = perPlayer;
    }

    // region Placing and breaking
    /** After those who protect places. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void beforePlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!this.enabled.getAsBoolean() || !this.item.isLaser(event.getItemInHand())) return;
        if (this.owners.count(player.getUniqueId()) < this.perPlayer) return;
        event.setCancelled(true);
        this.messages.send(player, "defense.too-many", this.perPlayer);
    }

    /** After the one that makes the block a laser. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack held = event.getItemInHand();
        if (!this.enabled.getAsBoolean() || !this.item.isLaser(held)) return;
        Player player = event.getPlayer();
        Block block = event.getBlockPlaced();
        new LaserData(player.getUniqueId(), this.usualTargets.get(), LaserData.shotsOf(held)).save(block);
        this.owners.add(block, player.getUniqueId());
        this.messages.send(player, "defense.placed");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        this.owners.remove(event.getBlock());
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        if (!event.isNewChunk()) this.owners.check(chunk);
    }
    // endregion

    // region Charging
    /** With a cell in the hand, before it charges what the player has with them. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCell(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        EquipmentSlot hand = event.getHand();
        if (block == null || hand == null || !event.getAction().isRightClick() || !EnergyCell.is(event.getItem())) {
            return;
        }
        if (!this.enabled.getAsBoolean() || !this.battery.isOn()) return;
        if (LaserData.of(block).isEmpty()) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemStack cell = player.getInventory().getItem(hand);
        if (player.hasCooldown(cell)) return;
        // Also stops the one that charges the devices of the player
        player.setCooldown(cell, EnergyCell.PAUSE_TICKS);
        if (charge(player, block)) return;
        player.sendActionBar(this.messages.text("battery.cell.not-needed"));
    }

    /** Takes a cell from the player. @return false if it is full or there is no cell */
    boolean charge(Player player, Block block) {
        LaserData laser = LaserData.of(block).filter(data -> data.shots() > 0).orElse(null);
        if (laser == null) return false;
        boolean isFree = player.getGameMode() == GameMode.CREATIVE;
        if (!isFree && !takeCell(player.getInventory())) {
            this.messages.send(player, "defense.no-cell");
            return false;
        }
        LaserData better = this.battery.charged(laser);
        better.save(block);
        player.sendActionBar(this.messages.text(
                "battery.cell.used", this.messages.text("laser.item.name"), this.battery.percent(better)));
        block.getWorld()
                .playSound(block.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.5f, 1.8f);
        return true;
    }

    private static boolean takeCell(PlayerInventory inventory) {
        Optional<ItemStack> cell =
                Arrays.stream(inventory.getContents()).filter(EnergyCell::is).findFirst();
        cell.ifPresent(ItemStack::subtract);
        return cell.isPresent();
    }
    // endregion

    /** Nobody earns anything while a laser works for them. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        Entity killer = event.getDamageSource().getCausingEntity();
        if (killer == null || event.getEntity() instanceof Player || !LaserHead.isBody(killer)) return;
        Intruders.leaveNothing(event);
    }
}
