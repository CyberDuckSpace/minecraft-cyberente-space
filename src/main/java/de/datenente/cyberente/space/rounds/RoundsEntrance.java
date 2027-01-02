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
package de.datenente.cyberente.space.rounds;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * {@code /game <word> round}: a word below the command of a game.
 *
 * @param isOpen nobody sees it while the rounds are switched off
 * @param menu on the player's thread
 */
public record RoundsEntrance(BooleanSupplier isOpen, Consumer<Player> menu) {

    private static final String WORD = "round";

    public void addTo(LiteralArgumentBuilder<CommandSourceStack> game, Nodes nodes) {
        game.then(nodes.literal(WORD).requires(source -> this.isOpen.getAsBoolean()));
    }

    /** @return false if a player has typed something else */
    public boolean open(Player player, String[] words) {
        if (words.length != 1 || !words[0].equalsIgnoreCase(WORD) || !this.isOpen.getAsBoolean()) return false;
        this.menu.accept(player);
        return true;
    }
}
