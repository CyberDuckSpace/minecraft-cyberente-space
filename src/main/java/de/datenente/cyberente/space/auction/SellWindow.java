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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.menu.SlotPicture;
import de.datenente.cyberente.money.MoneyService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Where a player puts an offer together or changes one: a row of places for the items, below it the amount of the selected
 * one, then the price and the button to offer all of it. Everything in it is a copy or a picture, the items themselves stay
 * where they are. So nobody can lose or double them, however the window goes. On the player's thread.
 */
final class SellWindow implements InventoryHolder {

    private static final int ROW = 9;
    private static final int SIZE = 4 * ROW;

    /** Above each place: whether it is used and which one is selected. */
    private static final int MARKS = 0;

    /** The first of {@link Goods#MAX_STACKS}. */
    static final int PLACES = ROW;

    static final int ALL = 2 * ROW + 4;
    static final int REMOVE = 2 * ROW + 8;

    /** How much these slots add to the selected stack. */
    static final Map<Integer, Integer> STEPS = Map.of(ALL - 2, -10, ALL - 1, -1, ALL + 1, 1, ALL + 2, 10);

    static final int BACK = 3 * ROW;
    static final int PRICE = BACK + 3;
    static final int OFFER = BACK + 5;
    static final int INFO = BACK + 8;

    private final Player player;
    private final SellTexts texts;
    private final MoneyService service;
    private final Inventory inventory;

    private SellDraft draft;

    /** @param service for the names of the prices */
    SellWindow(Player player, SellTexts texts, MoneyService service, SellDraft draft) {
        this.player = player;
        this.texts = texts;
        this.service = service;
        this.inventory = OwnWindow.create(this, SIZE, title(draft));
        for (int slot = BACK; slot < SIZE; slot++) {
            if (slot != INFO) this.inventory.setItem(slot, pane(Material.GRAY_STAINED_GLASS_PANE));
        }
        this.inventory.setItem(BACK, named(Material.ARROW, texts.text("menu.back"), List.of()));
        this.draft = draft;
        show(draft);
    }

    private Component title(SellDraft now) {
        return this.texts.text(now.offer() == null ? "auction.sell.title" : "auction.change.title");
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    SellDraft draft() {
        return this.draft;
    }

    boolean isShown() {
        return this.player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    List<SlotPicture> pictures() {
        String help = this.draft.offer() == null ? "auction.sell.window.help" : "auction.change.help";
        return List.of(new SlotPicture.Info(INFO, title(this.draft), List.of(this.texts.text(help, Goods.MAX_STACKS))));
    }

    /** Once nobody stops the clicks any more there must be nothing to take. */
    void empty() {
        this.inventory.clear();
    }

    // region Content
    void show(SellDraft now) {
        this.draft = now;
        for (int place = 0; place < Goods.MAX_STACKS; place++) {
            this.inventory.setItem(MARKS + place, pane(mark(now, place)));
            this.inventory.setItem(PLACES + place, place(now, place));
        }
        for (int slot = PLACES + ROW; slot < BACK; slot++) {
            this.inventory.setItem(slot, pane(Material.GRAY_STAINED_GLASS_PANE));
        }
        if (!now.isEmpty()) showAmount(now.entries().get(now.selected()));
        this.inventory.setItem(PRICE, price(now));
        this.inventory.setItem(OFFER, offer(now));
    }

    private static Material mark(SellDraft now, int place) {
        if (place >= now.entries().size()) return Material.GRAY_STAINED_GLASS_PANE;
        return place == now.selected() ? Material.YELLOW_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE;
    }

    private ItemStack place(SellDraft now, int place) {
        int used = now.entries().size();
        if (place < used) return now.entries().get(place).picked();
        if (place > used) return pane(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        return named(
                Material.ITEM_FRAME,
                this.texts.text(used == 0 ? "auction.sell.window.place" : "auction.sell.window.more"),
                List.of());
    }

    /** Only what is possible. */
    private void showAmount(Entry entry) {
        List<Component> lore = List.of(this.texts.text("auction.sell.window.amount", entry.amount(), entry.max()));
        STEPS.forEach((slot, step) -> {
            boolean isMore = step > 0;
            if (isMore ? entry.amount() == entry.max() : entry.amount() == 1) return;
            ItemStack button = named(
                    isMore ? Material.LIME_DYE : Material.RED_DYE,
                    this.texts.text(isMore ? "auction.sell.window.plus" : "auction.sell.window.minus", Math.abs(step)),
                    lore);
            button.setAmount(Math.abs(step));
            this.inventory.setItem(slot, button);
        });
        if (entry.amount() < entry.max()) {
            this.inventory.setItem(ALL, named(Material.HOPPER, this.texts.text("auction.sell.window.all"), lore));
        }
        this.inventory.setItem(
                REMOVE, named(Material.BARRIER, this.texts.text("auction.sell.window.remove"), List.of()));
    }

    private ItemStack price(SellDraft now) {
        if (!now.hasPrice()) {
            return named(
                    Material.GOLD_NUGGET,
                    this.texts.text("auction.sell.window.no-price"),
                    List.of(this.texts.range(this.service)));
        }
        List<Component> lore = new ArrayList<>();
        this.texts.fee(this.service, now.price()).ifPresent(lore::add);
        lore.add(this.texts.text("auction.sell.window.change-price"));
        return named(Material.GOLD_INGOT, this.texts.price(this.service, now.price()), lore);
    }

    private ItemStack offer(SellDraft now) {
        boolean isNew = now.offer() == null;
        if (now.isEmpty()) return notYet(isNew ? "auction.sell.window.item-first" : "auction.change.empty");
        if (!now.hasPrice()) return notYet("auction.sell.window.price-first");
        if (!now.isChanged()) return notYet("auction.change.nothing");
        if (!isNew) return named(Material.EMERALD, this.texts.text("auction.change.save"), List.of());
        return named(Material.EMERALD, this.texts.text("auction.sell.window.offer"), List.of(this.texts.duration()));
    }

    private ItemStack notYet(String key) {
        return named(Material.GRAY_DYE, this.texts.text(key), List.of());
    }
    // endregion

    private static ItemStack pane(Material type) {
        ItemStack pane = ItemStack.of(type);
        pane.editMeta(meta -> meta.setHideTooltip(true));
        return pane;
    }

    private ItemStack named(Material type, Component name, List<Component> lore) {
        ItemStack item = ItemStack.of(type);
        item.editMeta(meta -> {
            meta.customName(shown(name));
            meta.lore(lore.stream().map(this::shown).toList());
        });
        return item;
    }

    private Component shown(Component text) {
        return this.texts
                .messages()
                .shownTo(this.player, text)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
