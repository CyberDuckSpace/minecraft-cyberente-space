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
package de.datenente.cyberente.space.town.workshop;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.town.goods.TownGoods;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.space.town.inventions.Invention.Ingredient;
import de.datenente.cyberente.space.town.inventions.InventionItems;
import de.datenente.cyberente.space.waiting.WaitingItems;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Builds inventions out of what the player brings. No money is in it: ingredients and invention change places in one step in
 * the same inventory, so a crash finds either the ones or the other. On the player's thread.
 */
final class InventionBench {

    private final Messages messages;
    private final TownGoods goods;
    private final InventionItems items;
    private final CreativeFree free;

    InventionBench(Messages messages, TownGoods goods, InventionItems items, CreativeFree free) {
        this.messages = messages;
        this.goods = goods;
        this.items = items;
        this.free = free;
    }

    /**
     * Something to bring.
     *
     * @param present how many of it the player has
     */
    record Need(MissionItem item, int amount, int present) {
        boolean isMet() {
            return this.present >= this.amount;
        }
    }

    /** Whether all goods for it can be bought at the moment. */
    boolean isOpen() {
        for (Invention invention : Invention.values()) {
            for (Ingredient ingredient : invention.ingredients()) {
                if (!item(ingredient).isAvailable()) return false;
            }
        }
        return true;
    }

    private MissionItem item(Ingredient ingredient) {
        return ingredient.good() != null
                ? this.goods.get(ingredient.good())
                : MissionItem.plain(Objects.requireNonNull(ingredient.material()));
    }

    List<Need> needs(Player player, Invention invention) {
        return invention.ingredients().stream()
                .map(ingredient -> {
                    MissionItem item = item(ingredient);
                    return new Need(item, ingredient.amount(), item.count(player.getInventory()));
                })
                .toList();
    }

    ItemStack picture(Invention invention) {
        return this.items.create(invention);
    }

    /** @param text what happened */
    record Result(Component text, boolean isBuilt) {}

    /** All or nothing. */
    Result build(Player player, Invention invention) {
        List<Need> needs = this.free.items(player) ? List.of() : needs(player, invention);
        List<Component> missing = needs.stream()
                .filter(need -> !need.isMet())
                .map(need -> this.messages.text(
                        "town.workshop.build.amount",
                        need.amount() - need.present(),
                        need.item().name()))
                .toList();
        if (!missing.isEmpty()) {
            Component list = Component.join(JoinConfiguration.commas(true), missing);
            return new Result(this.messages.text("town.workshop.build.missing", list), false);
        }
        if (player.getInventory().firstEmpty() < 0) {
            return new Result(this.messages.text("town.workshop.full"), false);
        }
        needs.forEach(need -> need.item().take(player.getInventory(), need.amount()));
        player.getInventory().addItem(this.items.create(invention));
        WaitingItems.save(player);
        Component name = this.messages.text(invention.nameKey());
        return new Result(this.messages.text("town.workshop.build.done", name), true);
    }
}
