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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.messages.Messages;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** A compartment while somebody looks into it. On the player's thread. */
final class StorageView implements InventoryHolder, StorageState {

    private final StorageVisit visit;
    private final StorageLayout layout;
    private final StorageBar bar;
    private final Inventory inventory;

    /** All pages; what is shown right now is newer in the window. */
    private final @Nullable ItemStack[] pages;

    /** What the last change has. */
    private @Nullable ItemStack[] contents;

    private @Nullable ItemStack cursor;
    private int page;
    private long version;
    private @Nullable StorageChange change;

    /** The newest change that is in the file of the player, and so may be in the database. */
    private @Nullable StorageChange written;

    private boolean isSaving;

    StorageView(StorageVisit visit, StorageDatabase.Opened opened, Messages messages) {
        this.visit = visit;
        this.version = opened.version();
        this.layout = new StorageLayout(opened.items().length, !visit.buttons().isEmpty());
        this.bar = new StorageBar(this.layout, visit.buttons(), messages);
        this.inventory = OwnWindow.create(this, this.layout.size(), visit.title());
        this.pages = opened.items().clone();
        fill();
        this.contents = current();
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    Location place() {
        return this.visit.place();
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    boolean canReach(Player player) {
        return this.visit.reach().test(player);
    }

    // region Pages
    /** Shows this page. */
    private void fill() {
        for (int slot = 0; slot < this.inventory.getSize(); slot++) {
            int inside = this.layout.slotAt(this.page, slot);
            if (inside != StorageLayout.NONE) this.inventory.setItem(slot, this.pages[inside]);
        }
        this.bar.draw(this.inventory, this.page);
    }

    /** All pages as they are now. */
    private @Nullable ItemStack[] current() {
        for (int slot = 0; slot < this.inventory.getSize(); slot++) {
            int inside = this.layout.slotAt(this.page, slot);
            if (inside == StorageLayout.NONE) continue;
            ItemStack item = StoredItems.orNull(this.inventory.getItem(slot));
            this.pages[inside] = item == null ? null : item.clone();
        }
        return this.pages.clone();
    }

    private void turn(Player player) {
        capture(player);
        this.page = (this.page + 1) % this.layout.pages();
        fill();
    }

    /** @return false for a place of the window that belongs to the compartment */
    boolean isFixed(int slot) {
        return slot < this.inventory.getSize() && this.layout.slotAt(this.page, slot) == StorageLayout.NONE;
    }

    boolean accepts(ItemStack item) {
        return this.visit.accepts().test(item);
    }

    /** @return the button that closes the window; turning the page is done here */
    Optional<StorageButton> click(Player player, int slot) {
        if (this.bar.turnsPage(slot)) turn(player);
        return this.bar.at(slot);
    }
    // endregion

    // region Changes
    /** Saves on the player what has changed since the last time. */
    void capture(Player player) {
        ItemStack[] now = current();
        ItemStack held = StoredItems.orNull(player.getItemOnCursor());
        if (Arrays.equals(now, this.contents) && Objects.equals(held, this.cursor)) return;
        StorageChange next = new StorageChange(
                this.visit.compartment(),
                ++this.version,
                StoredItems.write(now),
                StoredItems.stacks(now),
                held == null ? null : StoredItems.write(new ItemStack[] {held}));
        next.save(player);
        this.change = next;
        this.contents = now;
        this.cursor = held == null ? null : held.clone();
    }

    /** The newest change; {@code null} if there was none. */
    @Nullable StorageChange change() {
        return this.change;
    }

    boolean isWritten() {
        return this.change == this.written;
    }

    @Nullable StorageChange written() {
        return this.written;
    }

    /** @return false if the database is still busy with an earlier change */
    boolean startSaving() {
        if (this.isSaving) return false;
        this.isSaving = true;
        return true;
    }

    void endSaving() {
        this.isSaving = false;
    }

    /** Writes inventory and change into the file of the player: afterwards the database may get it. */
    void write(Player player) {
        player.saveData();
        this.written = this.change;
    }
    // endregion

    /**
     * Puts away what the player holds with the mouse before the inventory closes: so it is saved with the rest and only
     * falls to the ground if everything is full.
     *
     * @param isDead the inventory of the dead is lost, so it goes back into the storage
     */
    void putAway(Player player, boolean isDead) {
        ItemStack held = StoredItems.orNull(player.getItemOnCursor());
        if (held == null) return;
        player.setItemOnCursor(null);
        List<ItemStack> rest = List.of(held.clone());
        if (!isDead) rest = add(player.getInventory(), rest);
        if (accepts(held)) rest = addHere(rest);
        rest.forEach(item -> player.getWorld().dropItem(player.getLocation(), item));
    }

    /** On all pages. */
    private List<ItemStack> addHere(List<ItemStack> items) {
        current();
        List<ItemStack> rest = StoredItems.fill(this.pages, items);
        fill();
        return rest;
    }

    private static List<ItemStack> add(Inventory inventory, List<ItemStack> items) {
        return List.copyOf(inventory.addItem(items.toArray(ItemStack[]::new)).values());
    }
}
