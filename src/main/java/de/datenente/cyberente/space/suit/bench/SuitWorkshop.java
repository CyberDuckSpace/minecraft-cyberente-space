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
import de.datenente.cyberente.space.suit.backpack.BackpackContents;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Puts modules into suits, takes them out and makes parts better. Everything is with the player and changes in one step, so
 * at every moment a module is either an item or built in. On the player's thread.
 */
final class SuitWorkshop {

    /** Places besides the slots of the inventory: what lies on the bench, and what the mouse holds. */
    static final int TRAY = -1;

    static final int CURSOR = -2;

    private final SuitItems suits;
    private final ModuleItems modules;
    private final ModuleUpgrades moduleUpgrades;
    private final BenchTray tray;
    private final List<Upgradable> upgradables;
    private final Predicate<Player> hasPack;

    /** @param upgradables all kinds of items the bench makes better */
    SuitWorkshop(
            SuitItems suits,
            ModuleItems modules,
            ModuleUpgrades moduleUpgrades,
            BenchTray tray,
            List<Upgradable> upgradables,
            Predicate<Player> hasPack) {
        this.suits = suits;
        this.modules = modules;
        this.moduleUpgrades = moduleUpgrades;
        this.tray = tray;
        this.upgradables = List.copyOf(upgradables);
        this.hasPack = hasPack;
    }

    /**
     * An item the player looks at. The menu can be old: every step reads the item again.
     *
     * @param place a slot of the inventory, also of the armor, or {@link #TRAY}
     * @param kind another item there is not meant
     */
    record Part(int place, String kind) {}

    /** What came out of a step. */
    enum Result {
        DONE,
        /** The part or what should be built in is no longer where it was. */
        GONE,
        NO_SLOT,
        ALREADY_THERE,
        /** The backpack would lose something. */
        BACKPACK_FULL,
        INVENTORY_FULL
    }

    // region Places
    @Nullable ItemStack get(Player player, int place) {
        return switch (place) {
            case TRAY -> this.tray.item(player).orElse(null);
            case CURSOR -> player.getItemOnCursor();
            default -> player.getInventory().getItem(place);
        };
    }

    void set(Player player, int place, @Nullable ItemStack item) {
        switch (place) {
            case TRAY -> this.tray.set(player, item);
            case CURSOR -> player.setItemOnCursor(item);
            default -> player.getInventory().setItem(place, item);
        }
    }

    private static boolean isWorn(Player player, int place) {
        return place >= player.getInventory().getStorageContents().length;
    }
    // endregion

    // region Looking
    /** What sort of item it is; empty if the bench can do nothing for it. */
    Optional<String> kind(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || item.getAmount() != 1) return Optional.empty();
        SuitPiece piece = SuitItems.pieceOf(item);
        return piece != null ? Optional.of(piece.id()) : upgradable(item).flatMap(upgradable -> upgradable.kind(item));
    }

    private Optional<Upgradable> upgradable(ItemStack item) {
        return this.upgradables.stream()
                .filter(upgradable -> upgradable.kind(item).isPresent())
                .findFirst();
    }

    /** The part at this place. */
    Optional<Part> part(Player player, int place) {
        return kind(get(player, place)).map(kind -> new Part(place, kind));
    }

    /** Everything the bench can work on that the player has in the inventory, worn parts first. */
    List<Part> parts(Player player) {
        List<Part> worn = new ArrayList<>();
        List<Part> carried = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            part(player, slot).ifPresent(part -> (isWorn(player, part.place()) ? worn : carried).add(part));
        }
        // The game counts the armor from the boots upwards
        List<Part> parts = new ArrayList<>(worn.reversed());
        parts.addAll(carried);
        return parts;
    }

    /** The item as it is now. */
    Optional<ItemStack> item(Player player, Part part) {
        ItemStack item = get(player, part.place());
        return kind(item).filter(part.kind()::equals).map(kind -> item);
    }

    int slotsOf(ItemStack item) {
        return this.suits.slotsOf(item);
    }

    /** The levels of a module that the player carries as items. */
    List<Integer> carried(Player player, SuitModule module) {
        List<Integer> levels = new ArrayList<>();
        for (int level = 1; level <= SuitModule.MAX_LEVEL; level++) {
            if (find(player, new Kind(module, level)) >= 0) levels.add(level);
        }
        return levels;
    }

    private static int find(Player player, Kind kind) {
        return find(
                player, item -> ModuleItems.kindOf(item).filter(kind::equals).isPresent());
    }

    /** The first slot with such an item, less than 0 without one. */
    static int find(Player player, Predicate<@Nullable ItemStack> wanted) {
        ItemStack[] items = player.getInventory().getStorageContents();
        for (int slot = 0; slot < items.length; slot++) {
            if (wanted.test(items[slot])) return slot;
        }
        return -1;
    }

    /** Whether this level could be built in; {@link Result#DONE} means yes. */
    Result check(ItemStack suit, Kind kind) {
        if (SuitItems.pieceOf(suit) != kind.module().piece()) return Result.GONE;
        ModuleSet present = SuitItems.modulesOf(suit);
        int level = present.level(kind.module());
        if (level == kind.level()) return Result.ALREADY_THERE;
        if (level == 0 && present.size() >= slotsOf(suit)) return Result.NO_SLOT;
        boolean isSmaller = kind.level() < level;
        if (kind.module() == SuitModule.BACKPACK && isSmaller && !BackpackContents.fitsInto(suit, kind.level())) {
            return Result.BACKPACK_FULL;
        }
        return Result.DONE;
    }
    // endregion

    // region Modules
    /** Builds in a module from the inventory. Another level of it comes back as item. */
    Result install(Player player, Part part, Kind kind) {
        int slot = find(player, kind);
        return slot < 0 ? Result.GONE : install(player, part, kind, slot);
    }

    /** @param from the place of the module */
    Result install(Player player, Part part, Kind kind, int from) {
        ItemStack suit = item(player, part).orElse(null);
        if (suit == null
                || ModuleItems.kindOf(get(player, from)).filter(kind::equals).isEmpty()) return Result.GONE;
        Result check = check(suit, kind);
        if (check != Result.DONE) return check;
        ModuleSet present = SuitItems.modulesOf(suit);
        int before = present.level(kind.module());
        ItemStack replaced = before == 0 ? null : this.modules.create(new Kind(kind.module(), before));
        ItemStack better = this.suits.withModules(suit, present.with(kind.module(), kind.level()));
        set(player, from, replaced);
        set(player, part.place(), better);
        return Result.DONE;
    }

    /** Takes a module out. */
    Result remove(Player player, Part part, SuitModule module) {
        ItemStack suit = item(player, part).orElse(null);
        int level = SuitItems.modulesOf(suit).level(module);
        if (suit == null || level == 0) return Result.GONE;
        if (module == SuitModule.BACKPACK && BackpackContents.isLoaded(suit)) return Result.BACKPACK_FULL;
        int free = player.getInventory().firstEmpty();
        if (free < 0) return Result.INVENTORY_FULL;
        ItemStack left = this.suits.withModules(suit, SuitItems.modulesOf(suit).without(module));
        ItemStack removed = this.modules.create(new Kind(module, level));
        set(player, part.place(), left);
        set(player, free, removed);
        return Result.DONE;
    }
    // endregion

    // region Upgrades
    /** What gets better about the item itself; its modules have {@link #upgrade} each. */
    List<Upgrade> upgrades(ItemStack item) {
        return upgradable(item).map(upgradable -> upgradable.upgrades(item)).orElse(List.of());
    }

    /** Of a module that is built in. */
    Upgrade upgrade(SuitModule module) {
        return this.moduleUpgrades.upgrade(module);
    }

    /** Who looks after this upgrade of the item; empty if the item does not have it. */
    private Optional<Upgradable> upgradable(ItemStack item, Upgrade upgrade) {
        return Stream.concat(Stream.of(this.moduleUpgrades), this.upgradables.stream())
                .filter(upgradable -> upgradable.kind(item).isPresent())
                .filter(upgradable -> present(upgradable, item, upgrade).isPresent())
                .findFirst();
    }

    /** As it is for the item now: another material can go further. */
    private static Optional<Upgrade> present(Upgradable upgradable, ItemStack item, Upgrade upgrade) {
        return upgradable.upgrades(item).stream()
                .filter(present -> present.id().equals(upgrade.id()))
                .findFirst();
    }

    /** What to say when there is no next level: what the item lacks, if anything. */
    Optional<Component> limit(ItemStack item, Upgrade upgrade) {
        return upgradable(item, upgrade).flatMap(upgradable -> upgradable.limit(item, upgrade));
    }

    int level(ItemStack item, Upgrade upgrade) {
        return upgradable(item, upgrade)
                .map(upgradable -> upgradable.level(item, upgrade))
                .orElse(0);
    }

    Component effect(ItemStack item, Upgrade upgrade, int level) {
        return upgradable(item, upgrade).orElseThrow().effect(item, upgrade, level);
    }

    /** Whether the player carries what is needed for this level: it is paid already. */
    boolean hasKit(Player player, Upgrade upgrade, int level) {
        return findKit(player, upgrade, level) >= 0;
    }

    private static int findKit(Player player, Upgrade upgrade, int level) {
        return find(
                player,
                item -> UpgradeKits.of(item)
                        .filter(kit -> kit.isFor(upgrade, level))
                        .isPresent());
    }

    /** Whether the item could get this level next. */
    Result check(ItemStack item, Upgrade upgrade, int level) {
        Upgradable upgradable = upgradable(item, upgrade).orElse(null);
        if (upgradable == null) return Result.GONE;
        int present = upgradable.level(item, upgrade);
        if (present >= level) return Result.ALREADY_THERE;
        int most = present(upgradable, item, upgrade).map(Upgrade::maxLevel).orElse(0);
        return present + 1 == level && level <= most ? Result.DONE : Result.GONE;
    }

    /** Uses up the kit in the inventory. */
    Result improve(Player player, Part part, Upgrade upgrade, int level) {
        int slot = findKit(player, upgrade, level);
        if (slot < 0) return Result.GONE;
        Kit kit = UpgradeKits.of(get(player, slot)).orElseThrow();
        Result result = build(player, part, upgrade, kit);
        if (result == Result.DONE) set(player, slot, null);
        return result;
    }

    /** The level that was paid just now, without a kit in the inventory. */
    Result build(Player player, Part part, Upgrade upgrade, int level) {
        return build(player, part, upgrade, new Kit(upgrade.id(), level));
    }

    private Result build(Player player, Part part, Upgrade upgrade, Kit kit) {
        ItemStack item = item(player, part).orElse(null);
        if (item == null) return Result.GONE;
        Result check = check(item, upgrade, kit.level());
        if (check != Result.DONE) return check;
        set(player, part.place(), upgradable(item, upgrade).orElseThrow().with(item, kit));
        return Result.DONE;
    }
    // endregion

    // region Color
    boolean canBeColored(ItemStack item) {
        return SuitItems.isSuit(item) && this.suits.isCombat();
    }

    /** Of the part; if it is worn, of the whole suit. */
    Result paint(Player player, Part part, @Nullable DyeColor color) {
        if (item(player, part).filter(this::canBeColored).isEmpty()) return Result.GONE;
        List<Part> painted = !isWorn(player, part.place())
                ? List.of(part)
                : parts(player).stream()
                        .filter(other -> isWorn(player, other.place()))
                        .toList();
        for (Part each : painted) {
            ItemStack item = item(player, each).filter(SuitItems::isSuit).orElse(null);
            if (item == null) continue;
            ItemStack colored = this.suits.withColor(item, color);
            SuitItems.dress(colored, this.hasPack.test(player));
            set(player, each.place(), colored);
        }
        return Result.DONE;
    }
    // endregion

    // region Tray
    /**
     * Puts a part on the bench; what lay there takes its place.
     *
     * @param from its place
     */
    Result putDown(Player player, int from) {
        ItemStack item = get(player, from);
        if (kind(item).isEmpty()) return Result.GONE;
        ItemStack before = get(player, TRAY);
        set(player, TRAY, item);
        set(player, from, before);
        return Result.DONE;
    }

    /** Back into the inventory. */
    Result pickUp(Player player) {
        ItemStack item = get(player, TRAY);
        if (item == null) return Result.GONE;
        int free = player.getInventory().firstEmpty();
        if (free < 0) return Result.INVENTORY_FULL;
        set(player, free, item);
        set(player, TRAY, null);
        return Result.DONE;
    }
    // endregion
}
