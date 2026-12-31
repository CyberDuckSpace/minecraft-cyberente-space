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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.core.CyberEnteCore;
import java.util.Optional;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;

/** The duck of the bank opens what {@code /bank} of the core opens. */
public final class BankCounter {

    private static final String COMMAND = "bank";

    private final CyberEnteCore core;

    public BankCounter(CyberEnteCore core) {
        this.core = core;
    }

    /**
     * On the thread of the player.
     *
     * @return false if there is no money or no bank, or not for them: then the duck only says something
     */
    public boolean open(Player player) {
        Optional<Command> bank = this.core.getCyberEnteCommands().stream()
                .filter(command -> command.getName().equals(COMMAND))
                .filter(command -> command.testPermissionSilent(player))
                .findFirst();
        return bank.filter(command -> command.execute(player, COMMAND, new String[0]))
                .isPresent();
    }
}
