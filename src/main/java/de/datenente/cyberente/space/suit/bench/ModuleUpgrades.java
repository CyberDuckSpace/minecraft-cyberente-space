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
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/**
 * Built-in modules get better where they are: nothing of it gets into the inventory, and what is in a backpack stays there.
 * Paying and building in is the same as for all other upgrades.
 */
final class ModuleUpgrades implements Upgradable {

    /** In front of the id of a {@link SuitModule}. */
    private static final String PREFIX = "module_";

    private final SuitItems suits;
    private final ModuleItems modules;
    private final SuitPrices prices;

    ModuleUpgrades(SuitItems suits, ModuleItems modules, SuitPrices prices) {
        this.suits = suits;
        this.modules = modules;
        this.prices = prices;
    }

    Upgrade upgrade(SuitModule module) {
        List<Price> levels = IntStream.rangeClosed(1, SuitModule.MAX_LEVEL)
                .mapToObj(level -> this.prices.price(module, level))
                .toList();
        return new Upgrade(PREFIX + module.id(), module.nameKey(), module.icon(), levels);
    }

    /** Empty for upgrades of something else. */
    static Optional<SuitModule> module(String upgrade) {
        return upgrade.startsWith(PREFIX) ? SuitModule.find(upgrade.substring(PREFIX.length())) : Optional.empty();
    }

    @Override
    public Optional<String> kind(ItemStack item) {
        return Optional.ofNullable(SuitItems.pieceOf(item)).map(SuitPiece::id);
    }

    /** Only of what is built in. */
    @Override
    public List<Upgrade> upgrades(ItemStack item) {
        return SuitItems.modulesOf(item).modules().keySet().stream()
                .map(this::upgrade)
                .toList();
    }

    @Override
    public int level(ItemStack item, Upgrade upgrade) {
        return module(upgrade.id())
                .map(module -> SuitItems.modulesOf(item).level(module))
                .orElse(0);
    }

    @Override
    public ItemStack with(ItemStack item, Kit kit) {
        SuitModule module = module(kit.upgrade()).orElseThrow();
        return this.suits.withModules(item, SuitItems.modulesOf(item).raised(module, kit.level()));
    }

    @Override
    public Component effect(ItemStack item, Upgrade upgrade, int level) {
        return this.modules.effect(new Kind(module(upgrade.id()).orElseThrow(), level));
    }
}
