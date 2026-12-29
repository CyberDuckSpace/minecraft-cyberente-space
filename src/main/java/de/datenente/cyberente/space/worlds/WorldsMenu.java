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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The page of the quick menu with a button per loaded world: {@code /worlds tp}. */
public final class WorldsMenu {

    private final Menus menus;
    private final Messages messages;

    /** Opens the main menu. */
    private final Consumer<Player> back;

    public WorldsMenu(Menus menus, Messages messages, Consumer<Player> back) {
        this.menus = menus;
        this.messages = messages;
        this.back = back;
    }

    /** Call on the player's thread. */
    public void open(Player player) {
        List<MenuEntry> buttons = Bukkit.getWorlds().stream()
                .map(World::getName)
                .map(WorldsMenu::button)
                .toList();
        this.menus.show(
                player,
                Menu.list(this.messages.text("menu.worlds"))
                        .buttons(buttons)
                        .searchable()
                        .back(this.back)
                        .build());
    }

    private static MenuEntry button(String world) {
        return MenuEntry.of(
                Component.text(world), Material.GRASS_BLOCK, clicker -> clicker.performCommand("worlds tp " + world));
    }
}
