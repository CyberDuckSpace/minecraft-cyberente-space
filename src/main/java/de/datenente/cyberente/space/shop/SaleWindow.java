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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.menu.SlotPicture;
import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * The window in which a player puts what he wants to sell: a tray with his real items, below it a button. What is bought
 * has its price as a label. Only what lies in the window has one: it is taken off before anything moves, see {@link
 * #takeLabelsOff}. On the player's thread.
 */
final class SaleWindow implements InventoryHolder {

    private static final int ROW = 9;

    /** The slots for items, from 0. */
    static final int TRAY = 4 * ROW;

    static final int BUTTON = TRAY + ROW / 2;

    private static final int SIZE = TRAY + ROW;
    private static final int INFO = SIZE - 1;

    /** The button for the {@link PurchaseList}. */
    static final int LIST = TRAY;

    /** Number of the goods the labelled item is. */
    private static final NamespacedKey LABEL = SpaceKeys.of("sell_label");

    /** Of what belongs to the window. No item of a player is the same, so nothing is put on top of it. */
    private static final NamespacedKey FURNITURE = SpaceKeys.of("sell_furniture");

    private final Messages messages;
    private final Counter counter;
    private final String group;
    private final List<Goods> goods;
    private final long limit;
    private final Inventory inventory;

    private LocalDate day;
    private long earned;

    /** What lies in it and on the cursor, as saved on the player. */
    private List<ItemStack> saved = List.of();

    private boolean isLabelled;

    /**
     * @param group of worlds the items are from, see {@link Seller#group}
     * @param goods what is bought here
     * @param limit of a day
     * @param earned on that day until now
     */
    SaleWindow(
            Messages messages,
            Counter counter,
            String group,
            List<Goods> goods,
            long limit,
            LocalDate day,
            long earned) {
        this.messages = messages;
        this.counter = counter;
        this.group = group;
        this.goods = goods;
        this.limit = limit;
        this.day = day;
        this.earned = earned;
        this.inventory = OwnWindow.create(this, SIZE, messages.text("sell.window.title"));
        for (int slot = TRAY; slot < INFO; slot++) this.inventory.setItem(slot, filler());
        this.inventory.setItem(LIST, listButton());
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    Counter counter() {
        return this.counter;
    }

    String group() {
        return this.group;
    }

    /** Whether a slot of the window holds an item of the player. */
    static boolean isTray(int slot) {
        return slot < TRAY;
    }

    static boolean isInWindow(int slot) {
        return slot >= 0 && slot < SIZE;
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    // region Money
    void setEarned(LocalDate day, long earned) {
        if (day.isBefore(this.day)) return;
        this.day = day;
        this.earned = earned;
        this.isLabelled = false;
    }

    /** What the player may still earn. After midnight the database knows better, so it is only a guess then. */
    long left(LocalDate today) {
        return today.equals(this.day) ? Math.max(0, this.limit - this.earned) : this.limit;
    }

    Quote quote(LocalDate today) {
        return Quote.of(tray(), this.goods, left(today));
    }
    // endregion

    // region Tray
    /** The slots without labels and pictures. */
    @Nullable ItemStack[] tray() {
        ItemStack[] tray = new ItemStack[TRAY];
        for (int slot = 0; slot < TRAY; slot++) {
            ItemStack item = this.inventory.getItem(slot);
            if (item == null || item.isEmpty() || SlotPictures.isPicture(item)) continue;
            tray[slot] = withoutLabel(item);
        }
        return tray;
    }

    /** Only the slots that are different, so the pictures stay. */
    void setTray(@Nullable ItemStack[] tray) {
        ItemStack[] before = tray();
        for (int slot = 0; slot < TRAY; slot++) {
            if (!Objects.equals(before[slot], tray[slot])) this.inventory.setItem(slot, tray[slot]);
        }
        this.isLabelled = false;
    }

    /** Everything of the player that is not in his inventory: the tray and what he holds with the mouse. */
    private List<ItemStack> items(Player player) {
        return Stream.concat(Arrays.stream(tray()), Stream.of(withoutLabel(player.getItemOnCursor())))
                .filter(item -> item != null && !item.isEmpty())
                .map(ItemStack::clone)
                .toList();
    }

    /** Saves on the player what has changed since the last time. */
    void save(Player player, PlayerSeller seller) {
        List<ItemStack> now = items(player);
        if (now.equals(this.saved)) return;
        seller.setTray(this.group, now);
        this.saved = now;
        this.isLabelled = false;
    }

    /**
     * Empties the window for good; what was in it and at the mouse waits for the player. First it is saved and then taken
     * away: whatever fails, Minecraft finds nothing at the mouse that it would put into the inventory as well.
     */
    void handOver(Player player, PlayerSeller seller) {
        save(player, seller);
        empty(player);
        seller.keepTray();
    }

    /** The same for a player who is here: nothing waits, the items are only in the answer. */
    List<ItemStack> takeAll(Player player, PlayerSeller seller) {
        List<ItemStack> items = items(player);
        empty(player);
        seller.setTray(this.group, List.of());
        return items;
    }

    private void empty(Player player) {
        player.setItemOnCursor(null);
        for (int slot = 0; slot < SIZE; slot++) this.inventory.setItem(slot, null);
        this.saved = List.of();
    }
    // endregion

    // region Labels
    /** Before anything moves: with a label an item would be another one than those in the inventory. */
    void takeLabelsOff() {
        takeLabelsOff(this.inventory);
        this.isLabelled = false;
    }

    /** Also for the inventory of the player, in case another plugin has moved something. */
    void takeLabelsOff(Inventory from) {
        for (int slot = 0; slot < from.getSize(); slot++) {
            ItemStack item = from.getItem(slot);
            if (item != null && isLabelled(item)) from.setItem(slot, withoutLabel(item));
        }
    }

    private static boolean isLabelled(ItemStack item) {
        return item.getPersistentDataContainer().has(LABEL);
    }

    private ItemStack withoutLabel(ItemStack item) {
        if (item.isEmpty()) return item;
        Integer number = item.getPersistentDataContainer().get(LABEL, PersistentDataType.INTEGER);
        // Only what is the same as the goods gets a label, so this is the item it was
        return number == null ? item : this.goods.get(number).item().asQuantity(item.getAmount());
    }

    /** Puts the labels on and the sum on the button, if they are not there yet. */
    void label(LocalDate today, Component price) {
        if (this.isLabelled) return;
        this.isLabelled = true;
        for (int slot = 0; slot < TRAY; slot++) {
            ItemStack item = this.inventory.getItem(slot);
            if (item == null || item.isEmpty() || SlotPictures.isPicture(item) || isLabelled(item)) continue;
            for (int number = 0; number < this.goods.size(); number++) {
                if (!this.goods.get(number).isSame(item)) continue;
                this.inventory.setItem(slot, labelled(item, number));
                break;
            }
        }
        this.inventory.setItem(BUTTON, button(quote(today), left(today), price));
    }

    private ItemStack labelled(ItemStack item, int number) {
        ItemStack labelled = item.clone();
        List<Component> lore = new ArrayList<>(Objects.requireNonNullElse(item.lore(), List.of()));
        lore.add(plain(price(this.messages, this.goods.get(number))));
        labelled.lore(lore);
        labelled.editPersistentDataContainer(data -> data.set(LABEL, PersistentDataType.INTEGER, number));
        return labelled;
    }

    static Component price(Messages messages, Goods goods) {
        return messages.text(
                "sell.window.price",
                goods.offer().amount(),
                goods.item().effectiveName(),
                goods.offer().price());
    }
    // endregion

    // region Button and pictures
    private static ItemStack filler() {
        ItemStack filler = ItemStack.of(Material.GRAY_STAINED_GLASS_PANE);
        filler.editMeta(meta -> meta.setHideTooltip(true));
        filler.editPersistentDataContainer(data -> data.set(FURNITURE, PersistentDataType.BOOLEAN, true));
        return filler;
    }

    private ItemStack listButton() {
        ItemStack button = ItemStack.of(Material.GOLD_INGOT);
        button.editMeta(meta -> {
            meta.customName(plain(this.messages.text("sell.list.title")));
            meta.lore(List.of(plain(this.messages.text("sell.window.list"))));
        });
        button.editPersistentDataContainer(data -> data.set(FURNITURE, PersistentDataType.BOOLEAN, true));
        return button;
    }

    private ItemStack button(Quote quote, long left, Component price) {
        ItemStack button = ItemStack.of(quote.total() > 0 ? Material.EMERALD : Material.GRAY_DYE);
        List<Component> lore = new ArrayList<>();
        if (quote.isLimited()) lore.add(plain(this.messages.text("sell.window.limited")));
        lore.add(plain(this.messages.text("sell.window.left", left, this.limit)));
        Component name = quote.total() > 0
                ? this.messages.text("sell.window.sell", quote.amount(), price)
                : this.messages.text("sell.window.empty");
        button.editMeta(meta -> {
            meta.customName(plain(name));
            meta.lore(lore);
        });
        button.editPersistentDataContainer(data -> data.set(FURNITURE, PersistentDataType.BOOLEAN, true));
        return button;
    }

    private static Component plain(Component text) {
        return text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** The i, and what is bought in the first row. */
    List<SlotPicture> pictures() {
        List<SlotPicture> pictures = new ArrayList<>();
        pictures.add(new SlotPicture.Info(
                INFO,
                this.messages.text("sell.window.info.title"),
                List.of(this.messages.text("sell.window.info.text", this.limit))));
        for (int slot = 0; slot < Math.min(ROW, this.goods.size()); slot++) {
            Goods wanted = this.goods.get(slot);
            pictures.add(
                    new SlotPicture.Wanted(slot, price(this.messages, wanted), List.of(MenuIcon.of(wanted.item()))));
        }
        return pictures;
    }
    // endregion
}
