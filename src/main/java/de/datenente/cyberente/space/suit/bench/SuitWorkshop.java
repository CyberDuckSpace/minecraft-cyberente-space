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

import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.backpack.BackpackContents;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Puts modules into suits and takes them out. Suit and module are both in the player's inventory and change in one step, so
 * at every moment a module is either an item or built in. On the player's thread.
 */
final class SuitWorkshop {

    private final SuitItems suits;
    private final ModuleItems modules;

    SuitWorkshop(SuitItems suits, ModuleItems modules) {
        this.suits = suits;
        this.modules = modules;
    }

    /**
     * A part of a suit that the player looks at in the menu. The menu can be old: every step reads the item again.
     *
     * @param slot in the inventory, also of the armor
     */
    record Part(int slot, SuitPiece piece) {}

    /** What came out of a step. */
    enum Result {
        DONE,
        /** The suit or the module is no longer where it was. */
        GONE,
        NO_SLOT,
        ALREADY_THERE,
        /** The backpack would lose something. */
        BACKPACK_FULL,
        INVENTORY_FULL
    }

    // region Looking
    /** All parts of suits the player has with them, worn ones first. */
    List<Part> parts(Player player) {
        PlayerInventory inventory = player.getInventory();
        List<Part> worn = new ArrayList<>();
        List<Part> carried = new ArrayList<>();
        int storage = inventory.getStorageContents().length;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            SuitPiece piece = SuitItems.pieceOf(inventory.getItem(slot));
            if (piece != null) (slot < storage ? carried : worn).add(new Part(slot, piece));
        }
        // The game counts the armor from the boots upwards
        List<Part> parts = new ArrayList<>(worn.reversed());
        parts.addAll(carried);
        return parts;
    }

    /** The item as it is now. */
    Optional<ItemStack> item(Player player, Part part) {
        ItemStack item = player.getInventory().getItem(part.slot());
        return SuitItems.pieceOf(item) == part.piece() ? Optional.of(item) : Optional.empty();
    }

    /** The levels of a module that the player carries as items. */
    List<Integer> carried(Player player, SuitModule module) {
        List<Integer> levels = new ArrayList<>();
        for (int level = 1; level <= SuitModule.MAX_LEVEL; level++) {
            if (find(player, new Kind(module, level)) >= 0) levels.add(level);
        }
        return levels;
    }

    private static int find(Player player, Kind kind) {
        ItemStack[] items = player.getInventory().getStorageContents();
        for (int slot = 0; slot < items.length; slot++) {
            if (ModuleItems.kindOf(items[slot]).filter(kind::equals).isPresent()) return slot;
        }
        return -1;
    }

    /** Whether this level could be built in; {@link Result#DONE} means yes. */
    Result check(ItemStack suit, Kind kind) {
        ModuleSet present = SuitItems.modulesOf(suit);
        int level = present.level(kind.module());
        if (level == kind.level()) return Result.ALREADY_THERE;
        if (level == 0 && present.size() >= SuitItems.slotsOf(suit)) return Result.NO_SLOT;
        boolean isSmaller = kind.level() < level;
        if (kind.module() == SuitModule.BACKPACK && isSmaller && !BackpackContents.fitsInto(suit, kind.level())) {
            return Result.BACKPACK_FULL;
        }
        return Result.DONE;
    }
    // endregion

    // region Working
    /** Builds in a module from the inventory. Another level of it comes back as item. */
    Result install(Player player, Part part, Kind kind) {
        Optional<ItemStack> suit = item(player, part);
        int slot = find(player, kind);
        if (suit.isEmpty() || slot < 0) return Result.GONE;
        Result check = check(suit.get(), kind);
        if (check != Result.DONE) return check;
        ModuleSet present = SuitItems.modulesOf(suit.get());
        int replaced = present.level(kind.module());
        PlayerInventory inventory = player.getInventory();
        inventory.setItem(slot, replaced == 0 ? null : this.modules.create(new Kind(kind.module(), replaced)));
        inventory.setItem(part.slot(), this.suits.withModules(suit.get(), present.with(kind.module(), kind.level())));
        return Result.DONE;
    }

    /** Takes a module out. */
    Result remove(Player player, Part part, SuitModule module) {
        Optional<ItemStack> suit = item(player, part);
        int level = suit.map(item -> SuitItems.modulesOf(item).level(module)).orElse(0);
        if (level == 0) return Result.GONE;
        if (module == SuitModule.BACKPACK && BackpackContents.isLoaded(suit.get())) return Result.BACKPACK_FULL;
        int free = player.getInventory().firstEmpty();
        if (free < 0) return Result.INVENTORY_FULL;
        ModuleSet left = SuitItems.modulesOf(suit.get()).without(module);
        player.getInventory().setItem(part.slot(), this.suits.withModules(suit.get(), left));
        player.getInventory().setItem(free, this.modules.create(new Kind(module, level)));
        return Result.DONE;
    }
    // endregion
}
