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
package de.datenente.cyberente.space.modes;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.snacks.SnackRecipes;
import de.datenente.cyberente.space.worlds.WorldChangedEvent;
import java.util.List;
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
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.potion.PotionEffect;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the things of Space out of all minigames and their items in: no portal, and none of the vehicles and boxes that carry
 * something into another world. Inventory, ender chest and purse are separated by Core; shops, auction house and races ask
 * {@link SpaceMode#hasTrade} themselves. All of this also holds while a minigame is switched off.
 */
public final class MinigameBorder implements Listener {

    /** Of Core, CyberEnte and this plugin. */
    private static final String OWN_NAMESPACE = "cyberente";

    /** Money of Core, which knows which item is from where. */
    private static final NamespacedKey COIN = new NamespacedKey(OWN_NAMESPACE, "space_coin");

    private final Messages messages;
    private final SpaceMode space;

    public MinigameBorder(Messages messages, SpaceMode space) {
        this.messages = messages;
        this.space = space;
    }

    private boolean isClosed(Player player) {
        return this.space.isInMinigame(player);
    }

    private void tell(Player player, String key) {
        player.sendActionBar(this.messages.text(key));
    }

    // region Ways out
    /**
     * What is on the cursor or in the crafting grid and has no room in the inventory falls down here and not in the other
     * world. Folia has no such event, there {@link MinigameJourney} does it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLeave(PlayerTeleportEvent event) {
        if (this.space.hasTrade(event.getFrom().getWorld())) return;
        if (!event.getFrom().getWorld().equals(event.getTo().getWorld()))
            event.getPlayer().closeInventory();
    }

    /** Called every tick for players, items and mobs inside one. */
    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEnterEvent event) {
        if (this.space.hasTrade(event.getEntity().getWorld())) return;
        event.setCancelled(true);
        if (event.getEntity() instanceof Player player) tell(player, "mode.no-portal");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortalCreate(PortalCreateEvent event) {
        if (!this.space.hasTrade(event.getWorld())) event.setCancelled(true);
    }
    // endregion

    /** No effect of a minigame goes along into another world. */
    @EventHandler
    public void onChangedWorld(WorldChangedEvent event) {
        Player player = event.getPlayer();
        if (this.space.hasTrade(event.getFrom()) || this.space.isSameMode(event.getFrom(), player.getWorld())) return;
        List.copyOf(player.getActivePotionEffects()).stream()
                .filter(effect -> !effect.isInfinite())
                .map(PotionEffect::getType)
                .forEach(player::removePotionEffect);
    }

    // region Things of this plugin
    /** Vehicles, boxes and devices, if an admin has brought some: they belong to space. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !isClosed(event.getPlayer()) || !isOwnDevice(item)) return;
        event.setCancelled(true);
        event.setUseItemInHand(Result.DENY);
        tell(event.getPlayer(), "mode.no-space-item");
    }

    private static boolean isOwnDevice(ItemStack item) {
        return item.getPersistentDataContainer().getKeys().stream()
                .anyMatch(key -> key.getNamespace().startsWith(OWN_NAMESPACE) && !key.equals(COIN));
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
        if (this.space.hasTrade(event.getBlock().getWorld())) return;
        if (isOwnDevice(event.getRecipe())) event.setCancelled(true);
    }
    // endregion
}
