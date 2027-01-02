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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.warps.Warp;
import de.datenente.cyberente.warps.Warps;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BaseActionsTest extends BaseFixture {

    final Features features = mock();
    final StationZone zone = mock();
    final Warps warps = mock();
    final Set<Feature> on = EnumSet.allOf(Feature.class);
    final Set<OfficialBase> shops = new HashSet<>();
    final List<String> ran = new ArrayList<>();
    List<Component> games = List.of();
    boolean hasWarps = true;

    final BaseExtra extra = new BaseExtra() {
        @Override
        public String base() {
            return "quakenburg";
        }

        @Override
        public List<MenuEntry> buttons(Player player, Consumer<Player> back) {
            return List.of(MenuEntry.of(Component.text("Extra"), Material.FEATHER, back));
        }

        @Override
        public List<String> words(CommandSender sender) {
            return List.of("tour", "guide on");
        }

        @Override
        public boolean run(Player player, List<String> words) {
            return words.getFirst().equals("tour") && BaseActionsTest.this.ran.addAll(words);
        }
    };

    final BaseActions actions = new BaseActions(
            TestMessages.bundled(),
            this.bases,
            this.guide,
            new BaseMenu(
                    TestMessages.bundled(),
                    this.menus,
                    this.guide,
                    new BaseFacilities(
                            TestMessages.bundled(),
                            this.features,
                            this.zone,
                            this.directory,
                            new BaseOffers(
                                    base -> Optional.of(base)
                                            .filter(this.shops::contains)
                                            .map(sold -> buyer -> this.ran.add("shop " + sold.id())),
                                    area -> List.of(Component.text("Luna")),
                                    () -> this.games),
                            new PlacedThings(mock())),
                    new BaseMenu.Travel(this.warps, () -> this.hasWarps),
                    this.extra));

    @BeforeEach
    void everythingIsThere() {
        when(this.features.isOn(any())).thenAnswer(call -> this.on.contains(call.<Feature>getArgument(0)));
        when(this.directory.airfield(any())).thenReturn(new Airfield(List.of(), Optional.empty()));
        when(this.zone.stationAt(any())).thenReturn(Optional.empty());
        when(this.player.hasPermission("cyberente.warp")).thenReturn(true);
        when(this.player.hasPermission("cyberente.shop")).thenReturn(true);
        when(this.warps.find(any())).thenReturn(Optional.of(mock(Warp.class)));
    }

    /** With these blocks. */
    void isBuiltOf(Material... blocks) {
        StationZone.Station station = new StationZone.Station(null, null);
        when(this.zone.stationAt(any())).thenReturn(Optional.of(station));
        when(this.zone.materials(station)).thenReturn(Set.of(blocks));
    }

    String texts() {
        return shown().texts().stream().map(BaseFixture::plain).collect(Collectors.joining("\n"));
    }

    List<String> buttons() {
        return shown().buttons().stream().map(button -> plain(button.label())).toList();
    }

    void click(String label) {
        shown().buttons().stream()
                .filter(button -> plain(button.label()).equals(label))
                .findFirst()
                .orElseThrow()
                .onClick()
                .accept(this.player, null);
    }

    void open(String base) {
        this.actions.run(this.player, base, List.of());
    }

    @Test
    void aMenuTellsWhatTheBaseIsAndWhereItIs() {
        open("moon_station");
        assertEquals("moon_station", plain(shown().title()));
        assertTrue(texts().startsWith("Eine Raumstation mit Kuppel"), texts());
        assertTrue(texts().contains("Mond \u00B7 X 700, Z -300"), texts());
        assertEquals(List.of("Kompass dorthin", "Warp dorthin"), buttons());
    }

    @Test
    void sideBasesShareTheTextOfTheirPlanet() {
        open("aurora");
        assertEquals("base_aurora", plain(shown().title()));
        assertTrue(texts().startsWith("Ein Au\u00DFenposten, weit weg von der Mondstation"), texts());
    }

    @Test
    void aBaseIsFoundByItsShortNameItsWarpAndItsPlanet() {
        for (String name : List.of("aurora", "Base_Aurora")) {
            open(name);
            assertEquals("base_aurora", plain(shown().title()));
        }
        open("Mars");
        assertEquals("mars_station", plain(shown().title()));
    }

    @Test
    void oneClickSetsTheCompass() {
        open("moon");
        click("Kompass dorthin");
        verify(this.compass)
                .give(
                        eq(this.player),
                        argThat(goal -> goal.place().equals(this.station.place())
                                && goal.command().equals("/bases moon_station compass")));
    }

    @Test
    void aWordSetsTheCompassWithoutAMenu() {
        this.actions.run(this.player, "aurora", List.of("compass"));
        verify(this.compass).give(eq(this.player), argThat(goal -> goal.place().equals(this.found.place())));
        verify(this.menus, never()).show(any(), any(Menu.class));
    }

    @Test
    void theListLeadsToTheMenusAndBack() {
        this.actions.list(this.player);
        shown().buttons().getFirst().onClick().accept(this.player, null);
        assertEquals("moon_station", plain(shown().title()));
        shown().back().accept(this.player);
        assertEquals(3, shown().buttons().size());
    }

    @Test
    void whatIsMissingForAWarpIsTold() {
        when(this.warps.find("moon_station")).thenReturn(Optional.empty());
        open("moon");
        assertEquals(List.of("Kompass dorthin"), buttons());
        assertTrue(texts().contains("Der Weg dorthin ist gerade nicht offen"), texts());

        when(this.player.hasPermission("cyberente.warp")).thenReturn(false);
        open("moon");
        assertTrue(texts().contains("Du darfst keine Warps benutzen"), texts());

        this.hasWarps = false;
        open("moon");
        assertTrue(texts().contains("Warps sind hier ausgeschaltet"), texts());
    }

    @Test
    void onlyWhatIsBuiltAndSwitchedOnIsNamed() {
        isBuiltOf(Material.CHEST, Material.TRAPPED_CHEST, Material.RED_BED);
        when(this.directory.airfield(this.station))
                .thenReturn(new Airfield(List.of(this.found.place(), this.found.place()), Optional.empty()));
        this.shops.add(this.station);
        open("moon");
        assertTrue(
                texts().contains(
                                "Hier gibt es: Shop, dein Lager, Stationskiste, Betten, 2 Landepl\u00E4tze, Luft in den R\u00E4umen"),
                texts());
        assertTrue(texts().contains("Missionen bekommst du von Luna."), texts());
        click("Angebot im Shop ansehen");
        assertEquals(List.of("shop moon_station"), this.ran);
        when(this.player.hasPermission("cyberente.shop")).thenReturn(false);
        open("moon");
        assertFalse(buttons().contains("Angebot im Shop ansehen"));
        when(this.player.hasPermission("cyberente.shop")).thenReturn(true);

        this.on.removeAll(Set.of(Feature.STORAGE, Feature.STATION_CHEST, Feature.UFO, Feature.SHIPS));
        this.shops.clear();
        open("moon");
        assertTrue(texts().contains("Hier gibt es: Betten, Luft in den R\u00E4umen"), texts());
        assertFalse(buttons().contains("Angebot im Shop ansehen"));
    }

    @Test
    void theTownHasMore() {
        this.town = base("quakenburg", this.secondMoon, OfficialBase.Kind.TOWN, true);
        this.shops.add(this.town);
        open("quakenburg");
        assertTrue(texts().startsWith("Die Stadt der Enten"), texts());
        assertEquals(List.of("Kompass dorthin", "Warp dorthin", "Angebot am Markt ansehen", "Extra"), buttons());
        this.actions.run(this.player, "quakenburg", List.of("tour"));
        assertEquals(List.of("tour"), this.ran);
        open("moon");
        assertFalse(buttons().contains("Extra"));
    }

    /** Somebody is asked to a race there. */
    @Test
    void aTownNobodyHasToldOfIsOpenForGuestsOnly() {
        this.town = base("quakenburg", this.secondMoon, OfficialBase.Kind.TOWN, true);
        this.secret.add("quakenburg");
        this.actions.run(this.player, "quakenburg", List.of());
        this.actions.run(this.player, "quakenburg", List.of(BaseGuide.COMPASS));
        assertEquals(2, this.told.size(), everything());
        assertTrue(everything().contains("kennt niemand"), everything());
        assertFalse(this.actions.suggestions(this.player, new String[] {""}).contains("quakenburg"));
        this.actions.run(this.player, "quakenburg", List.of("tour"));
        assertEquals(List.of("tour"), this.ran);
    }

    @Test
    void theSpaceStationComesFirstAndIsNoPlanet() {
        World world = world(LobbyGenerator.class);
        this.spaceStation = base("space_station", world, OfficialBase.Kind.SPACE_STATION, true);
        assertEquals(
                "space_station",
                this.actions.suggestions(this.player, new String[] {""}).getFirst());
        this.games = List.of(Component.text("Felix"), Component.text("Tilda"));
        open("space_station");
        assertTrue(texts().startsWith("Hier beginnt jede Reise"), texts());
        assertTrue(texts().contains("\u00DCber der Erde \u00B7 X 700, Z -300"), texts());
        assertTrue(texts().contains("Hier gibt es: 4 Landepl\u00E4tze"), texts());
        assertTrue(texts().contains("Missionen bekommst du von Luna."), texts());
        assertTrue(texts().endsWith("Zum Spielen warten hier: Felix, Tilda"), texts());
        assertFalse(texts().contains("Luft"), texts());

        this.games = List.of();
        open("lobby");
        assertEquals("space_station", plain(shown().title()));
        assertFalse(texts().contains("Zum Spielen"), texts());

        this.games = List.of(Component.text("Felix"));
        open("moon");
        assertFalse(texts().contains("Zum Spielen"), texts());

        this.spaceStation = null;
        this.actions.run(this.player, "space_station", List.of());
        assertTrue(everything().contains("space_station"), everything());
    }

    @Test
    void theTownIsThereWithoutTheBases() {
        when(this.directory.all()).thenReturn(List.of());
        this.town = base("quakenburg", this.moon, OfficialBase.Kind.TOWN, true);
        assertEquals(List.of("quakenburg"), this.actions.suggestions(this.player, new String[] {""}));
        this.town = null;
        open("quakenburg");
        assertTrue(everything().contains("quakenburg"), everything());
        verify(this.menus, never()).show(any(), any(Menu.class));
    }

    @Test
    void hiddenBasesStaySecret() {
        open("selene");
        open("nowhere");
        this.actions.run(this.player, "selene", List.of("compass"));
        verify(this.menus, never()).show(any(), any(Menu.class));
        verify(this.compass, never()).give(any(), any());
        assertEquals(this.told.get(0).replace("selene", ""), this.told.get(1).replace("nowhere", ""));
        assertEquals(
                List.of("moon_station", "aurora", "mars_station"),
                this.actions.suggestions(this.player, new String[] {"se"}));
        assertEquals(List.of(), this.actions.suggestions(this.player, new String[] {"selene", ""}));
    }

    @Test
    void theWordsOfABaseAreSuggested() {
        this.town = base("quakenburg", this.moon, OfficialBase.Kind.TOWN, true);
        assertEquals(
                List.of("quakenburg compass", "quakenburg tour", "quakenburg guide on"),
                this.actions.suggestions(this.player, new String[] {"quakenburg", ""}));
        assertEquals(List.of("aurora compass"), this.actions.suggestions(this.player, new String[] {"aurora", "c"}));
    }

    @Test
    void theConsoleGetsText() {
        isBuiltOf(Material.STONE);
        this.actions.list(this.console);
        this.actions.run(this.console, "moon", List.of());
        assertTrue(everything().contains("Eine Raumstation mit Kuppel"), everything());
        assertTrue(everything().contains("Luna"), everything());
        this.told.clear();
        this.actions.run(this.console, "moon", List.of("compass"));
        assertEquals(1, this.told.size());
        verify(this.menus, never()).show(any(), any(Menu.class));
    }
}
