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
package de.datenente.cyberente.space.suit.improvements;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/** Parts of combat suits get better at the suit bench. */
public final class SuitUpgrades implements Upgradable {

    /** In front of the id of an {@link Improvement}. */
    private static final String PREFIX = "suit_";

    private final Messages messages;
    private final SuitItems items;
    private final SuitRules rules;

    public SuitUpgrades(Messages messages, SuitItems items, SuitRules rules) {
        this.messages = messages;
        this.items = items;
        this.rules = rules;
    }

    @Override
    public Optional<String> kind(ItemStack item) {
        return this.rules.isCombat()
                ? Optional.ofNullable(SuitItems.pieceOf(item)).map(SuitPiece::id)
                : Optional.empty();
    }

    @Override
    public List<Upgrade> upgrades(ItemStack item) {
        SuitPiece piece = SuitItems.pieceOf(item);
        if (piece == null) return List.of();
        return Improvement.of(piece).stream()
                .map(improvement -> upgrade(item, improvement))
                .filter(upgrade -> upgrade.maxLevel() > 0)
                .toList();
    }

    /** As far as its material goes, or as it has come already. */
    private Upgrade upgrade(ItemStack item, Improvement improvement) {
        List<Price> prices = prices(improvement);
        int most = Math.max(
                SuitItems.materialOf(item).map(this.rules::maxLevel).orElse(0),
                SuitItems.improvementsOf(item).level(improvement));
        prices = prices.subList(0, Math.min(prices.size(), most));
        return new Upgrade(PREFIX + improvement.id(), improvement.nameKey(), improvement.icon(), prices);
    }

    private List<Price> prices(Improvement improvement) {
        return this.rules.improvements().get(improvement).prices();
    }

    @Override
    public Optional<Component> limit(ItemStack item, Upgrade upgrade) {
        int next = upgrade.maxLevel() + 1;
        if (next > prices(improvement(upgrade.id())).size()) return Optional.empty();
        return SuitItems.materialOf(item)
                .flatMap(material -> this.rules.betterFor(material, next))
                .map(better ->
                        this.messages.text("suit.bench.better-material", next, this.messages.text(better.nameKey())));
    }

    private static Improvement improvement(String upgrade) {
        return Improvement.valueOf(upgrade.substring(PREFIX.length()).toUpperCase(Locale.ROOT));
    }

    @Override
    public int level(ItemStack item, Upgrade upgrade) {
        return SuitItems.improvementsOf(item).level(improvement(upgrade.id()));
    }

    @Override
    public ItemStack with(ItemStack item, Kit kit) {
        return this.items.withImprovements(
                item, SuitItems.improvementsOf(item).with(improvement(kit.upgrade()), kit.level()));
    }

    @Override
    public Component effect(ItemStack item, Upgrade upgrade, int level) {
        Improvement improvement = improvement(upgrade.id());
        double value = SuitItems.materialOf(item)
                .map(material -> this.rules.value(improvement, material, level))
                .orElse(0.0);
        DecimalFormat format = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.GERMAN));
        return this.messages.text(improvement.effectKey(), format.format(value));
    }
}
