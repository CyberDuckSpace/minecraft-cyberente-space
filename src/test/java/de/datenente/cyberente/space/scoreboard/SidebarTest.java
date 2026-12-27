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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.missions.MissionBoard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SidebarTest {

    private static final SidebarTexts TEXTS = new SidebarTexts(TestMessages.bundled(), "space", "0.2.3", "3.1.1");
    private static final SidebarContent MOON = new SidebarContent("moon", "1.234 Space Coins", List.of());
    private static final String LOGO = "\uE001";

    private final Scoreboard board = mock();
    private final Map<String, Score> scores = new HashMap<>();
    private Sidebar sidebar;

    @BeforeEach
    void newSidebar() {
        Objective objective = mock();
        when(objective.getScore(anyString()))
                .thenAnswer(call -> this.scores.computeIfAbsent(call.getArgument(0), name -> mock(Score.class)));
        this.sidebar = new Sidebar(this.board, objective);
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    private static List<String> lines(SidebarTexts texts, SidebarContent content) {
        return texts.lines(content).stream().map(SidebarTest::plain).toList();
    }

    @Test
    void theLinesSayServerVersionsWorldAndMoney() {
        assertEquals(
                List.of("", "Server: space", "Space 0.2.3 \u00B7 Core 3.1.1", "Welt: moon", "Geld: 1.234 Space Coins"),
                lines(TEXTS, MOON));
    }

    @Test
    void unknownMoneyHasNoLineAndAServerWithoutANameIsCyberEnte() {
        SidebarTexts unnamed = new SidebarTexts(TestMessages.bundled(), "server", "0.2.3", "3.1.1");
        assertEquals(
                List.of("", "Server: CyberEnte", "Space 0.2.3 \u00B7 Core 3.1.1", "Welt: moon"),
                lines(unnamed, new SidebarContent("moon", null, List.of())));
    }

    @Test
    void anAcceptedMissionGetsALine() {
        SidebarContent content = new SidebarContent(
                "moon",
                null,
                List.of(
                        new MissionBoard.Active("Mondkristalle", 3, 8, null, null, true),
                        new MissionBoard.Active(
                                "Mondkühe",
                                0,
                                1,
                                new MissionBoard.Target(210, -95),
                                new MissionBoard.Target(0, 31),
                                false)));
        List<String> lines = lines(TEXTS, content);
        assertEquals(
                List.of(
                        "Mission: Mondkristalle 3/8",
                        "Abgabe: Missionsleiter",
                        "Mission: Mondkühe 0/1",
                        "Ziel: X 210, Z -95",
                        "Abgabe: X 0, Z 31"),
                lines.subList(lines.size() - 5, lines.size()));
    }

    @Test
    void onlyJavaPlayersGetTheLogo() {
        assertFalse(TEXTS.title(true).toString().contains(LOGO));
        assertTrue(TEXTS.title(false).toString().contains(LOGO));
        // Without the pack: the text alone, the logo is only an argument
        assertEquals("CyberEnte", plain(TEXTS.title(true)));
        assertEquals("CyberEnte", plain(TEXTS.title(false)));
    }

    @Test
    void onlyChangedLinesAreSent() {
        this.sidebar.show(MOON, TEXTS);
        assertEquals(5, this.scores.size());
        Score world = this.scores.get("line3");
        verify(world).setScore(-3);
        this.scores.values().forEach(score -> clearInvocations(score));

        this.sidebar.show(new SidebarContent("moon", "1.234 Space Coins", List.of()), TEXTS);
        this.scores.values().forEach(score -> verifyNoInteractions(score));

        this.sidebar.show(new SidebarContent("mars", "1.234 Space Coins", List.of()), TEXTS);
        verify(world).customName(any());
        verify(world, never()).setScore(anyInt());
        verifyNoInteractions(this.scores.get("line2"), this.scores.get("line4"));
    }

    @Test
    void theMoneyLineComesAndGoes() {
        this.sidebar.show(new SidebarContent("moon", null, List.of()), TEXTS);
        assertEquals(4, this.scores.size());
        this.sidebar.show(MOON, TEXTS);
        verify(this.scores.get("line4")).setScore(-4);
        this.sidebar.show(new SidebarContent("moon", null, List.of()), TEXTS);
        verify(this.board).resetScores("line4");
    }
}
