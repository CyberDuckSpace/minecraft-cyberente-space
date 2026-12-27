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

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.Test;

class TeamCopyTest {

    private static final String AFK = "afk";

    private final Scoreboard board = mock();
    private final Team team = mock();

    private static TeamCopy afk(String prefix, String... players) {
        Component text = Component.text(prefix);
        TeamCopy.Look look = new TeamCopy.Look(Component.empty(), text, Component.empty(), null, true, false, Map.of());
        return new TeamCopy(Map.of(AFK, new TeamCopy.State(look, Set.of(players))));
    }

    @Test
    void aNewScoreboardGetsTheTeams() {
        when(this.board.registerNewTeam(AFK)).thenReturn(this.team);
        afk("[AFK] ", "Anna").applyTo(this.board, TeamCopy.NONE);
        verify(this.team).prefix(Component.text("[AFK] "));
        verify(this.team).addEntry("Anna");
    }

    @Test
    void onlyTheDifferenceIsApplied() {
        when(this.board.getTeam(AFK)).thenReturn(this.team);
        when(this.team.hasEntry("Anna")).thenReturn(true);
        afk("[AFK] ", "Anna", "Bob").applyTo(this.board, afk("[AFK] ", "Anna", "Carl"));
        verify(this.team).addEntry("Bob");
        verify(this.team).removeEntry("Carl");
        verify(this.team, never()).addEntry("Anna");
        verify(this.team, never()).prefix(Component.text("[AFK] "));

        clearInvocations(this.board, this.team);
        afk("[AFK] ", "Anna").applyTo(this.board, afk("[AFK] ", "Anna"));
        verifyNoInteractions(this.board, this.team);
    }

    @Test
    void onlyCopiedTeamsAreRemoved() {
        when(this.board.getTeam(AFK)).thenReturn(this.team);
        TeamCopy.NONE.applyTo(this.board, TeamCopy.NONE);
        verify(this.team, never()).unregister();
        TeamCopy.NONE.applyTo(this.board, afk("[AFK] "));
        verify(this.team).unregister();
    }
}
