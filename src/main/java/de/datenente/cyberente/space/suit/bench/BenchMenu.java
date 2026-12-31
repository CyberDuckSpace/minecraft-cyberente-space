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

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Upgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The suit bench as lists, for everybody without the {@link BenchWindow}: parts, what is about a part, one module or
 * improvement. All on the player's thread. Lists can stay open for long, so every click asks again whether the player still
 * stands there and what the part has now.
 */
final class BenchMenu {

    private final Messages messages;
    private final Menus menus;
    private final SuitWorkshop workshop;
    private final BenchSteps steps;
    private final BenchRepairs repairs;
    private final BenchCounter counter;
    private final ModuleItems modules;
    private final BenchAccess access;

    BenchMenu(
            Messages messages,
            Menus menus,
            SuitWorkshop workshop,
            BenchSteps steps,
            BenchRepairs repairs,
            BenchCounter counter,
            ModuleItems modules,
            BenchAccess access) {
        this.messages = messages;
        this.menus = menus;
        this.workshop = workshop;
        this.steps = steps;
        this.repairs = repairs;
        this.counter = counter;
        this.modules = modules;
        this.access = access;
    }

    // region Parts
    void open(Player player, Location bench) {
        showParts(player, bench, null);
    }

    /** @param result of the last step, on top */
    private void showParts(Player player, Location bench, @Nullable Component result) {
        if (!this.access.allows(player, bench)) return;
        List<Part> parts = this.workshop.parts(player);
        // A menu without buttons does not show its text
        if (parts.isEmpty()) {
            this.messages.send(player, "suit.bench.nothing-here");
            return;
        }
        List<MenuEntry> buttons = new ArrayList<>();
        for (Part part : parts) {
            ItemStack item = this.workshop.item(player, part).orElseThrow();
            buttons.add(MenuEntry.of(label(item), MenuIcon.of(item), clicker -> showPart(clicker, bench, part, null)));
        }
        Component hint = this.messages.text("suit.bench.choose-item");
        show(player, this.messages.text("suit.bench.title"), body(result, hint), buttons, null);
    }

    /** Behind its name how many slots are used, or all levels of its values together. */
    private Component label(ItemStack item) {
        if (SuitItems.isSuit(item)) {
            return this.messages.text(
                    "suit.bench.part",
                    item.effectiveName(),
                    SuitItems.modulesOf(item).size(),
                    this.workshop.slotsOf(item));
        }
        List<Upgrade> upgrades = this.workshop.upgrades(item);
        if (upgrades.isEmpty()) return item.effectiveName();
        int levels = upgrades.stream()
                .mapToInt(upgrade -> this.workshop.level(item, upgrade))
                .sum();
        int most = upgrades.stream().mapToInt(Upgrade::maxLevel).sum();
        return this.messages.text("suit.bench.part", item.effectiveName(), levels, most);
    }

    private void showPart(Player player, Location bench, Part part, @Nullable Component result) {
        withItem(player, bench, part, item -> {
            List<MenuEntry> buttons = new ArrayList<>();
            SuitPiece piece = SuitItems.pieceOf(item);
            if (piece != null) {
                SuitModule.of(piece).forEach(module -> buttons.add(moduleButton(bench, part, item, module)));
            }
            for (Upgrade upgrade : this.workshop.upgrades(item)) {
                Component label = this.messages.text(
                        "suit.bench.upgrade-level",
                        this.messages.text(upgrade.nameKey()),
                        this.workshop.level(item, upgrade),
                        upgrade.maxLevel());
                buttons.add(MenuEntry.of(
                        label, upgrade.icon(), clicker -> showUpgrade(clicker, bench, part, upgrade, null)));
            }
            repairs(player, bench, part, item).forEach(buttons::add);
            if (this.workshop.canBeColored(item)) {
                DyeColor color = SuitItems.colorOf(item).orElse(null);
                buttons.add(MenuEntry.of(
                        BenchColors.label(this.messages, color),
                        BenchColors.icon(color),
                        clicker -> showColors(clicker, bench, part)));
            }
            // The menu would not open, and the result with it
            if (buttons.isEmpty()) {
                Component nothing = this.messages.text("battery.repair.not-needed");
                showParts(player, bench, Objects.requireNonNullElse(result, nothing));
                return;
            }
            Component slots = piece == null
                    ? null
                    : this.messages.text(
                            "suit.bench.slots", SuitItems.modulesOf(item).size(), this.workshop.slotsOf(item));
            show(
                    player,
                    item.effectiveName(),
                    body(result, slots),
                    buttons,
                    clicker -> showParts(clicker, bench, null));
        });
    }

    private Stream<MenuEntry> repairs(Player player, Location bench, Part part, ItemStack item) {
        BenchSteps.Done again = (text, isTold) -> showPart(player, bench, part, text);
        return this.repairs.offers(player, item).stream()
                .map(offer -> step(
                        this.messages.text("battery.repair.button", offer.label(), offer.price()),
                        offer.icon(),
                        bench,
                        part,
                        () -> this.repairs.repair(player, part, offer.way(), again)));
    }

    private MenuEntry moduleButton(Location bench, Part part, ItemStack item, SuitModule module) {
        int level = SuitItems.modulesOf(item).level(module);
        Component name = this.messages.text(module.nameKey());
        Component label = level == 0
                ? this.messages.text("suit.bench.module", name)
                : this.messages.text("suit.bench.module-there", name, SuitModule.numeral(level));
        return MenuEntry.of(label, ModuleItems.icon(module), clicker -> showModule(clicker, bench, part, module, null));
    }
    // endregion

    // region Modules
    private void showModule(Player player, Location bench, Part part, SuitModule module, @Nullable Component result) {
        withItem(player, bench, part, item -> {
            ModuleSet present = SuitItems.modulesOf(item);
            int level = present.level(module);
            BenchSteps.Done again = (text, isTold) -> showModule(player, bench, part, module, text);
            List<MenuEntry> buttons = new ArrayList<>();
            if (level == 0) {
                Component label = this.messages.text("suit.bench.buy", SuitModule.numeral(1));
                Kind first = new Kind(module, 1);
                buttons.add(
                        step(label, Material.EMERALD, bench, part, () -> this.steps.buy(player, part, first, again)));
            } else if (level < SuitModule.MAX_LEVEL) {
                Upgrade upgrade = this.workshop.upgrade(module);
                buttons.add(improve(player, bench, part, upgrade, level + 1, SuitModule.numeral(level + 1), again));
            }
            for (int carried : this.workshop.carried(player, module)) {
                if (carried == level) continue;
                buttons.add(step(
                        this.messages.text("suit.bench.install", SuitModule.numeral(carried)),
                        Material.ECHO_SHARD,
                        bench,
                        part,
                        () -> again.accept(this.steps.install(player, part, new Kind(module, carried)), false)));
            }
            if (level > 0) {
                buttons.add(step(
                        this.messages.text("suit.bench.remove"),
                        Material.SHEARS,
                        bench,
                        part,
                        () -> again.accept(this.steps.remove(player, part, module), false)));
            }
            show(
                    player,
                    this.messages.text(module.nameKey()),
                    describe(module, level, result),
                    buttons,
                    clicker -> showPart(clicker, bench, part, null));
        });
    }

    /** The next level of something that is there already. */
    private MenuEntry improve(
            Player player, Location bench, Part part, Upgrade upgrade, int next, Object number, BenchSteps.Done done) {
        String key = this.workshop.hasKit(player, upgrade, next) ? "suit.bench.use-kit" : "suit.bench.improve";
        return step(
                this.messages.text(key, number),
                Material.EMERALD,
                bench,
                part,
                () -> this.steps.improve(player, part, upgrade, next, done));
    }

    /** What the levels do and cost, from the present one on. */
    private List<Component> describe(SuitModule module, int level, @Nullable Component result) {
        List<Component> lines = new ArrayList<>();
        lines.add(result);
        for (int each = Math.max(1, level); each <= SuitModule.MAX_LEVEL; each++) {
            Kind kind = new Kind(module, each);
            Component effect = this.modules.effect(kind);
            lines.add(
                    each == level
                            ? this.messages.text("suit.bench.level-there", SuitModule.numeral(each), effect)
                            : this.messages.text(
                                    "suit.bench.level",
                                    SuitModule.numeral(each),
                                    effect,
                                    this.counter.text(this.counter.price(kind))));
        }
        return body(lines.toArray(Component[]::new));
    }
    // endregion

    // region Improvements and color
    private void showUpgrade(Player player, Location bench, Part part, Upgrade upgrade, @Nullable Component result) {
        withItem(player, bench, part, item -> {
            int level = this.workshop.level(item, upgrade);
            List<Component> lines = new ArrayList<>();
            lines.add(result);
            // What there is and the next one: seven lines are too many
            for (int each = Math.max(1, level); each <= Math.min(level + 1, upgrade.maxLevel()); each++) {
                Component effect = this.workshop.effect(item, upgrade, each);
                lines.add(
                        each == level
                                ? this.messages.text("suit.bench.level-there", each, effect)
                                : this.messages.text(
                                        "suit.bench.level", each, effect, this.counter.text(upgrade.price(each))));
            }
            List<MenuEntry> buttons = new ArrayList<>();
            int next = level + 1;
            if (next <= upgrade.maxLevel()) {
                buttons.add(improve(
                        player,
                        bench,
                        part,
                        upgrade,
                        next,
                        next,
                        (text, isTold) -> showUpgrade(player, bench, part, upgrade, text)));
            } else {
                // A menu without buttons does not show its text
                buttons.add(MenuEntry.of(
                        this.workshop.limit(item, upgrade).orElseGet(() -> this.messages.text("suit.bench.max")),
                        upgrade.icon(),
                        clicker -> showPart(clicker, bench, part, null)));
            }
            show(
                    player,
                    this.messages.text(upgrade.nameKey()),
                    body(lines.toArray(Component[]::new)),
                    buttons,
                    clicker -> showPart(clicker, bench, part, null));
        });
    }

    private void showColors(Player player, Location bench, Part part) {
        withItem(player, bench, part, item -> {
            DyeColor present = SuitItems.colorOf(item).orElse(null);
            List<MenuEntry> buttons = BenchColors.all().stream()
                    .map(color -> color.orElse(null))
                    .map(color -> step(
                                    BenchColors.name(this.messages, color),
                                    BenchColors.icon(color),
                                    bench,
                                    part,
                                    () -> {
                                        this.workshop.paint(player, part, color);
                                        showPart(player, bench, part, null);
                                    })
                            .withChosen(color == present))
                    .toList();
            show(
                    player,
                    this.messages.text("suit.color.title"),
                    List.of(this.messages.text("suit.color.hint")),
                    buttons,
                    clicker -> showPart(clicker, bench, part, null));
        });
    }
    // endregion

    // region Every click
    private MenuEntry step(Component label, Material icon, Location bench, Part part, Runnable step) {
        return MenuEntry.of(label, icon, clicker -> withItem(clicker, bench, part, item -> step.run()));
    }

    private void withItem(Player player, Location bench, Part part, Consumer<ItemStack> next) {
        if (!this.access.allows(player, bench)) return;
        Optional<ItemStack> item = this.workshop.item(player, part);
        if (item.isPresent()) next.accept(item.get());
        else showParts(player, bench, this.messages.text("suit.bench.gone"));
    }

    /** @param back null if there is no window before this one */
    private void show(
            Player player,
            Component title,
            List<Component> texts,
            List<MenuEntry> buttons,
            @Nullable Consumer<Player> back) {
        Menu.Builder menu = Menu.list(title).buttons(buttons);
        texts.forEach(menu::text);
        if (back != null) menu.back(back);
        this.menus.show(player, menu.build());
    }

    private static List<Component> body(@Nullable Component... lines) {
        return Stream.of(lines).filter(Objects::nonNull).toList();
    }
    // endregion
}
