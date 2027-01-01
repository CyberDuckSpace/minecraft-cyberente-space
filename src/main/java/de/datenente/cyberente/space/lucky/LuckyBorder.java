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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.modes.PlayMode;
import de.datenente.cyberente.space.snacks.SnackRecipes;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityPortalEnterEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the items in the world of the islands and the coins out of it: no ender chest, no portal, none of the vehicles and
 * boxes that carry something into another world, no payments. Shops, auction house and races ask {@link PlayMode#hasTrade}
 * themselves. All of this also holds while the islands are switched off.
 */
final class LuckyBorder implements Listener {

    /** Of Core, CyberEnte and this plugin. */
    private static final String OWN_NAMESPACE = "cyberente";

    private static final String ANY = "";

    /** Commands of Core that move coins, with the words after them that do. */
    private static final Map<String, Set<String>> PAYMENTS = Map.of(
            "pay", Set.of(ANY),
            "bank", Set.of(ANY),
            "coins", Set.of("pay", "withdraw"),
            "money", Set.of("pay", "withdraw"));

    private final Messages messages;

    LuckyBorder(Messages messages) {
        this.messages = messages;
    }

    private static boolean isClosed(Player player) {
        return !PlayMode.of(player).hasTrade();
    }

    private void tell(Player player, String key) {
        player.sendActionBar(this.messages.text(key));
    }

    // region Ways out
    /** The own ender chest is the same in all worlds. */
    @EventHandler(ignoreCancelled = true)
    public void onEnderChest(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player) || !isClosed(player)) return;
        if (!event.getInventory().equals(player.getEnderChest())) return;
        event.setCancelled(true);
        tell(player, "lucky.no-ender-chest");
    }

    /**
     * What is on the cursor or in the crafting grid and has no room in the inventory falls down here and not in the other
     * world. Folia has no such event, there {@link LuckyJourney} does it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLeave(PlayerTeleportEvent event) {
        if (PlayMode.of(event.getFrom().getWorld()).hasTrade()) return;
        if (!event.getFrom().getWorld().equals(event.getTo().getWorld()))
            event.getPlayer().closeInventory();
    }

    /** Called every tick for players, items and mobs inside one. */
    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEnterEvent event) {
        if (!PlayMode.of(event.getEntity().getWorld()).hasTrade()) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortalCreate(PortalCreateEvent event) {
        if (!PlayMode.of(event.getWorld()).hasTrade()) event.setCancelled(true);
    }
    // endregion

    // region Things of this plugin
    /** Vehicles, boxes and devices, if an admin has brought some: they belong to space. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !isClosed(event.getPlayer()) || !isOwnDevice(item)) return;
        event.setCancelled(true);
        event.setUseItemInHand(Result.DENY);
        tell(event.getPlayer(), "lucky.no-space-item");
    }

    private static boolean isOwnDevice(ItemStack item) {
        return item.getPersistentDataContainer().getKeys().stream()
                .anyMatch(key -> key.getNamespace().startsWith(OWN_NAMESPACE));
    }

    /** Bread and cola are only food. */
    static boolean isOwnDevice(@Nullable Recipe recipe) {
        if (!(recipe instanceof Keyed keyed)) return false;
        NamespacedKey key = keyed.getKey();
        return key.getNamespace().startsWith(OWN_NAMESPACE) && !SnackRecipes.isSnack(key);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player) || !isClosed(player)) return;
        if (isOwnDevice(event.getRecipe())) event.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !isClosed(player)) return;
        if (isOwnDevice(event.getRecipe())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (PlayMode.of(event.getBlock().getWorld()).hasTrade()) return;
        if (isOwnDevice(event.getRecipe())) event.setCancelled(true);
    }
    // endregion

    // region Coins
    /** Core has one purse for all modes and nothing to ask before it pays. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!isClosed(event.getPlayer()) || !isPayment(event.getMessage())) return;
        event.setCancelled(true);
        this.messages.send(event.getPlayer(), "lucky.no-trade");
    }

    /** @param line as the player has typed it, with or without the name of the plugin */
    static boolean isPayment(String line) {
        List<String> words =
                Arrays.asList(line.substring(1).toLowerCase(Locale.ROOT).trim().split("\\s+"));
        String command = words.getFirst();
        Set<String> parts = PAYMENTS.get(command.substring(command.indexOf(':') + 1));
        return parts != null && (parts.contains(ANY) || words.size() > 1 && parts.contains(words.get(1)));
    }
    // endregion
}
