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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ObjectiveCopyTest {

    private static final DisplaySlot SLOT = DisplaySlot.PLAYER_LIST;
    private static final Component TITLE = Component.text("Leben");

    private final Scoreboard board = mock();
    private final Objective objective = mock();

    private static ObjectiveCopy health(Map<String, Integer> scores) {
        ObjectiveCopy.Look look = new ObjectiveCopy.Look(TITLE, RenderType.HEARTS, null);
        return new ObjectiveCopy(Map.of(SLOT, new ObjectiveCopy.State(look, scores)));
    }

    private Score score(String player) {
        Score score = mock();
        when(this.objective.getScore(player)).thenReturn(score);
        return score;
    }

    @Test
    void readsOnlyWhatIsShownAndSet() {
        when(this.board.getObjective(SLOT)).thenReturn(this.objective);
        when(this.objective.displayName()).thenReturn(TITLE);
        when(this.objective.getRenderType()).thenReturn(RenderType.HEARTS);
        Score anna = score("Anna");
        when(anna.isScoreSet()).thenReturn(true);
        when(anna.getScore()).thenReturn(20);
        score("Bob");
        assertEquals(health(Map.of("Anna", 20)), ObjectiveCopy.of(this.board, List.of("Anna", "Bob")));
    }

    @Test
    void aNewScoreboardGetsTheObjective() {
        String name = ObjectiveCopy.nameOf(SLOT);
        Score anna = score("Anna");
        // Without a server there is no Criteria.DUMMY
        try (MockedStatic<Bukkit> _ = mockStatic(Bukkit.class)) {
            when(this.board.registerNewObjective(eq(name), nullable(Criteria.class), eq(TITLE), eq(RenderType.HEARTS)))
                    .thenReturn(this.objective);
            health(Map.of("Anna", 20)).applyTo(this.board, ObjectiveCopy.NONE);
        }
        verify(this.objective).setDisplaySlot(SLOT);
        verify(anna).setScore(20);
    }

    @Test
    void onlyTheDifferenceIsApplied() {
        when(this.board.getObjective(ObjectiveCopy.nameOf(SLOT))).thenReturn(this.objective);
        Score anna = score("Anna");
        Score bob = score("Bob");
        Score carl = score("Carl");
        health(Map.of("Anna", 20, "Bob", 7)).applyTo(this.board, health(Map.of("Anna", 20, "Bob", 9, "Carl", 3)));
        verify(anna, never()).setScore(anyInt());
        verify(bob).setScore(7);
        verify(carl).resetScore();
        verify(this.objective, never()).displayName(TITLE);
    }

    @Test
    void nothingIsSentWithoutAChange() {
        health(Map.of("Anna", 20)).applyTo(this.board, health(Map.of("Anna", 20)));
        verifyNoInteractions(this.board);
    }

    @Test
    void aHiddenObjectiveIsRemoved() {
        when(this.board.getObjective(ObjectiveCopy.nameOf(SLOT))).thenReturn(this.objective);
        ObjectiveCopy.NONE.applyTo(this.board, health(Map.of()));
        verify(this.objective).unregister();
    }
}
