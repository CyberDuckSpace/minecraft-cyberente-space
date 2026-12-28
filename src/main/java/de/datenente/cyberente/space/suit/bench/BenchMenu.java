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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.SuitCommand;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Part;
import de.datenente.cyberente.space.suit.bench.SuitWorkshop.Result;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleItems.Kind;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The windows of the suit bench: parts of suits, the modules of a part, one module. All on the player's thread. Windows can
 * stay open for long, so every click asks again whether the player still stands there and what the suit has now.
 */
final class BenchMenu {

    private static final double REACH = 8;

    private final Messages messages;
    private final MenuDialogs dialogs;
    private final SuitWorkshop workshop;
    private final BenchCounter counter;
    private final ModuleItems modules;
    private final BooleanSupplier enabled;

    BenchMenu(
            Messages messages,
            MenuDialogs dialogs,
            SuitWorkshop workshop,
            BenchCounter counter,
            ModuleItems modules,
            BooleanSupplier enabled) {
        this.messages = messages;
        this.dialogs = dialogs;
        this.workshop = workshop;
        this.counter = counter;
        this.modules = modules;
        this.enabled = enabled;
    }

    // region Parts
    void open(Player player, Block bench) {
        this.counter.deliver(player);
        showParts(player, bench.getLocation().toCenterLocation(), null);
    }

    /** @param result of the last step, on top */
    private void showParts(Player player, Location bench, @Nullable Component result) {
        if (!isAllowed(player, bench)) return;
        List<Part> parts = this.workshop.parts(player);
        // A menu without buttons does not show its text
        if (parts.isEmpty()) {
            this.messages.send(player, "suit.bench.no-suit");
            return;
        }
        List<ActionButton> buttons = new ArrayList<>();
        for (Part part : parts) {
            ItemStack item = this.workshop.item(player, part).orElseThrow();
            Component label = this.messages.text(
                    "suit.bench.part",
                    item.effectiveName(),
                    SuitItems.modulesOf(item).size(),
                    SuitItems.slotsOf(item));
            buttons.add(this.dialogs.button(
                    label, MenuIcon.of(item), (clicker, view) -> showPart(clicker, bench, part, null)));
        }
        Component hint = this.messages.text("suit.bench.choose");
        ActionButton close =
                this.dialogs.button(this.messages.text("menu.close"), Material.BARRIER, (clicker, view) -> {});
        show(player, this.messages.text("suit.bench.title"), body(result, hint), buttons, close);
    }
    // endregion

    // region Modules
    private void showPart(Player player, Location bench, Part part, @Nullable Component result) {
        withItem(player, bench, part, item -> {
            ModuleSet present = SuitItems.modulesOf(item);
            List<ActionButton> buttons = new ArrayList<>();
            for (SuitModule module : SuitModule.of(part.piece())) {
                int level = present.level(module);
                Component name = this.messages.text(module.nameKey());
                Component label = level == 0
                        ? this.messages.text("suit.bench.module", name)
                        : this.messages.text("suit.bench.module-there", name, SuitModule.numeral(level));
                buttons.add(this.dialogs.button(
                        label,
                        ModuleItems.icon(module),
                        (clicker, view) -> showModule(clicker, bench, part, module, null)));
            }
            Component slots = this.messages.text("suit.bench.slots", present.size(), SuitItems.slotsOf(item));
            ActionButton back = back(clicker -> showParts(clicker, bench, null));
            show(player, item.effectiveName(), body(result, slots), buttons, back);
        });
    }

    private void showModule(Player player, Location bench, Part part, SuitModule module, @Nullable Component result) {
        withItem(player, bench, part, item -> {
            int level = SuitItems.modulesOf(item).level(module);
            List<ActionButton> buttons = new ArrayList<>();
            if (level < SuitModule.MAX_LEVEL) {
                Kind next = new Kind(module, level + 1);
                Component label = this.messages.text(
                        level == 0 ? "suit.bench.buy" : "suit.bench.upgrade", SuitModule.numeral(next.level()));
                buttons.add(this.dialogs.button(
                        label, Material.EMERALD, (clicker, view) -> buy(clicker, bench, part, next)));
            }
            for (int carried : this.workshop.carried(player, module)) {
                if (carried == level) continue;
                Kind kind = new Kind(module, carried);
                buttons.add(this.dialogs.button(
                        this.messages.text("suit.bench.install", SuitModule.numeral(carried)),
                        Material.ECHO_SHARD,
                        (clicker, view) -> install(clicker, bench, part, kind)));
            }
            if (level > 0) {
                buttons.add(this.dialogs.button(
                        this.messages.text("suit.bench.remove"),
                        Material.SHEARS,
                        (clicker, view) -> remove(clicker, bench, part, module)));
            }
            ActionButton back = back(clicker -> showPart(clicker, bench, part, null));
            show(player, this.messages.text(module.nameKey()), describe(module, level, result), buttons, back);
        });
    }

    /** What each level does and costs. */
    private List<DialogBody> describe(SuitModule module, int level, @Nullable Component result) {
        List<Component> lines = new ArrayList<>();
        if (result != null) lines.add(result);
        for (int each = 1; each <= SuitModule.MAX_LEVEL; each++) {
            Kind kind = new Kind(module, each);
            Component effect = this.modules.effect(kind);
            lines.add(
                    each == level
                            ? this.messages.text("suit.bench.level-there", SuitModule.numeral(each), effect)
                            : this.messages.text(
                                    "suit.bench.level", SuitModule.numeral(each), effect, this.counter.price(kind)));
        }
        return body(lines.toArray(Component[]::new));
    }
    // endregion

    // region Steps
    /** Bought modules are built in at once. If that is no longer possible they stay in the inventory. */
    private void buy(Player player, Location bench, Part part, Kind kind) {
        withItem(player, bench, part, item -> {
            Result check = this.workshop.check(item, kind);
            // Not paid for in vain
            if (check != Result.DONE) {
                showModule(player, bench, part, kind.module(), text(check, kind));
                return;
            }
            this.counter.buy(player, kind, (buyer, text, isDelivered) -> {
                // Also in the chat, where it stays
                buyer.sendMessage(text);
                // Not for somebody who has left and come back
                if (buyer != player) return;
                Component result = isDelivered ? install(player, part, kind) : text;
                showModule(player, bench, part, kind.module(), result);
            });
        });
    }

    private void install(Player player, Location bench, Part part, Kind kind) {
        withItem(
                player,
                bench,
                part,
                item -> showModule(player, bench, part, kind.module(), install(player, part, kind)));
    }

    private Component install(Player player, Part part, Kind kind) {
        Result result = this.workshop.install(player, part, kind);
        if (result != Result.DONE) return text(result, kind);
        player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.7f, 1.3f);
        return this.messages.text("suit.bench.installed", this.modules.name(kind));
    }

    private void remove(Player player, Location bench, Part part, SuitModule module) {
        withItem(player, bench, part, item -> {
            Kind kind = new Kind(module, Math.max(1, SuitItems.modulesOf(item).level(module)));
            Result result = this.workshop.remove(player, part, module);
            Component text = result == Result.DONE
                    ? this.messages.text("suit.bench.removed", this.modules.name(kind))
                    : text(result, kind);
            showModule(player, bench, part, module, text);
        });
    }

    private Component text(Result result, Kind kind) {
        return switch (result) {
            case DONE, ALREADY_THERE -> this.messages.text("suit.bench.already-there", this.modules.name(kind));
            case GONE -> this.messages.text("suit.bench.gone");
            case NO_SLOT -> this.messages.text("suit.bench.no-slot");
            case BACKPACK_FULL -> this.messages.text("suit.bench.backpack-full");
            case INVENTORY_FULL -> this.messages.text("suit.bench.full");
        };
    }
    // endregion

    // region Every click
    private void withItem(Player player, Location bench, Part part, Consumer<ItemStack> next) {
        if (!isAllowed(player, bench)) return;
        Optional<ItemStack> item = this.workshop.item(player, part);
        if (item.isPresent()) next.accept(item.get());
        else showParts(player, bench, this.messages.text("suit.bench.gone"));
    }

    private boolean isAllowed(Player player, Location bench) {
        if (!player.hasPermission(SuitCommand.PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (!this.enabled.getAsBoolean()) {
            this.messages.send(player, "suit.bench.disabled");
            return false;
        }
        boolean isNear =
                player.getWorld() == bench.getWorld() && player.getLocation().distanceSquared(bench) <= REACH * REACH;
        if (isNear && !player.isDead()) return true;
        this.messages.send(player, "suit.bench.too-far");
        return false;
    }
    // endregion

    // region Windows
    private void show(
            Player player, Component title, List<DialogBody> body, List<ActionButton> buttons, ActionButton exit) {
        this.dialogs.show(player, title, body, List.of(), buttons, MenuDialogs.COLUMNS, exit);
    }

    private ActionButton back(Consumer<Player> to) {
        return this.dialogs.button(
                this.messages.text("menu.back"), Material.ARROW, (clicker, view) -> to.accept(clicker));
    }

    private static List<DialogBody> body(@Nullable Component... lines) {
        List<DialogBody> body = new ArrayList<>();
        for (Component line : lines) {
            if (line != null) body.add(DialogBody.plainMessage(line));
        }
        return body;
    }
    // endregion
}
