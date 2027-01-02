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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jspecify.annotations.Nullable;

/**
 * What somebody has to know about an item before they pay for it. Menus only show text, so everything that is usually in the
 * description of the item is written out. A name from an anvil never stands without the type: a stone can be called diamond.
 */
public final class ItemFacts {

    private static final int MAX_LORE = 6;

    /** Different things in the short text for an offer; of more only the first {@code MAX_SHORT - 1} are there. */
    private static final int MAX_SHORT = 3;

    /** Different things in a shulker box or a crate; the rest is only counted. */
    private static final int MAX_CONTENTS = 12;

    private final Messages messages;

    public ItemFacts(Messages messages) {
        this.messages = messages;
    }

    /** In small letters: the English id, with and without underscores, and the own name of the item. */
    static String searchText(ItemStack item) {
        String id = item.getType().getKey().getKey();
        String own = PlainTextComponentSerializer.plainText().serialize(item.effectiveName());
        return (id + " " + id.replace('_', ' ') + " " + own).toLowerCase(Locale.ROOT);
    }

    /** The name, behind it the type if they are not the same. */
    public Component name(ItemStack item) {
        Component type = Component.translatable(item.getType().getItemTranslationKey());
        Component own = item.getData(DataComponentTypes.CUSTOM_NAME);
        return own == null ? item.effectiveName() : this.messages.text("auction.item.renamed", own, type);
    }

    /** The name with the amount. */
    public Component label(ItemStack item) {
        return label(item, item.getAmount());
    }

    private Component label(ItemStack item, int amount) {
        return this.messages.text("auction.item.label", amount, name(item));
    }

    // region Packages
    /** Short, for lists and the chat: "3 × bread, 2 × apple and 4 more". */
    public Component label(List<ItemStack> items) {
        List<Component> labels = lines(items);
        if (labels.size() <= MAX_SHORT) return list(labels);
        int shown = MAX_SHORT - 1;
        return this.messages.text("auction.package.more", list(labels.subList(0, shown)), labels.size() - shown);
    }

    /** The same things together, a line for each. */
    public List<Component> lines(List<ItemStack> items) {
        return kinds(items).stream().map(this::label).toList();
    }

    /** As a title. */
    public Component name(List<ItemStack> items) {
        int kinds = kinds(items).size();
        return kinds == 1 ? name(items.getFirst()) : this.messages.text("auction.package.name", kinds);
    }

    /** Everything about everything, for somebody who wants to buy it. */
    public List<Component> describe(List<ItemStack> items) {
        return kinds(items).stream().flatMap(item -> describe(item).stream()).toList();
    }

    /** All about one thing, and of several what they are: for somebody who knows them. */
    public List<Component> overview(List<ItemStack> items) {
        return kinds(items).size() == 1 ? describe(items) : lines(items);
    }
    // endregion

    /** Everything about one stack, a line for each. */
    public List<Component> describe(ItemStack item) {
        List<Component> facts = new ArrayList<>();
        facts.add(label(item));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return facts;
        Map<Enchantment, Integer> enchantments = new LinkedHashMap<>(meta.getEnchants());
        if (meta instanceof EnchantmentStorageMeta book) enchantments.putAll(book.getStoredEnchants());
        if (!enchantments.isEmpty()) {
            facts.add(this.messages.text(
                    "auction.item.enchantments",
                    list(enchantments.entrySet().stream()
                            .map(entry -> entry.getKey().displayName(entry.getValue()))
                            .toList())));
        }
        int durability = item.getType().getMaxDurability();
        if (durability > 0 && meta instanceof Damageable tool && tool.hasDamage()) {
            facts.add(this.messages.text("auction.item.durability", durability - tool.getDamage(), durability));
        }
        List<Component> lore = Objects.requireNonNullElse(meta.lore(), List.of());
        lore.stream().limit(MAX_LORE).forEach(facts::add);
        contents(contentsOf(item), facts);
        return facts;
    }

    /** What a crate or a shulker box holds: the same things together, in one line. */
    public void contents(List<ItemStack> items, List<Component> facts) {
        if (items.isEmpty()) return;
        List<Component> names = new ArrayList<>();
        List<ItemStack> kinds = kinds(items);
        kinds.stream().limit(MAX_CONTENTS).map(this::label).forEach(names::add);
        int more = kinds.size() - MAX_CONTENTS;
        if (more > 0) names.add(this.messages.text("auction.item.more", more));
        facts.add(this.messages.text("auction.item.contents", list(names)));
    }

    /** One stack for each kind, with the amount of all; they can be larger than the game allows. */
    private static List<ItemStack> kinds(List<ItemStack> items) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack item : items) {
            ItemStack same = kinds.stream().filter(item::isSimilar).findFirst().orElse(null);
            if (same == null) kinds.add(item.clone());
            else same.setAmount(same.getAmount() + item.getAmount());
        }
        return kinds;
    }

    private static Component list(List<Component> parts) {
        return Component.join(JoinConfiguration.commas(true), parts);
    }

    private static List<ItemStack> contentsOf(ItemStack item) {
        @Nullable ItemContainerContents box = item.getData(DataComponentTypes.CONTAINER);
        @Nullable BundleContents bundle = item.getData(DataComponentTypes.BUNDLE_CONTENTS);
        return Stream.concat(
                        box == null ? Stream.empty() : box.contents().stream(),
                        bundle == null ? Stream.empty() : bundle.contents().stream())
                .filter(inside -> !inside.isEmpty())
                .toList();
    }
}
