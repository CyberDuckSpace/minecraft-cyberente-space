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

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Something to play that players reach from the games corner, the menu and with {@code /game <word>}.
 *
 * @param command what {@code /game <word>} does; its name is the word, and who may not use it may not play
 * @param name for players
 * @param hint what it is about, in a few words
 * @param icon for menus
 * @param isOpen whether it can be played at the moment, asked again and again from any thread
 * @param entrance brings a player in, or shows what he can choose. On his thread
 * @param exit takes a player out; false if he is not in it. On his thread
 */
public record Game(
        Command command,
        Component name,
        Component hint,
        Material icon,
        BooleanSupplier isOpen,
        Consumer<Player> entrance,
        Predicate<Player> exit) {

    /** Never changes: NPCs are saved with it, {@code /npc create <word>}. */
    String word() {
        return this.command.getName();
    }

    /** Whether he sees it in the overview. */
    boolean isOpenFor(CommandSender sender) {
        return this.isOpen.getAsBoolean() && this.command.testPermissionSilent(sender);
    }

    void enter(Player player) {
        if (this.command.testPermissionSilent(player)) this.entrance.accept(player);
    }
}
