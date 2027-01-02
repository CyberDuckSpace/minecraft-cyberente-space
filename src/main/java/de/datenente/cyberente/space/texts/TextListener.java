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
package de.datenente.cyberente.space.texts;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Putting a floating text up, and clicks on it. */
final class TextListener implements Listener {

    /** Above the floor of its block. */
    private static final double UP = 0.3;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TextMenu menu;
    private final Predicate<Player> bedrock;
    private final BooleanSupplier enabled;

    /** @param bedrock a tap on a phone is an attack */
    TextListener(
            TaskScheduler scheduler,
            Messages messages,
            TextMenu menu,
            Predicate<Player> bedrock,
            BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.menu = menu;
        this.bedrock = bedrock;
        this.enabled = enabled;
    }

    // region Putting up
    /** After everybody who protects the place. No sign is placed in any case. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!TextItem.is(event.getItemInHand())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!event.canBuild()) return;
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(player, "floating-text.disabled");
            return;
        }
        if (FloatingTexts.isFull(event.getBlock().getChunk())) {
            this.messages.send(player, "floating-text.chunk-full", FloatingTexts.MAX_PER_CHUNK);
            return;
        }
        Location place = event.getBlock().getLocation().add(0.5, UP, 0.5);
        EquipmentSlot hand = event.getHand();
        // The server gives the item of a cancelled block back after the event
        BlockFace wall = wall(event);
        this.scheduler.runOnLater(player, () -> put(player, hand, place, wall), null, 1);
    }

    /** The side of a block that was clicked, if a sign would hang there; on a floor and everywhere else the text floats. */
    private static @Nullable BlockFace wall(BlockPlaceEvent event) {
        if (!(event.getBlockPlaced().getBlockData() instanceof WallSign sign)) return null;
        Block front = event.getBlockAgainst().getRelative(sign.getFacing());
        return front.equals(event.getBlockPlaced()) ? sign.getFacing() : null;
    }

    private void put(Player player, EquipmentSlot hand, Location place, @Nullable BlockFace wall) {
        ItemStack item = player.getInventory().getItem(hand);
        if (!TextItem.is(item)) return;
        if (player.getGameMode() != GameMode.CREATIVE) {
            item.setAmount(item.getAmount() - 1);
            player.getInventory().setItem(hand, item);
        }
        TextData data = new TextData(
                player.getUniqueId(),
                player.getName(),
                this.messages.raw("floating-text.first"),
                TextColor.WHITE,
                TextSize.MEDIUM,
                wall);
        this.scheduler.runAt(place, () -> {
            Interaction target = FloatingTexts.put(place, data);
            this.scheduler.runOn(player, () -> this.menu.edit(player, target, data), null);
        });
    }
    // endregion

    // region Clicks
    @EventHandler(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEntityEvent event) {
        if (event.getHand() == EquipmentSlot.HAND && open(event.getPlayer(), event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    /** Paper fires it already cancelled for entities nobody can hurt. */
    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        if (this.bedrock.test(event.getPlayer()) && open(event.getPlayer(), event.getAttacked())) {
            event.setCancelled(true);
        }
    }

    private boolean open(Player player, Entity clicked) {
        if (!(clicked instanceof Interaction target) || !this.enabled.getAsBoolean()) return false;
        TextData data = TextData.read(target).orElse(null);
        if (data == null || player.getGameMode() == GameMode.SPECTATOR) return false;
        if (TextMenu.mayChange(player, data)) this.menu.open(player, target, data);
        return true;
    }
    // endregion
}
