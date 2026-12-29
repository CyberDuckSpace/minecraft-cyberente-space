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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.FreightModule;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Cargo boxes as items: a click on the ground puts one down, also an old loading crate. */
final class BoxListener implements Listener {

    private static final double MIDDLE = 0.5;
    private static final float QUARTER = 90;

    private final Messages messages;
    private final HeavyObjects heavy;
    private final StationBases bases;
    private final BoxTrades trades;
    private final Function<Player, PlayerBoxTrader> traders;
    private final BooleanSupplier enabled;

    BoxListener(
            Messages messages,
            HeavyObjects heavy,
            StationBases bases,
            BoxTrades trades,
            Function<Player, PlayerBoxTrader> traders,
            BooleanSupplier enabled) {
        this.messages = messages;
        this.heavy = heavy;
        this.bases = bases;
        this.trades = trades;
        this.traders = traders;
        this.enabled = enabled;
    }

    // region Placing
    private Optional<BoxSize> size(ItemStack item) {
        // Bought before there were boxes
        if (this.enabled.getAsBoolean() && FreightModule.isCrate(item)) return Optional.of(BoxSize.LARGE);
        return BoxItem.size(item);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        Block block = event.getClickedBlock();
        EquipmentSlot hand = event.getHand();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || item == null || block == null || hand == null) return;
        BoxSize size = size(item).orElse(null);
        Player player = event.getPlayer();
        if (size == null || player.getGameMode() == GameMode.SPECTATOR) return;
        if (block.getType().isInteractable() && !player.isSneaking()) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setCancelled(true);
        place(player, hand, size, place(player, block.getRelative(event.getBlockFace())));
    }

    private static Location place(Player player, Block block) {
        Location place = block.getLocation().add(MIDDLE, 0, MIDDLE);
        place.setYaw(Math.round(player.getYaw() / QUARTER) * QUARTER);
        return place;
    }

    private void place(Player player, EquipmentSlot hand, BoxSize size, Location place) {
        PlayerBoxTrader trader = this.traders.apply(player);
        String problem = problem(size, place);
        if (problem == null && this.trades.goOn(trader)) problem = "cargo.busy";
        if (problem != null) {
            this.messages.send(player, problem);
            return;
        }
        // Also in creative mode: the box comes back as an item
        ItemStack item = player.getInventory().getItem(hand);
        player.getInventory().setItem(hand, item.asQuantity(item.getAmount() - 1));
        this.trades.start(trader, BoxTrade.placing(trader.group(), size, BoxPlace.of(place)));
    }

    /** @return the key of the message that says why not, null if it may stand there */
    private @Nullable String problem(BoxSize size, Location place) {
        if (!this.enabled.getAsBoolean()) return "auction.disabled";
        if (this.bases.of(place.getWorld()).isEmpty()) return "cargo.wrong-world";
        return this.heavy.hasRoom(place, BoxYard.kind(size)) ? null : "cargo.no-room";
    }
    // endregion

    // region Open trades
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.trades.goOn(this.traders.apply(event.getPlayer()));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        this.trades.goOn(this.traders.apply(event.getPlayer()));
    }
    // endregion

    // region It is paper
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (holdsBox(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (!(event.getBlock().getState(false) instanceof Container crafter)) return;
        if (holdsBox(crafter.getInventory().getContents())) event.setCancelled(true);
    }

    private static boolean holdsBox(ItemStack[] items) {
        return Arrays.stream(items).anyMatch(item -> BoxItem.size(item).isPresent());
    }
    // endregion
}
