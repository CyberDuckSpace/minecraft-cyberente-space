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

import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.backpack.Backpacks;
import de.datenente.cyberente.space.suit.effects.SuitEffects;
import de.datenente.cyberente.space.suit.modules.ModuleItems;
import de.datenente.cyberente.space.suit.modules.ModuleSet;
import de.datenente.cyberente.space.suit.modules.ModuleSet.Installed;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** What the worn suit can do: backpack and scanner to use, the other modules to switch on and off. */
final class SuitMenu {

    private final Messages messages;
    private final MenuDialogs dialogs;
    private final SuitItems items;
    private final Backpacks backpacks;
    private final SuitEffects effects;
    private final BooleanSupplier enabled;

    SuitMenu(
            Messages messages,
            MenuDialogs dialogs,
            SuitItems items,
            Backpacks backpacks,
            SuitEffects effects,
            BooleanSupplier enabled) {
        this.messages = messages;
        this.dialogs = dialogs;
        this.items = items;
        this.backpacks = backpacks;
        this.effects = effects;
        this.enabled = enabled;
    }

    void open(Player player) {
        if (!isAllowed(player)) return;
        List<ActionButton> buttons = new ArrayList<>();
        worn(player).forEach((module, installed) -> buttons.add(button(module, installed)));
        // A menu without buttons does not show its text
        if (buttons.isEmpty()) {
            this.messages.send(player, "suit.menu.empty");
            return;
        }
        Component hint = this.messages.text("suit.menu.hint");
        ActionButton close =
                this.dialogs.button(this.messages.text("menu.close"), Material.BARRIER, (clicker, view) -> {});
        this.dialogs.show(
                player,
                this.messages.text("suit.menu.title"),
                List.of(DialogBody.plainMessage(hint)),
                List.of(),
                buttons,
                MenuDialogs.COLUMNS,
                close);
    }

    private ActionButton button(SuitModule module, Installed installed) {
        Component name = this.messages.text(
                "suit.module.with-level", this.messages.text(module.nameKey()), SuitModule.numeral(installed.level()));
        return switch (module) {
            case BACKPACK ->
                this.dialogs.button(
                        this.messages.text("suit.menu.open-backpack", name),
                        ModuleItems.icon(module),
                        (clicker, view) -> openBackpack(clicker));
            case SCANNER ->
                this.dialogs.button(
                        this.messages.text("suit.menu.scan", name),
                        ModuleItems.icon(module),
                        (clicker, view) -> scan(clicker));
            default ->
                this.dialogs.button(
                        this.messages.text(installed.isOn() ? "suit.menu.on" : "suit.menu.off", name),
                        ModuleItems.icon(module),
                        (clicker, view) -> {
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

    /** Remembered in the suit, in every part that has it. */
    void toggle(Player player, SuitModule module) {
        if (!isAllowed(player)) return;
        Installed installed = worn(player).get(module);
        if (installed == null || !module.isSwitchable()) {
            this.messages.send(player, "suit.toggle.none");
            return;
        }
        boolean isOn = !installed.isOn();
        for (SuitPiece piece : SuitPiece.values()) {
            ModuleSet present = worn(player, piece);
            if (present.find(module).isEmpty()) continue;
            ItemStack suit = player.getInventory().getItem(piece.equipmentSlot());
            player.getInventory()
                    .setItem(piece.equipmentSlot(), this.items.withModules(suit, present.switched(module, isOn)));
        }
        this.messages.send(player, isOn ? "suit.toggle.on" : "suit.toggle.off", this.messages.text(module.nameKey()));
    }
    // endregion

    /** The modules somebody could switch. */
    List<String> switchable(Player player) {
        return worn(player).keySet().stream()
                .filter(SuitModule::isSwitchable)
                .map(SuitModule::id)
                .toList();
    }

    /** Each module once: the higher level, and on if it is on in one of the parts. */
    private static Map<SuitModule, Installed> worn(Player player) {
        Map<SuitModule, Installed> worn = new LinkedHashMap<>();
        for (SuitPiece piece : SuitPiece.values()) {
            worn(player, piece).modules().forEach((module, installed) -> worn.merge(module, installed, SuitMenu::both));
        }
        return worn;
    }

    private static Installed both(Installed one, Installed other) {
        return new Installed(Math.max(one.level(), other.level()), one.isOn() || other.isOn());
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
