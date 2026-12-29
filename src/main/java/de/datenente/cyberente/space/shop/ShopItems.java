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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.space.suit.SuitItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Finds items by their id: first those of the CyberEnte plugins, then those of Minecraft. */
final class ShopItems {

    private static final char VARIANT = ':';

    private final ExtraItems extraItems;

    ShopItems(ExtraItems extraItems) {
        this.extraItems = extraItems;
    }

    /**
     * One of our items, as in the file.
     *
     * @param words what is chosen of it, for example the model
     */
    private record Own(String id, Map<String, String> words) {}

    /** One of it; empty if there is no such item or its feature is off. */
    Optional<ItemStack> create(String id) {
        Optional<Own> own = own(id);
        if (own.isPresent())
            return this.extraItems.create(own.get().id(), own.get().words());
        return material(id).map(ItemStack::of);
    }

    /** Either the id alone or with one variant behind it: {@code vehicle:rover}. */
    private Optional<Own> own(String name) {
        if (this.extraItems.ids().contains(name)) return Optional.of(new Own(name, Map.of()));
        int end = name.indexOf(VARIANT);
        if (end < 0) return Optional.empty();
        String id = name.substring(0, end);
        String word = name.substring(end + 1);
        return this.extraItems.choices(id).stream()
                .filter(choice -> !choice.isNumber() && choice.accepts(word))
                .findFirst()
                .map(choice -> new Own(id, Map.of(choice.name(), word)));
    }

    /** What of a group exists now; things whose feature is off or that this version does not have are left out. */
    List<Goods> goods(ShopGroup group) {
        return group.offers().stream()
                .filter(offer -> !isReplaced(offer))
                .flatMap(offer -> create(offer.item()).map(item -> new Goods(offer, item)).stream())
                .toList();
    }

    /** Whether something better is there instead of it, see {@link ShopOffer#without}. */
    boolean isReplaced(ShopOffer offer) {
        return offer.without() != null && create(offer.without()).isPresent();
    }

    /** Those that are not of the game, one of each. */
    @SafeVarargs
    final Map<String, ItemStack> own(List<ShopOffer>... offers) {
        Map<String, ItemStack> own = new HashMap<>();
        Stream.of(offers)
                .flatMap(List::stream)
                .map(ShopOffer::item)
                .filter(id -> own(id).isPresent())
                .forEach(id -> create(id).ifPresent(item -> own.put(id, item)));
        return own;
    }

    /** Its picture for a button; parts of the suit get their look only in the inventory of somebody with the pack. */
    static MenuIcon icon(ItemStack item, boolean packLook) {
        ItemStack shown = item.clone();
        SuitItems.dress(shown, packLook);
        return MenuIcon.of(shown);
    }

    boolean isKnown(String id) {
        return own(id).isPresent() || material(id).isPresent();
    }

    static Optional<Material> material(String name) {
        return Optional.ofNullable(Material.matchMaterial(name))
                .filter(material -> material.isItem() && !material.isAir());
    }
}
