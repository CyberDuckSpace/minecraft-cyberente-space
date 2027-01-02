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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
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
public final class ShipItems implements LeveledItem {

    static final Material MATERIAL = Material.NETHER_STAR;

    private final Messages messages;

    private final Predicate<Feature> isOn;

    /** @param isOn whether a feature is switched on at the moment */
    public ShipItems(Messages messages, Predicate<Feature> isOn) {
        this.messages = messages;
        this.isOn = isOn;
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
            boolean isEmpty = load == null || ShipTag.isEmpty(load);
            if (ship.kind() != ShipKind.UFO || !isEmpty || !ship.beam().isNone()) meta.setMaxStackSize(1);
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
        meta.lore(lore(meta.getPersistentDataContainer(), ship));
        model(meta, ship);
    }

    private List<Component> lore(PersistentDataContainerView data, ShipData ship) {
        List<Component> lore = new ArrayList<>(this.messages.lines(ship.kind().descriptionKey()));
        if (ship.color() != null) {
            lore.add(this.messages.text("ship.item.color", this.messages.raw(CarColors.NAME_PREFIX + ship.color())));
        }
        if (!ship.beam().isNone()) {
            lore.add(this.messages.text("upgrade.lore.beam-values", BeamBoost.DEVICE.text(this.messages, ship.beam())));
        }
        int animals = ShipTag.boxes(data).size();
        if (ShipTag.stacks(data) > 0) lore.add(this.messages.text("ship.item.stacks", ShipTag.stacks(data)));
        if (animals > 0) lore.add(this.messages.text("ship.item.animals", animals));
        int boxes = ShipTag.cargoCount(data);
        if (boxes > 0) lore.add(this.messages.text("ship.item.cargo-boxes", boxes));
        else if (boxes == ShipCargo.UNKNOWN) lore.add(this.messages.text("ship.item.cargo-boxes-maybe"));
        return lore.stream().map(ShipItems::plain).toList();
    }

    private static void model(ItemMeta meta, ShipData ship) {
        // The pack replaces the item model of the star for items with this name; without it the item is a star
        meta.setEnchantmentGlintOverride(false);
        CustomModelDataComponent model = meta.getCustomModelDataComponent();
        model.setStrings(List.of(ship.itemModel()));
        meta.setCustomModelDataComponent(model);
    }

    private static Component plain(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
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

    /** Its load, its levels and its name stay. */
    public ItemStack withColor(ItemStack item, String color) {
        ShipData ship = read(item).orElseThrow().withColor(color);
        ItemStack painted = item.clone();
        painted.editMeta(meta -> {
            ShipTag.write(meta.getPersistentDataContainer(), ship);
            meta.lore(lore(meta.getPersistentDataContainer(), ship));
            model(meta, ship);
        });
        return painted;
    }
    // endregion

    // region Levels of the beam
    /** Ships whose beam is on; the one of the UFO always is. */
    @Override
    public boolean takesLevel(ItemStack item) {
        return read(item)
                .map(ShipData::kind)
                .filter(kind -> kind.beam() != BeamPower.NONE && this.isOn.test(kind.feature()))
                .filter(kind -> kind == ShipKind.UFO || this.isOn.test(Feature.TRACTOR_BEAM))
                .filter(kind -> ShipTag.hasReadableBeam(item.getPersistentDataContainer()))
                .isPresent();
    }

    @Override
    public Levels levels(ItemStack item) {
        return read(item).map(ShipData::beam).orElse(Levels.NONE);
    }

    /** Its load and its name stay. */
    @Override
    public ItemStack withLevels(ItemStack item, Levels levels) {
        ShipData ship = read(item).orElseThrow().withBeam(levels);
        ItemStack better = item.clone();
        better.editMeta(meta -> {
            ShipTag.write(meta.getPersistentDataContainer(), ship);
            meta.lore(lore(meta.getPersistentDataContainer(), ship));
            meta.setMaxStackSize(1);
        });
        return better;
    }
    // endregion

    // region Reading
    public static Optional<ShipData> read(@Nullable ItemStack item) {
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
    public static boolean isLoaded(@Nullable ItemStack item) {
        return isShip(item) && !ShipTag.isEmpty(item.getPersistentDataContainer());
    }
    // endregion
}
