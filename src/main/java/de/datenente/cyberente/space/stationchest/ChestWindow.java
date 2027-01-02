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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.menu.OwnWindow;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What one player sees of a page. Everything in it is only a copy: nobody can take it, a click becomes a
 * {@link ChestOrder}. On the player's thread.
 */
final class ChestWindow implements InventoryHolder {

    private final PageKey page;
    private final Component title;
    private final Location place;
    private final Inventory inventory;
    private final ShownPage shown;
    private final ClickQueue clicks = new ClickQueue();

    /** @param place of the chest */
    ChestWindow(PageKey page, ChestView view, Component title, Location place) {
        this.page = page;
        this.shown = new ShownPage(view);
        this.title = title;
        this.place = place;
        this.inventory = OwnWindow.create(this, view.items().length, title);
        draw();
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    PageKey page() {
        return this.page;
    }

    Location place() {
        return this.place;
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    /** Those that wait, gone with the window. */
    ClickQueue clicks() {
        return this.clicks;
    }

    /** What is in a slot as far as the player knows; null if that is nothing. */
    @Nullable ItemStack item(int slot) {
        return this.shown.item(slot);
    }

    /** From any thread. */
    long version() {
        return this.shown.version();
    }

    boolean isOlderThan(ChestView other) {
        return version() < other.version();
    }

    /** Whether the page has more slots by now. */
    boolean fits(ChestView other) {
        return other.items().length == this.inventory.getSize();
    }

    /** The same place with more slots. */
    ChestWindow grown(ChestView now) {
        return new ChestWindow(this.page, now, this.title, this.place);
    }

    void show(ChestView now) {
        this.shown.news(now);
        draw();
    }

    /** See {@link ShownPage#isExpecting}. */
    boolean isExpecting() {
        return this.shown.isExpecting();
    }

    /** Shows the order as if it was done. */
    void expect(ChestOrder order) {
        this.shown.expect(order);
        draw();
    }

    /** Shows what is really there. */
    void answered(ChestOrder order) {
        this.shown.answered(order.id());
        draw();
    }

    private void draw() {
        for (int slot = 0; slot < this.inventory.getSize(); slot++) {
            ItemStack item = item(slot);
            if (Objects.equals(this.inventory.getItem(slot), item)) continue;
            this.inventory.setItem(slot, item == null ? null : item.clone());
        }
    }

    /** Once nobody stops the clicks any more there must be nothing to take. */
    void empty() {
        this.inventory.clear();
    }
}
