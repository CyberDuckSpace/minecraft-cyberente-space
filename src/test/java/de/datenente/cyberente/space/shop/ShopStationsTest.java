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
package de.datenente.cyberente.space.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Which goods an NPC has, and what stays of the choice when a base is gone. */
class ShopStationsTest {

    private static final ShopStation MOON = ShopStation.of(Planet.MOON);
    private static final ShopStation AURORA = new ShopStation("aurora");

    private static final ShopGroup EVERYWHERE = group("everywhere", ShopStation.EVERYWHERE);
    private static final ShopGroup LOBBY = group("lobby", ShopStation.LOBBY);
    private static final ShopGroup ON_MOON = group("moon", MOON);
    private static final ShopGroup OF_AURORA = group("aurora", AURORA);

    private final BaseDirectory bases = mock();
    private final World world = mock();
    private final Location place = mock();
    private final ShopStations stations = new ShopStations(
            TestMessages.bundled(), this.bases, (sender, base) -> !base.id().equals("base_tycho_2"));

    private static ShopGroup group(String name, ShopStation... stations) {
        return new ShopGroup(name, "paper", List.of(), Set.of(stations));
    }

    @BeforeEach
    void places() {
        when(this.place.getWorld()).thenReturn(this.world);
        when(this.bases.sideBaseAt(any())).thenReturn(Optional.empty());
        when(this.bases.all())
                .thenReturn(List.of(
                        base("minecraft:moon", OfficialBase.Kind.MAIN),
                        base("base_aurora", OfficialBase.Kind.SIDE),
                        base("base_tycho_2", OfficialBase.Kind.SIDE)));
    }

    private OfficialBase base(String id, OfficialBase.Kind kind) {
        return new OfficialBase(id, Component.text(id), kind, this.place, true);
    }

    @Test
    void theCommandSuggestsStationsAndTheNamesOfTheBases() {
        assertEquals(
                List.of(
                        "all",
                        "space_station",
                        "moon",
                        "mars",
                        "earth",
                        "nether",
                        "end",
                        "verdania",
                        "quakenburg",
                        "Aurora",
                        "Tycho 2"),
                this.stations.targets());
        List<String> places = this.stations.places(mock());
        assertTrue(places.containsAll(List.of("moon", "Aurora")), places.toString());
        assertFalse(places.contains("Tycho 2"), "nobody has told him");
        for (String target : this.stations.targets()) {
            assertTrue(this.stations.findTarget(target).isPresent(), target);
        }
        for (String name : List.of("space_station", "Space_Station", "lobby")) {
            assertEquals(Optional.of("lobby"), this.stations.findTarget(name), "the saved id stays: " + name);
        }
        assertEquals(Optional.of("tycho_2"), this.stations.findTarget("tycho 2"));
        assertEquals(Optional.of("moon"), this.stations.findTarget("MOON"));
        assertEquals(Optional.of(""), this.stations.findTarget(""), "nothing is a choice, too");
        assertEquals(Optional.empty(), this.stations.findTarget("Selene"), "not built");
        assertEquals(Optional.empty(), this.stations.findTarget("other"));
    }

    @Test
    void theGoodsOfAStationCanBeLookedAt() {
        assertFalse(this.stations.places(mock()).contains("all"));
        assertEquals(Optional.of(new ShopStation("tycho_2")), this.stations.findPlace("Tycho 2"));
        assertEquals(Optional.of(MOON), this.stations.findPlace("moon"));
        for (String nothing : List.of("", "all", "Selene")) {
            assertEquals(Optional.empty(), this.stations.findPlace(nothing), nothing);
        }
        Counter counter = Counter.lookAt(MOON);
        assertFalse(counter.sells());
        assertEquals(List.of(EVERYWHERE, ON_MOON), counter.of(List.of(EVERYWHERE, LOBBY, ON_MOON, OF_AURORA)));
    }

    @Test
    void withoutAChoiceItIsTheStationAround() {
        assertEquals(ShopStation.EVERYWHERE, this.stations.of("", this.place), "no station there");
        when(this.world.getGenerator()).thenReturn(mock(MoonGenerator.class));
        assertEquals(MOON, this.stations.of("", this.place));
        OfficialBase aurora = base("base_aurora", OfficialBase.Kind.SIDE);
        when(this.bases.sideBaseAt(any())).thenReturn(Optional.of(aurora));
        assertEquals(AURORA, this.stations.of("", this.place));
    }

    @Test
    void theChoiceOutlivesTheBase() {
        when(this.bases.all()).thenReturn(List.of());
        assertEquals(AURORA, this.stations.of("aurora", this.place));
        assertEquals(ShopStation.EVERYWHERE, this.stations.of("nobody_knows", this.place), "as without a choice");
        assertEquals(ShopStation.EVERYWHERE, this.stations.of("all", this.place));
    }

    @Test
    void aBaseHasItsOwnGoodsOrThoseOfItsPlanet() {
        List<ShopGroup> all = List.of(EVERYWHERE, LOBBY, ON_MOON);
        assertEquals(List.of(EVERYWHERE, ON_MOON), ShopGroup.at(all, AURORA));
        List<ShopGroup> own = List.of(EVERYWHERE, LOBBY, ON_MOON, OF_AURORA);
        assertEquals(List.of(EVERYWHERE, OF_AURORA), ShopGroup.at(own, AURORA));
        assertEquals(List.of(EVERYWHERE, ON_MOON), ShopGroup.at(own, new ShopStation("selene")));
        assertEquals(List.of(EVERYWHERE, ON_MOON), ShopGroup.at(own, MOON));
        assertEquals(List.of(EVERYWHERE, LOBBY), ShopGroup.at(own, ShopStation.LOBBY));
        assertEquals(own, ShopGroup.at(own, ShopStation.EVERYWHERE));
    }

    @Test
    void namesAreInTheOrderOfTheMenus() {
        when(this.bases.nameOf("base_aurora")).thenReturn(Component.text("Nebenbasis Aurora"));
        assertEquals("überall", names(Set.of(ShopStation.EVERYWHERE)));
        assertEquals("überall", names(Set.copyOf(ShopStation.MAIN)));
        String moon = names(Set.of(MOON));
        assertEquals(moon + ", Nebenbasis Aurora", names(Set.of(AURORA, MOON)));
    }

    private String names(Set<ShopStation> stations) {
        return PlainTextComponentSerializer.plainText().serialize(this.stations.names(stations));
    }
}
