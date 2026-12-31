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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.menu.OwnWindow;
import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The suit bench as a chest. Everything in it is a picture, also of the part on the {@link BenchTray}: nothing can be taken
 * out, a click is a step that {@link BenchDesk} does. On the player's thread.
 */
final class BenchWindow implements InventoryHolder {

    private static final int ROW = 9;
    static final int SIZE = 4 * ROW;

    /** The worn parts, from the helmet to the boots. */
    static final int WORN = 1;

    static final int TRAY = 6;
    static final int INFO = 8;

    /** A place for each module of the part. */
    static final int MODULES = 2 * ROW + 1;

    /** Below each module: its next level. */
    static final int NEXT_LEVELS = MODULES + ROW;

    static final int UPGRADES = 2 * ROW + 5;
    static final int COLOR = 3 * ROW + 6;

    /** For coins, and beside it for material. */
    static final int REPAIR = COLOR + 1;

    /** After a purchase the next price is under the mouse: a double click must not buy that, too. */
    private static final long PAUSE_NANOS = 700_000_000L;

    private final Location bench;
    private final String group;
    private final Inventory inventory;

    /** What a click on each slot does. */
    private Map<Integer, Cell> cells = Map.of();

    private @Nullable Part selected;
    private long boughtAt = System.nanoTime() - PAUSE_NANOS;

    /** @param group of worlds the inventory of the player is from */
    BenchWindow(Location bench, String group, Component title) {
        this.bench = bench;
        this.group = group;
        this.inventory = OwnWindow.create(this, SIZE, title);
    }

    /** A picture and what a click on it does; null for nothing. */
    record Cell(ItemStack picture, @Nullable BenchClick click) {}

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    Location bench() {
        return this.bench;
    }

    String group() {
        return this.group;
    }

    /** The part the lower rows are about; it may be gone by now. */
    @Nullable Part selected() {
        return this.selected;
    }

    void select(@Nullable Part part) {
        this.selected = part;
    }

    boolean isShownTo(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) == this;
    }

    @Nullable BenchClick click(int slot) {
        Cell cell = this.cells.get(slot);
        return cell == null ? null : cell.click();
    }

    /** @return false while the last purchase is too short ago */
    boolean canBuy() {
        return System.nanoTime() - this.boughtAt >= PAUSE_NANOS;
    }

    void bought() {
        this.boughtAt = System.nanoTime();
    }

    /** Only what is different, so nothing flickers. The i and the picture of the empty tray are up to Core. */
    void show(Map<Integer, Cell> cells) {
        this.cells = Map.copyOf(cells);
        for (int slot = 0; slot < SIZE; slot++) {
            Cell cell = cells.get(slot);
            ItemStack present = this.inventory.getItem(slot);
            if (cell == null && SlotPictures.isPicture(present)) continue;
            ItemStack wanted = cell != null ? cell.picture() : slot == TRAY || slot == INFO ? null : filler();
            if (wanted == null ? present != null : !wanted.equals(present)) this.inventory.setItem(slot, wanted);
        }
    }

    private static ItemStack filler() {
        ItemStack filler = ItemStack.of(Material.GRAY_STAINED_GLASS_PANE);
        filler.editMeta(meta -> meta.setHideTooltip(true));
        return filler;
    }
}
