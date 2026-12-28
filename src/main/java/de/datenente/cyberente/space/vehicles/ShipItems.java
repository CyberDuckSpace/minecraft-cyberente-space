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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jspecify.annotations.Nullable;

/**
 * Spaceships as items: a nether star with {@link ShipData} and the load in its PersistentDataContainer. Using it turns
 * it into a {@link Ship}, packing the ship gives it back.
 */
public final class ShipItems {

    static final Material MATERIAL = Material.NETHER_STAR;

    private final Messages messages;

    public ShipItems(Messages messages) {
        this.messages = messages;
    }

    // region Creating
    public ItemStack create(ShipKind kind) {
        return create(kind, null);
    }

    /** @param color null for the usual one */
    public ItemStack create(ShipKind kind, @Nullable String color) {
        ShipData ship = ShipData.of(kind);
        return create(color == null ? ship : ship.withColor(color), (PersistentDataContainerView) null);
    }

    /** @param load where the load comes from, null for an empty ship */
    ItemStack create(ShipData ship, @Nullable PersistentDataContainerView load) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            ShipTag.write(meta.getPersistentDataContainer(), ship);
            if (load != null) ShipTag.copyLoad(load, meta.getPersistentDataContainer());
            look(meta, ship);
            // What is in it belongs to one ship only. Empty UFOs stack, as they did before there were other ships
            boolean isEmpty = load == null || ShipTag.load(load) == 0;
            if (ship.kind() != ShipKind.UFO || !isEmpty) meta.setMaxStackSize(1);
        });
        return item;
    }

    private void look(ItemMeta meta, ShipData ship) {
        // The UFO keeps its own text: old and new ones stack
        meta.displayName(plain(
                ship.kind() == ShipKind.UFO
                        ? this.messages.text("ufo.item.name")
                        : this.messages.text(
                                "ship.item.name", this.messages.raw(ship.kind().nameKey()))));
        List<Component> lore = new ArrayList<>(this.messages.lines(ship.kind().descriptionKey()));
        if (ship.color() != null) {
            lore.add(this.messages.text("ship.item.color", this.messages.raw(CarColors.NAME_PREFIX + ship.color())));
        }
        int load = ShipTag.load(meta.getPersistentDataContainer());
        if (load > 0) {
            boolean stacks = ship.kind() == ShipKind.FREIGHTER;
            lore.add(this.messages.text(stacks ? "ship.item.stacks" : "ship.item.animals", load));
        }
        meta.lore(lore.stream().map(ShipItems::plain).toList());
        model(meta, ship);
    }

    private static void model(ItemMeta meta, ShipData ship) {
        // The pack replaces the item model of the star for items with this name; without it the item is a star
        meta.setEnchantmentGlintOverride(false);
        CustomModelDataComponent model = meta.getCustomModelDataComponent();
        model.setStrings(List.of(ship.itemModel()));
        meta.setCustomModelDataComponent(model);
    }

    /** For a button of a menu. */
    static MenuIcon icon(ShipKind kind) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> model(meta, ShipData.of(kind)));
        return MenuIcon.of(item);
    }

    private static Component plain(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
    }

    /** Paints the item; everything else about it stays. */
    void paint(ItemStack item, String color) {
        read(item)
                .ifPresent(ship -> item.editMeta(meta -> {
                    ShipData painted = ship.withColor(color);
                    ShipTag.write(meta.getPersistentDataContainer(), painted);
                    look(meta, painted);
                }));
    }

    /** UFOs from before 0.2.4 have no picture in the inventory. */
    void renew(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (item == null || !isUfo(item) || hasLook(item)) continue;
            ShipData ship = read(item).orElseThrow();
            item.editMeta(meta -> look(meta, ship));
        }
    }

    private static boolean hasLook(ItemStack item) {
        return !item.getItemMeta().getCustomModelDataComponent().getStrings().isEmpty();
    }
    // endregion

    // region Reading
    static Optional<ShipData> read(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL) return Optional.empty();
        return ShipTag.read(item.getPersistentDataContainer());
    }

    static boolean isShip(@Nullable ItemStack item) {
        return read(item).isPresent();
    }

    /** Whether it is the UFO, not one of the other ships. */
    private static boolean isUfo(@Nullable ItemStack item) {
        return read(item).filter(ship -> ship.kind() == ShipKind.UFO).isPresent();
    }

    /** Whether something is in it that must not get lost or doubled. */
    static boolean isLoaded(@Nullable ItemStack item) {
        return isShip(item) && ShipTag.load(item.getPersistentDataContainer()) > 0;
    }
    // endregion
}
