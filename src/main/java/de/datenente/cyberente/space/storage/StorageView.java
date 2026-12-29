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

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** A compartment while its owner looks into it. On the player's thread. */
final class StorageView implements InventoryHolder, StorageState {

    private final Compartment compartment;
    private final Location place;
    private final Inventory inventory;

    /** What the last change has. */
    private @Nullable ItemStack[] contents;

    private @Nullable ItemStack cursor;
    private long version;
    private @Nullable StorageChange change;

    /** The newest change that is in the file of the player, and so may be in the database. */
    private @Nullable StorageChange written;

    private boolean isSaving;

    /** @param place of the chest */
    StorageView(Compartment compartment, StorageDatabase.Opened opened, Component title, Location place) {
        this.compartment = compartment;
        this.place = place;
        this.version = opened.version();
        this.inventory = Bukkit.createInventory(this, opened.items().length, title);
        this.inventory.setContents(opened.items());
        this.contents = copy(this.inventory);
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    Location place() {
        return this.place;
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    private static @Nullable ItemStack[] copy(Inventory inventory) {
        return Arrays.stream(inventory.getContents())
                .map(StoredItems::orNull)
                .map(item -> item == null ? null : item.clone())
                .toArray(ItemStack[]::new);
    }

    // region Changes
    /** Saves on the player what has changed since the last time. */
    void capture(Player player) {
        ItemStack[] now = copy(this.inventory);
        ItemStack held = StoredItems.orNull(player.getItemOnCursor());
        if (Arrays.equals(now, this.contents) && Objects.equals(held, this.cursor)) return;
        StorageChange next = new StorageChange(
                this.compartment,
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
        rest = add(this.inventory, rest);
        rest.forEach(item -> player.getWorld().dropItem(player.getLocation(), item));
    }

    private static List<ItemStack> add(Inventory inventory, List<ItemStack> items) {
        return List.copyOf(inventory.addItem(items.toArray(ItemStack[]::new)).values());
    }
}
