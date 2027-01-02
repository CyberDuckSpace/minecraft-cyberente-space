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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Where a player puts an offer together: a place for the item, the price and the button to offer it. Everything in it is a
 * copy or a picture, the item itself stays in his inventory. So nobody can lose or double it, however the window goes. On
 * the player's thread.
 */
final class SellWindow implements InventoryHolder {

    private static final int ROW = 9;
    private static final int SIZE = 3 * ROW;

    static final int INFO = ROW - 1;
    static final int PLACE = ROW + 2;
    static final int PRICE = ROW + 5;
    static final int OFFER = ROW + 7;
    static final int BACK = 2 * ROW;

    /** All around the {@link #PLACE}, so everybody sees where the item belongs. */
    private static final int[] FRAME = {
        PLACE - ROW - 1,
        PLACE - ROW,
        PLACE - ROW + 1,
        PLACE - 1,
        PLACE + 1,
        PLACE + ROW - 1,
        PLACE + ROW,
        PLACE + ROW + 1
    };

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
        this.inventory = OwnWindow.create(this, SIZE, texts.text("auction.sell.title"));
        for (int slot = 0; slot < SIZE; slot++) {
            if (slot != INFO) this.inventory.setItem(slot, pane(Material.GRAY_STAINED_GLASS_PANE));
        }
        this.inventory.setItem(BACK, named(Material.ARROW, texts.text("menu.back"), List.of()));
        this.draft = draft;
        show(draft);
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
        return List.of(new SlotPicture.Info(
                INFO, this.texts.text("auction.sell.title"), List.of(this.texts.text("auction.sell.window.info"))));
    }

    /** Once nobody stops the clicks any more there must be nothing to take. */
    void empty() {
        this.inventory.clear();
    }

    // region Content
    void show(SellDraft now) {
        this.draft = now;
        Choice choice = now.choice();
        Material frame = choice == null ? Material.YELLOW_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE;
        for (int slot : FRAME) this.inventory.setItem(slot, pane(frame));
        this.inventory.setItem(
                PLACE,
                choice == null
                        ? named(Material.ITEM_FRAME, this.texts.text("auction.sell.window.place"), List.of())
                        : choice.item().clone());
        this.inventory.setItem(PRICE, price(now));
        this.inventory.setItem(OFFER, offer(now));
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
        if (now.choice() == null) {
            return named(Material.GRAY_DYE, this.texts.text("auction.sell.window.item-first"), List.of());
        }
        if (!now.hasPrice()) {
            return named(Material.GRAY_DYE, this.texts.text("auction.sell.window.price-first"), List.of());
        }
        return named(Material.EMERALD, this.texts.text("auction.sell.window.offer"), List.of(this.texts.duration()));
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
