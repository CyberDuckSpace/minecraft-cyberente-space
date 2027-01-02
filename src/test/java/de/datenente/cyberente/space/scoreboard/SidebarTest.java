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
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.Way;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SidebarTest {

    private static final SidebarTexts TEXTS = new SidebarTexts(TestMessages.bundled(), "space", "0.2.3", "3.1.1");
    private static final Component MONEY = Component.text("1.234 Space Coins");
    private static final SidebarContent MOON = new SidebarContent("moon", MONEY, List.of(), null);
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
                lines(unnamed, new SidebarContent("moon", null, List.of(), null)));
    }

    @Test
    void withoutNamesOnlyTheValuesAreThere() {
        Way field = new Way.At(203, -91, "moon", Planet.MOON, null);
        MissionBoard.Active cows = new MissionBoard.Active("Mondk\u00FChe", 0, 1, field, null, null);
        SidebarContent content = new SidebarContent(
                "moon",
                MONEY,
                List.of(cows),
                new SidebarContent.Position(200, -95),
                EnumSet.complementOf(EnumSet.of(SidebarPart.NAMES)));
        assertEquals(
                List.of("", "space", "moon", "1.234 Space Coins", "Mondk\u00FChe 0/1", "noch 5 Bl\u00F6cke"),
                lines(TEXTS, content));
    }

    @Test
    void whatIsSwitchedOffHasNoLine() {
        Way field = new Way.At(203, -91, "moon", Planet.MOON, null);
        MissionBoard.Active cows = new MissionBoard.Active("Mondk\u00FChe", 0, 1, field, null, null);
        SidebarContent.Position here = new SidebarContent.Position(200, -95);
        assertEquals(
                List.of("", "Geld: 1.234 Space Coins"),
                lines(
                        TEXTS,
                        new SidebarContent(
                                "moon", MONEY, List.of(cows), here, EnumSet.of(SidebarPart.MONEY, SidebarPart.NAMES))));
        assertEquals(
                List.of("", "Mission: Mondk\u00FChe 0/1", "Ziel: X 203 (+3), Z -91 (+4)"),
                lines(
                        TEXTS,
                        new SidebarContent(
                                "moon",
                                MONEY,
                                List.of(cows),
                                here,
                                EnumSet.of(SidebarPart.MISSION, SidebarPart.NAMES))));
    }

    private static List<String> missionLines(MissionBoard.Active... missions) {
        List<String> lines = lines(
                TEXTS, new SidebarContent("moon", null, List.of(missions), new SidebarContent.Position(200, -95)));
        return lines.subList(4, lines.size());
    }

    @Test
    void anAcceptedMissionGetsALine() {
        Way field = new Way.At(210, -95, "moon", Planet.MOON, null);
        Way garage = new Way.At(0, 31, "moon", Planet.MOON, Way.Room.GARAGE);
        assertEquals(
                List.of(
                        "Mission: Mondkristalle 3/8",
                        "Abgabe: Luna",
                        "Mission: Mondkühe 0/1",
                        "Du: X 200, Z -95",
                        "Ziel: X 210 (+10), Z -95 (0)",
                        "Abgabe: X 0 (-200), Z 31 (+126)"),
                missionLines(
                        new MissionBoard.Active("Mondkristalle", 3, 8, null, new Way.By(Set.of(Leader.LUNA)), null),
                        new MissionBoard.Active("Mondkühe", 0, 1, field, garage, null)));
    }

    private static List<String> linesAt(MissionBoard.Active... missions) {
        SidebarContent content =
                new SidebarContent("moon", null, List.of(missions), new SidebarContent.Position(12, -7));
        List<String> lines = lines(TEXTS, content);
        return lines.subList(4, lines.size());
    }

    @Test
    void theOwnPositionIsOnceAboveTheFirstCoordinates() {
        Way field = new Way.At(210, -95, "moon", Planet.MOON, null);
        Way garage = new Way.At(0, 31, "moon", Planet.MOON, Way.Room.GARAGE);
        Way luna = new Way.By(Set.of(Leader.LUNA));
        MissionBoard.Active cows = new MissionBoard.Active("Mondkühe", 0, 1, field, garage, null);
        assertEquals(
                List.of(
                        "Mission: Mondkühe 0/1",
                        "Du: X 12, Z -7",
                        "Ziel: X 210 (+198), Z -95 (-88)",
                        "Abgabe: X 0 (-12), Z 31 (+38)",
                        "Mission: Mondkühe 0/1",
                        "Ziel: X 210 (+198), Z -95 (-88)",
                        "Abgabe: X 0 (-12), Z 31 (+38)"),
                linesAt(cows, cows));
        assertEquals(
                List.of("Mission: x 0/1", "Ziel: Luna", "Du: X 12, Z -7", "Abgabe: X 0 (-12), Z 31 (+38)"),
                linesAt(new MissionBoard.Active("x", 0, 1, luna, garage, null)));
    }

    @Test
    void onTheWayOutThereIsNoDelivery() {
        Way field = new Way.At(210, -95, "moon", Planet.MOON, null);
        assertEquals(
                List.of("Mission: x 0/1", "Du: X 12, Z -7", "Ziel: X 210 (+198), Z -95 (-88)"),
                linesAt(new MissionBoard.Active("x", 0, 1, field, null, null)));
    }

    /** Then walking would only send lines for nothing. */
    @Test
    void withoutCoordinatesHereThereIsNoPosition() {
        Way mars = new Way.At(100, 90, "mars", Planet.MARS, null);
        MissionBoard.Active signal = new MissionBoard.Active("Signalkette", 1, 2, mars, new Way.OnSite(), null);
        assertEquals(List.of("Mission: Signalkette 1/2", "Ziel: Mars"), linesAt(signal));
        assertEquals(List.of(), linesAt());
    }

    /** Coordinates of another world would lead to the wrong place. */
    @Test
    void anotherWorldOnlyGetsItsName() {
        Way mars = new Way.At(100, 90, "mars_one", Planet.MARS, null);
        Way elsewhere = new Way.At(1, 2, "world", null, null);
        assertEquals(
                List.of(
                        "Mission: Signalkette 1/2",
                        "Ziel: Mars",
                        "Mission: Fracht 0/1",
                        "Ziel: Ares",
                        "Abgabe: Luna",
                        "Mission: x 0/1",
                        "Ziel: world",
                        "Abgabe: Luna/Ares"),
                missionLines(
                        new MissionBoard.Active("Signalkette", 1, 2, mars, new Way.OnSite(), null),
                        new MissionBoard.Active(
                                "Fracht", 0, 1, new Way.By(Set.of(Leader.ARES)), new Way.By(Set.of(Leader.LUNA)), null),
                        new MissionBoard.Active(
                                "x", 0, 1, elsewhere, new Way.By(Set.of(Leader.ARES, Leader.LUNA)), null)));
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

        this.sidebar.show(new SidebarContent("moon", MONEY, List.of(), null), TEXTS);
        this.scores.values().forEach(score -> verifyNoInteractions(score));

        this.sidebar.show(new SidebarContent("mars", MONEY, List.of(), null), TEXTS);
        verify(world).customName(any());
        verify(world, never()).setScore(anyInt());
        verifyNoInteractions(this.scores.get("line2"), this.scores.get("line4"));
    }

    @Test
    void theMoneyLineComesAndGoes() {
        this.sidebar.show(new SidebarContent("moon", null, List.of(), null), TEXTS);
        assertEquals(4, this.scores.size());
        this.sidebar.show(MOON, TEXTS);
        verify(this.scores.get("line4")).setScore(-4);
        this.sidebar.show(new SidebarContent("moon", null, List.of(), null), TEXTS);
        verify(this.board).resetScores("line4");
    }
}
