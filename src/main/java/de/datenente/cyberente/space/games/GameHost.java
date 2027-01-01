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

import de.datenente.cyberente.space.npc.NpcJob;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import org.bukkit.entity.Player;

/** Who leads to a game does it in the same way where an admin has placed him with {@code /npc create}. */
record GameHost(Game game) implements NpcJob {

    @Override
    public List<String> targets() {
        return List.of();
    }

    @Override
    public Optional<String> findTarget(String typed) {
        return typed.isBlank() ? Optional.of("") : Optional.empty();
    }

    @Override
    public void click(Player player, String target) {
        this.game.enter(player);
    }

    /** There is nothing to choose. */
    @Override
    public void choose(Player player, String target, BiPredicate<Player, String> change) {
        this.game.enter(player);
    }
}
