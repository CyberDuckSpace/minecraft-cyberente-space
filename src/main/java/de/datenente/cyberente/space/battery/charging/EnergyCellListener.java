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
package de.datenente.cyberente.space.battery.charging;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.gear.Devices;
import de.datenente.cyberente.space.battery.gear.Devices.Carried;
import de.datenente.cyberente.space.battery.gear.Repairs;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A right click with an energy cell charges the emptiest device somebody has with them. On Bedrock a right click into the air
 * does not arrive: there a tap does it.
 */
public final class EnergyCellListener implements Listener {

    private final Devices devices;
    private final ChargeLook look;
    private final Messages messages;
    private final BedrockPlayers bedrockPlayers;
    private final BooleanSupplier enabled;
    private final int percent;

    /** @param percent of a battery that one cell charges */
    public EnergyCellListener(
            Devices devices,
            ChargeLook look,
            Messages messages,
            BedrockPlayers bedrockPlayers,
            BooleanSupplier enabled,
            int percent) {
        this.devices = devices;
        this.look = look;
        this.messages = messages;
        this.bedrockPlayers = bedrockPlayers;
        this.enabled = enabled;
        this.percent = percent;
    }

    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        if (hand == null || !EnergyCell.is(event.getItem())) return;
        Player player = event.getPlayer();
        if (event.getAction().isLeftClick()
                ? !this.bedrockPlayers.isBedrock(player)
                : !event.getAction().isRightClick()) {
            return;
        }
        // Doors and chests open as with any other item
        Block block = event.getClickedBlock();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) return;
        use(player, hand);
    }

    private void use(Player player, EquipmentSlot hand) {
        ItemStack cell = player.getInventory().getItem(hand);
        if (player.hasCooldown(cell)) return;
        player.setCooldown(cell, EnergyCell.PAUSE_TICKS);
        if (!this.enabled.getAsBoolean()) {
            player.sendActionBar(this.messages.text("battery.off"));
            return;
        }
        Carried emptiest = this.devices.carriedBy(player).stream()
                .filter(device -> charge(device).used() > 0)
                .max(Comparator.comparingInt(device -> charge(device).used()))
                .orElse(null);
        if (emptiest == null) {
            player.sendActionBar(this.messages.text("battery.cell.not-needed"));
            return;
        }
        Charge better = charge(emptiest).drainedBy(-this.percent);
        better.save(emptiest.item(), emptiest.kind());
        this.look.show(emptiest.item(), emptiest.kind(), better);
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().setItem(hand, cell.subtract());
        player.sendActionBar(this.messages.text(
                "battery.cell.used", this.messages.text(emptiest.kind().nameKey()), better.left()));
        player.getWorld()
                .playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.5f, 1.8f);
    }

    private static Charge charge(Carried device) {
        return Charge.of(device.item(), device.kind());
    }

    // region Crafting
    /** The game has recipes for what cells and paid repairs are made of. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (isIn(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter
                && isIn(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    private static boolean isIn(@Nullable ItemStack[] grid) {
        return Arrays.stream(grid)
                .anyMatch(item -> EnergyCell.is(item) || Repairs.paid(item).isPresent());
    }
    // endregion
}
