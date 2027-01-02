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
package de.datenente.cyberente.space.scoreboard;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.preferences.SettingStore;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.space.features.Features;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** What each player sees in his sidebar: his own choice, and for the rest what the admins have set for everybody. */
public final class SidebarChoices {

    private final SettingStore store;
    private final Features features;
    private final Menus menus;
    private final Messages messages;

    public SidebarChoices(SettingStore store, Features features, Menus menus, Messages messages) {
        this.store = store;
        this.features = features;
        this.menus = menus;
        this.messages = messages;
        for (SidebarPart part : SidebarPart.values()) store.add(part.choice());
    }

    Set<SidebarPart> of(Player player) {
        Set<SidebarPart> shown = EnumSet.noneOf(SidebarPart.class);
        for (SidebarPart part : SidebarPart.values()) if (isOn(player, part)) shown.add(part);
        return shown;
    }

    private boolean isOn(Player player, SidebarPart part) {
        return part.choice().chosen(player).orElseGet(() -> this.features.isOn(part.usual()));
    }

    // region Settings
    /**
     * For {@code /settings}.
     *
     * @param enabled whether there is a sidebar on this server
     */
    public PlayerSetting setting(Sidebars sidebars, BooleanSupplier enabled) {
        return new PlayerSetting(
                this.messages.text("scoreboard.menu.title"),
                Material.PAINTING,
                player -> state(!Sidebars.isHidden(player)),
                player -> enabled.getAsBoolean() && player.hasPermission(SidebarCommand.PERMISSION),
                (player, back) -> show(player, sidebars, back));
    }

    private void show(Player player, Sidebars sidebars, Runnable back) {
        Menu.Builder menu = Menu.list(this.messages.text("scoreboard.menu.title"))
                .oneColumn()
                .text(this.messages.text("scoreboard.menu.help"))
                .back(clicker -> back.run());
        Component all = entry(this.messages.text("scoreboard.menu.all"), !Sidebars.isHidden(player));
        menu.button(MenuEntry.of(all, Material.PAINTING, clicker -> {
            sidebars.toggle(clicker);
            show(clicker, sidebars, back);
        }));
        for (SidebarPart part : SidebarPart.values()) {
            Component label = entry(this.messages.text(part.nameKey()), isOn(player, part));
            menu.button(MenuEntry.of(label, part.icon(), clicker -> {
                this.store.choose(clicker, part.choice(), !isOn(clicker, part));
                show(clicker, sidebars, back);
            }));
        }
        boolean hasChosen = Arrays.stream(SidebarPart.values())
                .anyMatch(part -> part.choice().chosen(player).isPresent());
        if (hasChosen) {
            menu.button(MenuEntry.of(this.messages.text("scoreboard.menu.reset"), Material.PAPER, clicker -> {
                for (SidebarPart part : SidebarPart.values()) this.store.reset(clicker, part.choice());
                show(clicker, sidebars, back);
            }));
        }
        this.menus.show(player, menu.build());
    }

    private Component entry(Component name, boolean isOn) {
        return this.messages.text("scoreboard.menu.entry", name, state(isOn));
    }

    private Component state(boolean isOn) {
        return this.messages.text(isOn ? "common.on" : "common.off");
    }
    // endregion
}
