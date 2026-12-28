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
package de.datenente.cyberente.space.suit.backpack;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.storage.StoredItems;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Opens the backpack a player wears. The items are saved in the suit; whatever the player moves gets there in the same
 * tick, before the game saves or drops anything. If the suit goes away while its backpack is open, the window closes: the
 * items are where the suit is. All on the player's thread.
 */
public final class Backpacks {

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Map<UUID, BackpackView> open = new ConcurrentHashMap<>();

    public Backpacks(Logger logger, TaskScheduler scheduler, Messages messages, BooleanSupplier enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.enabled = enabled;
    }

    // region Opening
    /** Whether the player wears a suit with a backpack. */
    public static boolean isWornBy(Player player) {
        return level(player.getInventory().getChestplate()) > 0;
    }

    private static int level(@Nullable ItemStack suit) {
        return SuitItems.modulesOf(suit).level(SuitModule.BACKPACK);
    }

    boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    public void open(Player player) {
        if (!this.enabled.getAsBoolean() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!isWornBy(player)) {
            this.messages.send(player, "suit.backpack.none");
            return;
        }
        // One that is open already brings back its last change first
        if (this.open.containsKey(player.getUniqueId())) player.closeInventory();
        BackpackView view = view(player);
        if (view == null) return;
        if (player.openInventory(view.getInventory()) == null) return;
        this.open.put(player.getUniqueId(), view);
        player.playSound(player.getLocation(), Sound.ITEM_BUNDLE_INSERT, 1f, 0.8f);
        this.scheduler.runOnTimer(
                player,
                task -> {
                    if (this.open.get(player.getUniqueId()) != view) task.cancel();
                    else watch(player, view);
                },
                null,
                1L,
                1L);
    }

    /** @return {@code null} if the items cannot be read: they stay in the suit as they are */
    private @Nullable BackpackView view(Player player) {
        ItemStack suit = player.getInventory().getChestplate();
        byte[] saved = BackpackContents.saved(suit);
        try {
            @Nullable ItemStack[] items = StoredItems.read(saved, 0);
            // More than its level has room for should not happen, but nothing may get lost
            int rows = Math.max(level(suit), Math.ceilDiv(items.length, BackpackContents.ROW));
            return new BackpackView(
                    items, saved, BackpackContents.slots(rows), this.messages.text("suit.backpack.title"));
        } catch (StoredItems.UnreadableException | IllegalArgumentException problem) {
            this.logger.log(Level.SEVERE, "Cannot read the backpack of " + player.getName(), problem);
            this.messages.send(player, "suit.backpack.broken");
            return null;
        }
    }
    // endregion

    // region Watching
    private void watch(Player player, BackpackView view) {
        if (!view.isShownTo(player)) {
            closed(player, view);
            return;
        }
        if (!sync(player, view, item -> giveBack(player, item)) || !this.enabled.getAsBoolean())
            player.closeInventory();
    }

    /** Whether the player still wears what the window shows. Asked before every click. */
    boolean isCurrent(Player player, BackpackView view) {
        return this.enabled.getAsBoolean()
                && this.open.get(player.getUniqueId()) == view
                && view.belongsTo(player.getInventory().getChestplate());
    }

    /**
     * Brings what has changed into the suit.
     *
     * @param rejected gets what may not be in it
     * @return false if the suit is gone
     */
    private boolean sync(Player player, BackpackView view, Consumer<ItemStack> rejected) {
        @Nullable ItemStack[] now = view.copy();
        ItemStack suit = player.getInventory().getChestplate();
        if (!view.belongsTo(suit)) {
            undo(player, view, now);
            return false;
        }
        if (Arrays.equals(now, view.contents())) return true;
        List<ItemStack> evicted =
                BackpackContents.evict(now, view.contents(), BackpackContents::isAllowed, BackpackContents::size);
        byte[] bytes = BackpackContents.write(now);
        BackpackContents.save(suit, bytes);
        view.saved(now, bytes);
        if (!evicted.isEmpty()) {
            view.getInventory().setContents(now);
            evicted.forEach(rejected);
            this.messages.send(player, "suit.backpack.rejected");
        }
        return true;
    }

    /** The suit was taken away in the very tick in which the player moved something: that step never happened. */
    private void undo(Player player, BackpackView view, @Nullable ItemStack[] now) {
        List<ItemStack> putIn = BackpackContents.added(view.contents(), now);
        List<ItemStack> takenOut = BackpackContents.added(now, view.contents());
        view.saved(new ItemStack[now.length], null);
        view.getInventory().clear();
        putIn.forEach(item -> giveBack(player, item));
        for (ItemStack item : takenOut) {
            if (item.isSimilar(player.getItemOnCursor())) player.setItemOnCursor(null);
            else player.getInventory().removeItemAnySlot(item);
        }
    }

    private static void giveBack(Player player, ItemStack item) {
        for (ItemStack rest : player.getInventory().addItem(item).values()) {
            if (player.getItemOnCursor().isEmpty()) player.setItemOnCursor(rest);
            else player.getWorld().dropItem(player.getLocation(), rest);
        }
    }
    // endregion

    // region Closing
    /** The window closes, for whatever reason. */
    void closed(Player player, BackpackView view) {
        if (!this.open.remove(player.getUniqueId(), view)) return;
        sync(player, view, item -> giveBack(player, item));
        // Now and not after the event: so it is saved together with the rest
        ItemStack held = StoredItems.orNull(player.getItemOnCursor());
        if (held == null) return;
        player.setItemOnCursor(null);
        player.getInventory()
                .addItem(held)
                .values()
                .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
    }

    /**
     * The player dies with an open backpack: the last change goes into the suit before it drops.
     *
     * @param drops what the player leaves behind; {@code null} if they keep it
     */
    void died(Player player, @Nullable List<ItemStack> drops) {
        BackpackView view = this.open.remove(player.getUniqueId());
        if (view == null) return;
        Consumer<ItemStack> keep = drops == null ? item -> giveBack(player, item) : drops::add;
        ItemStack worn = player.getInventory().getChestplate();
        ItemStack before = worn == null ? null : worn.clone();
        sync(player, view, keep);
        ItemStack held = StoredItems.orNull(player.getItemOnCursor());
        player.setItemOnCursor(null);
        if (held != null) keep.accept(held);
        if (drops == null || before == null) return;
        ItemStack now = player.getInventory().getChestplate().clone();
        drops.replaceAll(item -> before.equals(item) ? now : item);
    }

    /** They were switched off. */
    public void closeAll() {
        this.open.keySet().stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .forEach(player -> this.scheduler.runOn(player, player::closeInventory, null));
    }

    /** The server stops: players are saved after the plugins are disabled, and events no longer arrive here. */
    public void shutdown() {
        this.open.forEach((uuid, view) -> {
            Player player = Bukkit.getPlayer(uuid);
            // Else the suit has what it had a tick ago
            if (player == null || !Bukkit.isOwnedByCurrentRegion(player)) return;
            closed(player, view);
            player.closeInventory();
        });
    }
    // endregion
}
