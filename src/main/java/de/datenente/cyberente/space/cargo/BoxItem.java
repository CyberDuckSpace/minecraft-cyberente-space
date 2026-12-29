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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.freight.BoxSize;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** An empty cargo box as item: paper, so a click does nothing by itself, that looks like a barrel without the pack. */
final class BoxItem {

    private static final Material MATERIAL = Material.PAPER;

    /** Without the resource pack. */
    private static final Material LOOK = Material.BARREL;

    private static final NamespacedKey SIZE = SpaceKeys.of("cargo_box");

    private final Messages messages;

    BoxItem(Messages messages) {
        this.messages = messages;
    }

    /** The name in {@code /give} and {@code shop.json}, and of the look in the resource pack. */
    static String id(BoxSize size) {
        return "cargo_box_" + size.name().toLowerCase(Locale.ROOT);
    }

    /** The key of its name. */
    static String nameKey(BoxSize size) {
        return size == BoxSize.LARGE ? "gravity.kind.cargo-box-large" : "gravity.kind.cargo-box-small";
    }

    ItemStack create(BoxSize size) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(this.messages
                    .text("cargo.item.name", this.messages.raw(nameKey(size)))
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("cargo.item.info", size.slots()).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setItemModel(LOOK.getKey());
            // The pack replaces the look of items with this name
            CustomModelDataComponent look = meta.getCustomModelDataComponent();
            look.setStrings(List.of(SpaceKeys.of(id(size)).asString()));
            meta.setCustomModelDataComponent(look);
            meta.getPersistentDataContainer().set(SIZE, PersistentDataType.STRING, size.name());
        });
        return item;
    }

    static Optional<BoxSize> size(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL) return Optional.empty();
        String size = item.getPersistentDataContainer().get(SIZE, PersistentDataType.STRING);
        return Optional.ofNullable(size).map(BoxSize::valueOf);
    }
}
