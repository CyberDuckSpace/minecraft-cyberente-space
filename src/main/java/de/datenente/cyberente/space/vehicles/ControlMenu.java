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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.settings.PlayerSetting;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Where players choose which key and which slot does what in their vehicles. On their thread. */
final class ControlMenu {

    /** More actions than this on one input have a common name: it depends on the vehicle which one it is. */
    private static final int NAMED = 2;

    private final Menus menus;
    private final Messages messages;
    private final DriverControls controls;
    private final CarViewers viewers;
    private final Predicate<ControlGroup> enabled;

    /** @param enabled whether there are such vehicles on this server */
    ControlMenu(
            Menus menus,
            Messages messages,
            DriverControls controls,
            CarViewers viewers,
            Predicate<ControlGroup> enabled) {
        this.menus = menus;
        this.messages = messages;
        this.controls = controls;
        this.viewers = viewers;
        this.enabled = enabled;
    }

    /** The entry of {@code /settings}. */
    PlayerSetting setting() {
        return new PlayerSetting(
                this.messages.text("controls.title"),
                Material.MINECART,
                player -> bar(player, this.controls.of(player).isOneItem()),
                player -> player.hasPermission(VehicleCommand.PERMISSION)
                        && Stream.of(ControlGroup.values()).anyMatch(this.enabled),
                (player, reopen) -> open(player, clicker -> reopen.run()));
    }

    private Component bar(Player player, boolean oneItem) {
        return this.messages.text(oneItem ? "controls.bar.one-item" : "controls.bar.all");
    }

    void open(Player player, Consumer<Player> back) {
        boolean oneItem = this.controls.of(player).isOneItem();
        Menu.Builder menu = Menu.list(this.messages.text("controls.title"))
                .oneColumn()
                .button(MenuEntry.of(
                        this.messages.text("controls.entry", this.messages.text("controls.bar"), bar(player, oneItem)),
                        oneItem ? Material.WRITABLE_BOOK : Material.ITEM_FRAME,
                        clicker -> {
                            this.controls.change(
                                    clicker, this.controls.of(clicker).withOneItem(!oneItem));
                            open(clicker, back);
                        }));
        for (ControlGroup group : ControlGroup.values()) {
            if (!this.enabled.test(group)) continue;
            menu.button(MenuEntry.of(
                    this.messages.text(group.nameKey()), group.icon(), clicker -> showGroup(clicker, group, back)));
        }
        this.menus.show(player, menu.exit(this.menus.back(back)).build());
    }

    private void showGroup(Player player, ControlGroup group, Consumer<Player> back) {
        OwnControls own = this.controls.of(player);
        ControlLayout layout = own.chosen(group);
        Menu.Builder menu = Menu.list(this.messages.text(group.nameKey()));
        for (VehicleInput input : inputs(group, layout, own.isOneItem(), this.viewers.isBedrock(player))) {
            List<VehicleAction> actions = layout.actions().getOrDefault(input, List.of());
            Component label = this.messages.text("controls.entry", name(input), what(input, actions));
            Material icon =
                    actions.isEmpty() ? Material.GRAY_DYE : actions.getFirst().icon();
            menu.button(MenuEntry.of(label, icon, clicker -> showInput(clicker, group, input, back)));
        }
        if (!own.isUsual(group)) {
            menu.button(MenuEntry.of(this.messages.text("controls.reset"), Material.LAVA_BUCKET, clicker -> {
                this.controls.change(clicker, this.controls.of(clicker).reset(group));
                showGroup(clicker, group, back);
            }));
        }
        this.menus.show(
                player,
                menu.exit(this.menus.back(clicker -> open(clicker, back))).build());
    }

    /** The keys this client has, then the slots in use and one more. */
    static List<VehicleInput> inputs(ControlGroup group, ControlLayout layout, boolean oneItem, boolean bedrock) {
        int used = 0;
        for (int slot = 0; slot < VehicleInput.SLOTS.size(); slot++) {
            List<VehicleAction> actions = layout.actions().get(VehicleInput.SLOTS.get(slot));
            if (actions != null && !actions.isEmpty()) used = slot + 1;
        }
        Stream<VehicleInput> keys = group.keys().stream().filter(key -> !bedrock || key.isOnBedrock());
        Stream<VehicleInput> slots =
                oneItem ? Stream.empty() : VehicleInput.SLOTS.stream().limit(used + 1L);
        return Stream.concat(keys, slots).toList();
    }

    private Component name(VehicleInput input) {
        return this.messages.text(input.nameKey(), VehicleInput.SLOTS.indexOf(input) + 1);
    }

    private Component what(VehicleInput input, List<VehicleAction> actions) {
        if (actions.isEmpty()) {
            return this.messages.text(
                    input == VehicleInput.RIGHT_CLICK ? "controls.action.chosen" : "controls.action.none");
        }
        if (actions.size() > NAMED) return this.messages.text("controls.action.main");
        return Component.join(
                JoinConfiguration.separator(Component.text(" / ")),
                actions.stream()
                        .map(action -> this.messages.text(action.shortKey()))
                        .toList());
    }

    private void showInput(Player player, ControlGroup group, VehicleInput input, Consumer<Player> back) {
        boolean bedrock = this.viewers.isBedrock(player);
        Menu.Builder menu = Menu.list(name(input));
        for (VehicleAction action : group.choices()) {
            if (action == VehicleAction.NEXT && (bedrock || input.isSlot())) continue;
            menu.button(choice(this.messages.text(action.shortKey()), action.icon(), group, input, action, back));
        }
        String none = input == VehicleInput.RIGHT_CLICK ? "controls.action.chosen" : "controls.action.none";
        menu.button(choice(this.messages.text(none), Material.GRAY_DYE, group, input, null, back));
        this.menus.show(
                player,
                menu.exit(this.menus.back(clicker -> showGroup(clicker, group, back)))
                        .build());
    }

    private MenuEntry choice(
            Component label,
            Material icon,
            ControlGroup group,
            VehicleInput input,
            @Nullable VehicleAction action,
            Consumer<Player> back) {
        return MenuEntry.of(label, icon, clicker -> {
            this.controls.change(clicker, this.controls.of(clicker).with(group, input, action));
            showGroup(clicker, group, back);
        });
    }
}
