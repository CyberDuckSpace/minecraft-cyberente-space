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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The row with the buttons under a compartment. Every slot of it is filled, so nothing can be put there. */
final class StorageBar {

    private static final int TURN = 0;

    private final StorageLayout layout;
    private final List<StorageButton> buttons;
    private final Messages messages;

    StorageBar(StorageLayout layout, List<StorageButton> buttons, Messages messages) {
        this.layout = layout;
        this.buttons = buttons;
        this.messages = messages;
    }

    /** Fills the bar and the places that are not there on this page. */
    void draw(Inventory inventory, int page) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (this.layout.slotAt(page, slot) == StorageLayout.NONE) {
                inventory.setItem(
                        slot, marked(slot, new ItemStack(Material.GRAY_STAINED_GLASS_PANE), Component.empty()));
            }
        }
        if (!this.layout.hasBar()) return;
        if (this.layout.pages() > 1) {
            Component name = this.messages.text("storage.bar.page", page + 1, this.layout.pages());
            inventory.setItem(place(TURN), marked(TURN, new ItemStack(Material.ARROW), name));
        }
        this.buttons.forEach(button ->
                inventory.setItem(place(button.place()), marked(button.place(), button.icon(), button.name())));
    }

    private int place(int column) {
        return this.layout.perPage() + column;
    }

    /** With a mark of its own nothing stacks with it. */
    private static ItemStack marked(int number, ItemStack icon, Component name) {
        ItemStack item = icon.clone();
        item.editMeta(meta -> {
            meta.itemName(name);
            meta.getPersistentDataContainer().set(SpaceKeys.of("storage_bar"), PersistentDataType.INTEGER, number);
        });
        return item;
    }

    boolean turnsPage(int slot) {
        return this.layout.hasBar() && this.layout.pages() > 1 && slot == place(TURN);
    }

    Optional<StorageButton> at(int slot) {
        return this.buttons.stream()
                .filter(button -> place(button.place()) == slot)
                .findFirst();
    }
}
