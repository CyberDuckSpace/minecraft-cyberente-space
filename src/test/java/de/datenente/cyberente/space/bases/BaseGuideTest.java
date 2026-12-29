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
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.menu.Menu;
import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BaseGuideTest {

    final World moon = world(MoonGenerator.class);
    final World secondMoon = world(MoonGenerator.class);
    final World mars = world(MarsGenerator.class);
    final BaseDirectory directory = mock();
    final WayCompass compass = mock();
    final Player player = mock();
    final Menus menus = mock();
    final List<String> told = new ArrayList<>();
    boolean isMarsOn = true;
    final BaseGuide guide = new BaseGuide(
            TestMessages.bundled(),
            this.menus,
            this.directory,
            this.compass,
            planet -> planet != Planet.MARS || this.isMarsOn,
            new BaseGuide.Travel(new ShipHint(TestMessages.bundled(), () -> true), () -> true));

    final OfficialBase station = base("moon_station", this.moon, OfficialBase.Kind.MAIN, true);
    final OfficialBase secondStation = base("moon_station", this.secondMoon, OfficialBase.Kind.MAIN, true);
    final OfficialBase found = base("base_aurora", this.moon, OfficialBase.Kind.SIDE, true);
    final OfficialBase hidden = base("base_selene", this.moon, OfficialBase.Kind.SIDE, false);
    final OfficialBase onMars = base("mars_station", this.mars, OfficialBase.Kind.MAIN, true);

    static World world(Class<? extends ChunkGenerator> generator) {
        World world = mock();
        ChunkGenerator terrain = mock(generator);
        when(world.getGenerator()).thenReturn(terrain);
        return world;
    }

    static OfficialBase base(String id, World world, OfficialBase.Kind kind, boolean isFound) {
        return new OfficialBase(id, Component.text(id), kind, new Location(world, 700, 80, -300), isFound);
    }

    @BeforeEach
    void bases() {
        when(this.directory.all())
                .thenReturn(List.of(this.station, this.found, this.hidden, this.secondStation, this.onMars));
        when(this.player.getWorld()).thenReturn(this.moon);
        doAnswer(call -> {
                    this.told.add(PlainTextComponentSerializer.plainText().serialize(call.getArgument(0)));
                    return null;
                })
                .when(this.player)
                .sendMessage(any(Component.class));
    }

    String everything() {
        return String.join("\n", this.told);
    }

    @Test
    void theListGivesNothingAwayAboutHiddenBases() {
        CommandSender console = mock();
        doAnswer(call -> this.told.add(PlainTextComponentSerializer.plainText().serialize(call.getArgument(0))))
                .when(console)
                .sendMessage(any(Component.class));
        this.guide.list(console);
        assertFalse(everything().contains("selene"), everything());
        assertTrue(everything().endsWith("Nebenbasen: 1"), everything());
        assertEquals(
                List.of("moon_station", "base_aurora", "mars_station"),
                this.guide.known(this.player).stream().map(OfficialBase::id).toList());
    }

    @Test
    void playersGetOneMenuWithTheirDestinationMarked() {
        when(this.compass.destination(this.player))
                .thenReturn(Optional.of(new Destination(
                        Component.text("x"), this.found.place(), 30, "/bases base_aurora", () -> true)));
        ArgumentCaptor<Menu> shown = ArgumentCaptor.forClass(Menu.class);
        this.guide.list(this.player);
        verify(this.menus).show(eq(this.player), shown.capture());
        List<MenuEntry> buttons = shown.getValue().buttons();
        assertEquals(
                List.of(false, true, false),
                buttons.stream().map(MenuEntry::chosen).toList());
        buttons.getFirst().onClick().accept(this.player, null);
        verify(this.compass).give(eq(this.player), argThat(goal -> goal.place().equals(this.station.place())));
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
        assertTrue(this.guide.known(this.player).stream().noneMatch(base -> base.equals(this.onMars)));
    }
}
