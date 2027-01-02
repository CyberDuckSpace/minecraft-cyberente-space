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
package de.datenente.cyberente.space.games;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.rounds.RoundsModule;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** All games that can be played now; a click leads to one. On the player's thread. */
record GameMenu(Messages messages, Menus menus, List<Game> games, RoundsModule rounds) {

    void open(Player player) {
        List<Game> open =
                this.games.stream().filter(game -> game.isOpenFor(player)).toList();
        if (open.isEmpty()) {
            this.messages.send(player, "game.none-open");
            return;
        }
        Menu.Builder menu = Menu.list(this.messages.text("game.menu.title")).oneColumn();
        for (Game game : open) {
            menu.button(MenuEntry.of(game.name(), game.icon(), game::enter).withHint(game.hint()));
        }
        if (this.rounds.isOpen()) {
            menu.button(MenuEntry.of(this.messages.text("rounds.menu.button"), Material.GOLD_NUGGET, this.rounds::open)
                    .withHint(this.messages.text("rounds.menu.button-hint")));
        }
        this.menus.show(player, menu.build());
    }
}
