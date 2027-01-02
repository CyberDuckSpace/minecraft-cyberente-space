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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.menu.AreaStyle;
import de.datenente.cyberente.menu.ExtraStyle;
import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.MenuStyle;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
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
public final class ControlMenu {

    /** More actions than this on one input have a common name: it depends on the vehicle which one it is. */
    private static final int NAMED = 2;

    private final Menus menus;
    private final Messages messages;
    private final DriverControls controls;
    private final ControlStyle style;
    private final CarViewers viewers;

    public ControlMenu(
            Menus menus, Messages messages, DriverControls controls, ControlStyle style, CarViewers viewers) {
        this.menus = menus;
        this.messages = messages;
        this.controls = controls;
        this.style = style;
        this.viewers = viewers;
    }

    /**
     * The keys of these vehicles in {@code /settings}, where the style is chosen as well.
     *
     * @param enabled whether there are such vehicles on this server
     */
    public PlayerSetting setting(ControlGroup group, Predicate<ControlGroup> enabled) {
        return new PlayerSetting(
                this.messages.text(group.nameKey()),
                group.icon(),
                player -> state(player, group),
                player -> player.hasPermission(VehicleCommand.PERMISSION) && enabled.test(group),
                (player, reopen) -> showGroup(player, group, clicker -> reopen.run()));
    }

    private Component state(Player player, ControlGroup group) {
        return this.messages.text(this.controls.of(player).isUsual(group) ? "controls.usual" : "controls.own");
    }

    /** @param groups the vehicles the player can choose keys for here */
    public void open(Player player, List<ControlGroup> groups, Consumer<Player> back) {
        Consumer<Player> again = clicker -> open(clicker, groups, back);
        AreaStyle now = this.style.chosen(player);
        Menu.Builder menu = Menu.list(this.messages.text("controls.title"))
                .oneColumn()
                .button(MenuEntry.of(
                        entry(this.messages.text("controls.style"), name(now)),
                        icon(now),
                        clicker -> showStyles(clicker, again)));
        for (ControlGroup group : groups) {
            menu.button(MenuEntry.of(
                    entry(this.messages.text(group.nameKey()), state(player, group)),
                    group.icon(),
                    clicker -> showGroup(clicker, group, again)));
        }
        this.menus.show(player, menu.back(back).build());
    }

    private Component entry(Component name, Component value) {
        return this.messages.text("controls.entry", name, value);
    }

    // region Style
    private void showStyles(Player player, Consumer<Player> back) {
        AreaStyle now = this.style.chosen(player);
        Menu.Builder menu = Menu.list(this.messages.text("controls.style")).oneColumn();
        for (AreaStyle choice : this.style.all(player)) {
            menu.button(MenuEntry.of(name(choice), icon(choice), clicker -> {
                        this.style.choose(clicker, choice);
                        back.accept(clicker);
                    })
                    .withChosen(choice.equals(now)));
        }
        this.menus.show(player, menu.back(back).build());
    }

    private Component name(AreaStyle style) {
        return switch (style) {
            case ExtraStyle bar -> bar.name();
            case MenuStyle.DIALOG -> this.messages.text("controls.style.form");
            case MenuStyle.CHEST -> this.messages.text("controls.style.chest");
            case MenuStyle.CHAT -> this.messages.text("controls.style.chat");
        };
    }

    private static MenuIcon icon(AreaStyle style) {
        return style instanceof ExtraStyle bar ? bar.icon() : MenuIcon.of(VehicleAction.MENU.icon());
    }
    // endregion

    // region Keys
    private void showGroup(Player player, ControlGroup group, Consumer<Player> back) {
        OwnControls own = this.controls.of(player);
        ControlLayout layout = own.chosen(group);
        Menu.Builder menu = Menu.list(this.messages.text(group.nameKey()));
        boolean oneItem = this.style.isOneItem(player);
        for (VehicleInput input : inputs(group, layout, oneItem, this.viewers.isBedrock(player))) {
            List<VehicleAction> actions = layout.actions().getOrDefault(input, List.of());
            Material icon =
                    actions.isEmpty() ? Material.GRAY_DYE : actions.getFirst().icon();
            menu.button(MenuEntry.of(
                    entry(name(input), what(input, actions)), icon, clicker -> showInput(clicker, group, input, back)));
        }
        if (!own.isUsual(group)) {
            menu.button(MenuEntry.of(this.messages.text("controls.reset"), Material.LAVA_BUCKET, clicker -> {
                this.controls.change(clicker, this.controls.of(clicker).reset(group));
                showGroup(clicker, group, back);
            }));
        }
        this.menus.show(player, menu.back(back).build());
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
        List<VehicleAction> now =
                this.controls.of(player).chosen(group).actions().getOrDefault(input, List.of());
        Consumer<Player> keys = clicker -> showGroup(clicker, group, back);
        Menu.Builder menu = Menu.list(name(input));
        for (VehicleAction action : group.choices()) {
            if (action == VehicleAction.NEXT && (bedrock || input.isSlot())) continue;
            menu.button(choice(this.messages.text(action.shortKey()), action.icon(), group, input, action, keys)
                    .withChosen(now.equals(List.of(action))));
        }
        String none = input == VehicleInput.RIGHT_CLICK ? "controls.action.chosen" : "controls.action.none";
        menu.button(choice(this.messages.text(none), Material.GRAY_DYE, group, input, null, keys)
                .withChosen(now.isEmpty()));
        this.menus.show(player, menu.back(keys).build());
    }

    private MenuEntry choice(
            Component label,
            Material icon,
            ControlGroup group,
            VehicleInput input,
            @Nullable VehicleAction action,
            Consumer<Player> keys) {
        return MenuEntry.of(label, icon, clicker -> {
            this.controls.change(clicker, this.controls.of(clicker).with(group, input, action));
            keys.accept(clicker);
        });
    }
    // endregion
}
