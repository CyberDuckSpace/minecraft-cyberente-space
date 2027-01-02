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

import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.SlotPicture;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.suit.bench.BenchWindow.Cell;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.updater.Version;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Draws the {@link BenchWindow}: what the player has and what can be done with it. */
final class BenchPainter {

    /** Pale pictures in the resource pack, only for Java. */
    private static final String EMPTY = "empty_";

    private final Messages messages;
    private final SuitWorkshop workshop;
    private final BenchCounter counter;
    private final BenchRepairs repairs;
    private final ModuleItems modules;
    private final Predicate<Player> hasPack;
    private final Predicate<Version> isInPack;

    BenchPainter(
            Messages messages,
            SuitWorkshop workshop,
            BenchCounter counter,
            BenchRepairs repairs,
            ModuleItems modules,
            Predicate<Player> hasPack,
            Predicate<Version> isInPack) {
        this.messages = messages;
        this.workshop = workshop;
        this.counter = counter;
        this.repairs = repairs;
        this.modules = modules;
        this.hasPack = hasPack;
        this.isInPack = isInPack;
    }

    // region Pictures of Core
    /** The i, and what belongs on the empty tray. */
    List<SlotPicture> pictures(Player player) {
        List<MenuIcon> parts = Stream.of(SuitPiece.values())
                .map(piece -> MenuIcon.of(empty(player, piece)))
                .toList();
        return List.of(
                new SlotPicture.Info(
                        BenchWindow.INFO,
                        this.messages.text("suit.bench.title"),
                        List.of(this.messages.text("suit.window.info"))),
                new SlotPicture.Wanted(BenchWindow.TRAY, this.messages.text("suit.window.tray"), parts));
    }

    private ItemStack empty(Player player, SuitPiece piece) {
        Material usual = Material.valueOf("IRON_" + piece.name());
        return empty(player, "suit_" + piece.name().toLowerCase(Locale.ROOT), usual);
    }

    /** @param usual without the pack */
    private ItemStack empty(Player player, String name, Material usual) {
        ItemStack item = ItemStack.of(usual);
        if (this.hasPack.test(player)) item.setData(DataComponentTypes.ITEM_MODEL, SpaceKeys.of(EMPTY + name));
        return item;
    }
    // endregion

    /** Selects another part if the one of before is gone. */
    void paint(Player player, BenchWindow window) {
        Map<Integer, Cell> cells = new HashMap<>();
        Part selected = selected(player, window);
        window.select(selected);
        for (SuitPiece piece : SuitPiece.values()) {
            cells.put(BenchWindow.WORN + piece.ordinal(), worn(player, piece, selected));
        }
        this.workshop
                .part(player, SuitWorkshop.TRAY)
                .ifPresent(part -> cells.put(BenchWindow.TRAY, tray(player, part, part.equals(selected))));
        if (selected != null) {
            ItemStack item = this.workshop.item(player, selected).orElseThrow();
            modules(cells, player, selected, item);
            upgrades(cells, player, selected, item);
            repairs(cells, player, selected, item);
            if (this.workshop.canBeColored(item)) cells.put(BenchWindow.COLOR, color(selected, item));
        }
        window.show(cells);
    }

    private @Nullable Part selected(Player player, BenchWindow window) {
        Part before = window.selected();
        if (before != null && this.workshop.item(player, before).isPresent()) return before;
        return this.workshop
                .part(player, SuitWorkshop.TRAY)
                .or(() -> Stream.of(SuitPiece.values())
                        .flatMap(piece -> this.workshop.part(player, slot(player, piece)).stream())
                        .findFirst())
                .orElse(null);
    }

    /** In the inventory; the game counts the armor from the boots upwards. */
    static int slot(Player player, SuitPiece piece) {
        int storage = player.getInventory().getStorageContents().length;
        return storage + SuitPiece.values().length - 1 - piece.ordinal();
    }

    // region Parts
    private Cell worn(Player player, SuitPiece piece, @Nullable Part selected) {
        Part part = this.workshop.part(player, slot(player, piece)).orElse(null);
        if (part == null) {
            Component text = this.messages.text("suit.window.not-worn", this.messages.text(piece.nameKey()));
            return new Cell(named(empty(player, piece), text, List.of()), null);
        }
        ItemStack picture = picture(this.workshop.item(player, part).orElseThrow(), part.equals(selected));
        return new Cell(picture, new BenchClick.Select(part));
    }

    private Cell tray(Player player, Part part, boolean isSelected) {
        ItemStack picture = picture(this.workshop.item(player, part).orElseThrow(), isSelected);
        return new Cell(
                withLine(picture, this.messages.text("suit.window.pick-up")),
                isSelected ? new BenchClick.PickUp() : new BenchClick.Select(part));
    }

    /** Looks like the item, but has nothing of what is saved in it. */
    private static ItemStack picture(ItemStack item, boolean isSelected) {
        ItemStack picture = ItemStack.of(item.getType());
        copy(DataComponentTypes.ITEM_MODEL, item, picture);
        copy(DataComponentTypes.CUSTOM_MODEL_DATA, item, picture);
        copy(DataComponentTypes.DYED_COLOR, item, picture);
        copy(DataComponentTypes.TRIM, item, picture);
        copy(DataComponentTypes.TOOLTIP_DISPLAY, item, picture);
        picture.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, isSelected);
        return named(picture, item.effectiveName(), Objects.requireNonNullElse(item.lore(), List.of()));
    }

    private static <T> void copy(DataComponentType.Valued<T> type, ItemStack from, ItemStack to) {
        T value = from.getData(type);
        if (value != null) to.setData(type, value);
    }
    // endregion

    // region Modules
    private void modules(Map<Integer, Cell> cells, Player player, Part part, ItemStack item) {
        SuitPiece piece = SuitItems.pieceOf(item);
        if (piece == null) return;
        ModuleSet present = SuitItems.modulesOf(item);
        boolean isFull = present.size() >= this.workshop.slotsOf(item);
        List<SuitModule> all = SuitModule.of(piece);
        for (int index = 0; index < all.size(); index++) {
            SuitModule module = all.get(index);
            int level = present.level(module);
            boolean hasPlace = level > 0 || !isFull;
            cells.put(
                    BenchWindow.MODULES + index,
                    level > 0 ? installed(player, part, new Kind(module, level)) : wanted(player, item, module));
            if (level < SuitModule.MAX_LEVEL && hasPlace) {
                cells.put(
                        BenchWindow.NEXT_LEVELS + index,
                        level == 0 ? buy(player, part, new Kind(module, 1)) : improve(player, part, item, module));
            }
        }
    }

    private Cell installed(Player player, Part part, Kind kind) {
        ItemStack picture = this.hasPack.test(player)
                ? this.modules.create(kind)
                : ItemStack.of(kind.module().icon());
        // Only a picture of it
        picture.editPersistentDataContainer(data -> List.copyOf(data.getKeys()).forEach(data::remove));
        Component text = this.messages.text("suit.window.installed", this.modules.name(kind));
        List<Component> lines = List.of(this.modules.effect(kind), this.messages.text("suit.window.remove"));
        return new Cell(named(picture, text, lines), new BenchClick.Remove(part, kind.module()));
    }

    private Cell wanted(Player player, ItemStack item, SuitModule module) {
        int size = SuitItems.modulesOf(item).size();
        int slots = this.workshop.slotsOf(item);
        Component text = size < slots
                ? this.messages.text("suit.window.put-in")
                : this.messages.text("suit.window.no-slot", size, slots);
        boolean isDrawn = module.since().map(this.isInPack::test).orElse(true);
        ItemStack picture =
                isDrawn ? empty(player, "suit_module_" + module.id(), module.icon()) : ItemStack.of(module.icon());
        return new Cell(named(picture, this.messages.text(module.nameKey()), List.of(text)), null);
    }

    private Cell buy(Player player, Part part, Kind kind) {
        Component text = this.messages.text("suit.bench.buy", SuitModule.numeral(kind.level()));
        List<Component> lines = List.of(this.modules.effect(kind), price(player, this.counter.price(kind)));
        return new Cell(named(ItemStack.of(Material.EMERALD), text, lines), new BenchClick.Buy(part, kind));
    }
    /** Of what is built in: it stays there. */
    private Cell improve(Player player, Part part, ItemStack item, SuitModule module) {
        Upgrade upgrade = this.workshop.upgrade(module);
        int next = this.workshop.level(item, upgrade) + 1;
        Component text = this.messages.text("suit.bench.improve", SuitModule.numeral(next));
        List<Component> lines = List.of(this.workshop.effect(item, upgrade, next), price(player, upgrade, next));
        return new Cell(
                named(ItemStack.of(Material.EMERALD), text, lines), new BenchClick.Improve(part, upgrade, next));
    }

    private Component price(Player player, Price price) {
        return this.messages.shownTo(player, this.messages.text("suit.window.price", this.counter.text(price)));
    }

    private Component price(Player player, Upgrade upgrade, int level) {
        return this.workshop.hasKit(player, upgrade, level)
                ? this.messages.text("suit.window.kit")
                : price(player, upgrade.price(level));
    }
    // endregion

    // region Improvements and color
    private void upgrades(Map<Integer, Cell> cells, Player player, Part part, ItemStack item) {
        List<Upgrade> upgrades = this.workshop.upgrades(item);
        for (int index = 0; index < upgrades.size(); index++) {
            cells.put(BenchWindow.UPGRADES + index, upgrade(player, part, item, upgrades.get(index)));
        }
    }

    private Cell upgrade(Player player, Part part, ItemStack item, Upgrade upgrade) {
        int level = this.workshop.level(item, upgrade);
        int next = level + 1;
        Component text = this.messages.text(
                "suit.bench.upgrade-level", this.messages.text(upgrade.nameKey()), level, upgrade.maxLevel());
        List<Component> lines = new ArrayList<>();
        if (level > 0) lines.add(this.messages.text("suit.window.now", this.workshop.effect(item, upgrade, level)));
        boolean isMax = next > upgrade.maxLevel();
        if (isMax) {
            lines.add(this.workshop.limit(item, upgrade).orElseGet(() -> this.messages.text("suit.bench.max")));
        } else {
            lines.add(this.messages.text("suit.window.next", next, this.workshop.effect(item, upgrade, next)));
            lines.add(price(player, upgrade, next));
        }
        ItemStack picture = named(ItemStack.of(upgrade.icon()), text, lines);
        return new Cell(picture, isMax ? null : new BenchClick.Improve(part, upgrade, next));
    }

    private void repairs(Map<Integer, Cell> cells, Player player, Part part, ItemStack item) {
        List<BenchRepairs.Offer> offers = this.repairs.offers(player, item);
        for (int index = 0; index < offers.size(); index++) {
            BenchRepairs.Offer offer = offers.get(index);
            ItemStack picture = named(ItemStack.of(offer.icon()), offer.label(), List.of(offer.price()));
            cells.put(BenchWindow.REPAIR + index, new Cell(picture, new BenchClick.Repair(part, offer.way())));
        }
    }

    private Cell color(Part part, ItemStack item) {
        DyeColor color = SuitItems.colorOf(item).orElse(null);
        ItemStack picture = named(
                ItemStack.of(BenchColors.icon(color)),
                BenchColors.label(this.messages, color),
                List.of(this.messages.text("suit.window.color")));
        return new Cell(picture, new BenchClick.Paint(part));
    }
    // endregion

    // region Texts
    private static ItemStack named(ItemStack picture, Component name, List<Component> lines) {
        picture.editMeta(meta -> {
            meta.customName(plain(name));
            meta.lore(lines.stream().map(BenchPainter::plain).toList());
        });
        return picture;
    }

    private static ItemStack withLine(ItemStack picture, Component line) {
        List<Component> lines = new ArrayList<>(Objects.requireNonNullElse(picture.lore(), List.of()));
        lines.add(plain(line));
        picture.lore(lines);
        return picture;
    }

    private static Component plain(Component text) {
        return text.colorIfAbsent(NamedTextColor.GRAY)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
    // endregion
}
