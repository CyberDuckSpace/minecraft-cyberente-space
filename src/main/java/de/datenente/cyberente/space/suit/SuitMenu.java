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
package de.datenente.cyberente.space.suit;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.backpack.Backpacks;
import de.datenente.cyberente.space.suit.effects.SuitEffects;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.ModuleSet.Installed;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** What the worn suit can do: backpack and scanner to use, the other modules to switch on and off. */
final class SuitMenu {

    private final Messages messages;
    private final Menus menus;
    private final SuitItems items;
    private final Backpacks backpacks;
    private final SuitEffects effects;
    private final BooleanSupplier enabled;

    SuitMenu(
            Messages messages,
            Menus menus,
            SuitItems items,
            Backpacks backpacks,
            SuitEffects effects,
            BooleanSupplier enabled) {
        this.messages = messages;
        this.menus = menus;
        this.items = items;
        this.backpacks = backpacks;
        this.effects = effects;
        this.enabled = enabled;
    }

    void open(Player player) {
        if (!isAllowed(player)) return;
        List<MenuEntry> buttons = new ArrayList<>();
        for (SuitPiece piece : SuitPiece.values()) {
            worn(player, piece).modules().forEach((module, installed) -> buttons.add(button(module, installed)));
        }
        // A menu without buttons does not show its text
        if (buttons.isEmpty()) {
            this.messages.send(player, "suit.menu.no-modules");
            return;
        }
        this.menus.show(
                player,
                Menu.list(this.messages.text("suit.menu.title"))
                        .text(this.messages.text("suit.menu.hint"))
                        .buttons(buttons)
                        .build());
    }

    private MenuEntry button(SuitModule module, Installed installed) {
        Component name = this.messages.text(
                "suit.module.with-level", this.messages.text(module.nameKey()), SuitModule.numeral(installed.level()));
        return switch (module) {
            case BACKPACK ->
                MenuEntry.of(
                        this.messages.text("suit.menu.open-backpack", name),
                        ModuleItems.icon(module),
                        clicker -> openBackpack(clicker));
            case SCANNER ->
                MenuEntry.of(
                        this.messages.text("suit.menu.scan", name), ModuleItems.icon(module), clicker -> scan(clicker));
            default ->
                MenuEntry.of(
                        this.messages.text(installed.isOn() ? "suit.menu.on" : "suit.menu.off", name),
                        ModuleItems.icon(module),
                        clicker -> {
                            toggle(clicker, module);
                            open(clicker);
                        });
        };
    }

    // region Actions
    void openBackpack(Player player) {
        if (isAllowed(player)) this.backpacks.open(player);
    }

    void scan(Player player) {
        if (isAllowed(player)) this.effects.scan(player);
    }

    /** Remembered in the suit. */
    void toggle(Player player, SuitModule module) {
        if (!isAllowed(player)) return;
        ModuleSet present = worn(player, module.piece());
        Installed installed = present.find(module).orElse(null);
        if (installed == null || !module.isSwitchable()) {
            this.messages.send(player, "suit.toggle.none");
            return;
        }
        ItemStack suit = player.getInventory().getItem(module.piece().equipmentSlot());
        boolean isOn = !installed.isOn();
        player.getInventory()
                .setItem(module.piece().equipmentSlot(), this.items.withModules(suit, present.switched(module, isOn)));
        this.messages.send(player, isOn ? "suit.toggle.on" : "suit.toggle.off", this.messages.text(module.nameKey()));
    }
    // endregion

    /** The modules somebody could switch. */
    List<String> switchable(Player player) {
        return Stream.of(SuitPiece.values())
                .flatMap(piece -> worn(player, piece).modules().keySet().stream())
                .filter(SuitModule::isSwitchable)
                .map(SuitModule::id)
                .toList();
    }

    private static ModuleSet worn(Player player, SuitPiece piece) {
        ItemStack item = player.getInventory().getItem(piece.equipmentSlot());
        return SuitItems.pieceOf(item) == piece ? SuitItems.modulesOf(item) : ModuleSet.NONE;
    }

    /** Windows can stay open for long. */
    private boolean isAllowed(Player player) {
        if (!player.hasPermission(SuitCommand.PERMISSION)) {
            this.messages.send(player, "common.no-permission");
            return false;
        }
        if (this.enabled.getAsBoolean()) return true;
        this.messages.send(player, "suit.disabled");
        return false;
    }
}
