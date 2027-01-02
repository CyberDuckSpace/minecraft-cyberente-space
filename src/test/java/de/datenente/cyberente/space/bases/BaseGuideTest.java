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
package de.datenente.cyberente.space.bases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.space.compass.Destination;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.junit.jupiter.api.Test;

class BaseGuideTest extends BaseFixture {

    @Test
    void theListGivesNothingAwayAboutHiddenBases() {
        this.guide.tell(this.console);
        assertFalse(everything().contains("selene"), everything());
        assertTrue(everything().endsWith("Nebenbasen: 1"), everything());
        assertEquals(
                List.of("moon_station", "base_aurora", "mars_station"),
                this.bases.known(this.player).stream().map(OfficialBase::id).toList());
    }

    @Test
    void playersGetOneMenuWithTheirDestinationMarked() {
        when(this.compass.destination(this.player))
                .thenReturn(Optional.of(new Destination(
                        Component.text("x"), this.found.place(), 30, "/bases aurora compass", () -> true)));
        List<OfficialBase> clicked = new ArrayList<>();
        this.guide.open(this.player, null, (clicker, base, back) -> clicked.add(base));
        List<MenuEntry> buttons = shown().buttons();
        assertEquals(
                List.of(false, true, false),
                buttons.stream().map(MenuEntry::chosen).toList());
        buttons.getFirst().onClick().accept(this.player, null);
        assertEquals(List.of(this.station), clicked);
    }

    @Test
    void basesOfOtherWorldsAreBehindAButton() {
        this.town = base("quakenburg", this.secondMoon, OfficialBase.Kind.TOWN, true);
        List<Consumer<Player>> back = new ArrayList<>();
        this.guide.open(this.player, null, (clicker, base, again) -> back.add(again));
        assertEquals(List.of("moon_station", "base_aurora", "Andere Welten (2)"), labels());
        assertTrue(plain(shown().texts().getFirst()).endsWith(": 1"), "the hidden one is here");
        shown().buttons().getLast().onClick().accept(this.player, null);
        List<String> others = labels();
        assertEquals(List.of("mars_station", "quakenburg"), others);
        assertTrue(shown().texts().isEmpty(), "nothing is hidden there");
        shown().buttons().getFirst().onClick().accept(this.player, null);
        shown().back().accept(this.player);
        assertEquals("moon_station", labels().getFirst());
        back.getFirst().accept(this.player);
        assertEquals(others, labels(), "back from a base of another world");
    }

    @Test
    void aWorldWithoutBasesShowsAllOthersAtOnce() {
        World lobby = world(ChunkGenerator.class);
        when(this.player.getWorld()).thenReturn(lobby);
        this.guide.open(this.player, null, (clicker, base, again) -> {});
        assertEquals(List.of("moon_station", "base_aurora", "mars_station"), labels());
    }

    /** The names on the buttons, without where they are. */
    private List<String> labels() {
        return shown().buttons().stream()
                .map(button -> plain(button.label()).replaceFirst(" \\(.* X .*", ""))
                .toList();
    }

    @Test
    void theBaseInTheWorldOfThePlayerIsMeant() {
        when(this.player.getWorld()).thenReturn(this.secondMoon);
        this.guide.show(this.player, "MOON_STATION");
        verify(this.compass)
                .give(
                        eq(this.player),
                        argThat(destination -> destination.place().equals(this.secondStation.place())));
    }

    @Test
    void hiddenBasesAreUnknown() {
        this.guide.show(this.player, "base_selene");
        this.guide.show(this.player, "base_nowhere");
        verify(this.compass, never()).give(any(), any());
        assertEquals(this.told.get(0).replace("selene", ""), this.told.get(1).replace("nowhere", ""));
    }

    @Test
    void theWayToAnotherWorldIsTold() {
        this.guide.show(this.player, "mars_station");
        verify(this.compass).give(eq(this.player), argThat(goal -> goal.place().equals(this.onMars.place())));
        assertTrue(everything().contains("/vehicle fly mars"), everything());
        assertTrue(everything().contains("/warp mars_station"), everything());
    }

    /** The menu of the ship asks instead. */
    @Test
    void aPilotNeedsNoWords() {
        when(this.compass.give(any(), any())).thenReturn(true);
        this.guide.show(this.player, "mars_station");
        assertEquals("", everything());
    }

    @Test
    void basesOfAPlanetThatIsOffAreNotShown() {
        this.isMarsOn = false;
        assertTrue(this.bases.known(this.player).stream().noneMatch(base -> base.equals(this.onMars)));
    }
}
