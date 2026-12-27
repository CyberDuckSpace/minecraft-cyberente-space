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

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.jspecify.annotations.Nullable;

/** The sidebar of one player on a scoreboard of its own. Sends only the lines that changed. */
final class Sidebar {

    private static final String OBJECTIVE = "cyberente_sidebar";
    /** Name of a line on the scoreboard; the player sees the text of the line instead. */
    private static final String ENTRY = "line";

    private final Scoreboard board;
    private final Objective objective;

    private @Nullable SidebarContent content;
    private List<Component> lines = List.of();

    Sidebar(Scoreboard board, Objective objective) {
        this.board = board;
        this.objective = objective;
    }

    /** Sets up the empty sidebar on a new scoreboard. */
    static Sidebar on(Scoreboard board, Component title) {
        Objective objective = board.registerNewObjective(OBJECTIVE, Criteria.DUMMY, title);
        objective.numberFormat(NumberFormat.blank());
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        return new Sidebar(board, objective);
    }

    Scoreboard board() {
        return this.board;
    }

    /** False once another plugin has given the player its own scoreboard, and after a rejoin. */
    boolean isShownTo(Player player) {
        return player.getScoreboard().equals(this.board);
    }

    void show(SidebarContent now, SidebarTexts texts) {
        if (now.equals(this.content)) return;
        this.content = now;
        List<Component> next = texts.lines(now);
        for (int i = 0; i < next.size(); i++) {
            boolean known = i < this.lines.size();
            if (known && this.lines.get(i).equals(next.get(i))) continue;
            Score line = this.objective.getScore(ENTRY + i);
            // The highest is on top
            if (!known) line.setScore(-i);
            line.customName(next.get(i));
        }
        for (int i = next.size(); i < this.lines.size(); i++) this.board.resetScores(ENTRY + i);
        this.lines = next;
    }
}
