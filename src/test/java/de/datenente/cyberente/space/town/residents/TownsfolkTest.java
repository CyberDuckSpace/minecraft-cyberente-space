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
package de.datenente.cyberente.space.town.residents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.residents.DuckLook.Layer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TownsfolkTest {

    /** The table in {@code docs/features/duck-town.md}. */
    private static final Set<String> MODELS = Set.of(
            "duck/body",
            "duck/fridolin",
            "duck/zahnrad",
            "duck/outfit/market",
            "duck/outfit/harbour",
            "duck/outfit/mayor",
            "duck/outfit/banker",
            "duck/outfit/straw_hat",
            "duck/outfit/kerchief",
            "duck/outfit/knit_cap",
            "duck/outfit/shawl");

    /** As in {@code scripts/test_bedrock_ducks.py} of the resource pack. */
    private static final Set<String> BEDROCK_MODELS = Set.of(
            "fridolin",
            "zahnrad",
            "mayor_cream",
            "harbour_brown",
            "market_rust",
            "market_brown",
            "market_lilac",
            "market_cream",
            "banker_lilac",
            "knit_cap_brown",
            "knit_cap_slate_9a9aa5",
            "knit_cap_olive_4e9a57",
            "straw_hat_olive",
            "straw_hat_slate",
            "kerchief_slate",
            "kerchief_rust_5cb8a0",
            "kerchief_cream_4f86d9",
            "kerchief_lilac_e56fa5",
            "shawl_brown",
            "shawl_olive_d9a441",
            "shawl_slate_8a6bb8",
            "chick_lemon",
            "chick_cocoa",
            "chick_apricot");

    private static final int LONGEST = 100;

    @Test
    void twentyOneLiveThereAndEveryRoleIsTaken() {
        assertEquals(21, Townsfolk.values().length);
        Set<ResidentRole> roles = new HashSet<>();
        for (Townsfolk who : Townsfolk.values()) roles.add(who.role());
        assertEquals(Set.of(ResidentRole.values()), roles);
    }

    @ParameterizedTest
    @EnumSource(Townsfolk.class)
    void theyWearWhatThePackHas(Townsfolk who) {
        List<String> models = who.look().layers().stream().map(Layer::model).toList();
        assertTrue(MODELS.containsAll(models), models.toString());
    }

    @Test
    void bedrockHasAModelForEachOfThem() {
        Set<String> models = new HashSet<>();
        for (Townsfolk who : Townsfolk.values()) {
            models.add(who.look().bedrockName());
            who.chicks()
                    .ifPresent(
                            chicks -> models.add(DuckLook.chick(chicks.down()).bedrockName()));
        }
        assertEquals(BEDROCK_MODELS, models);
    }

    @Test
    void threeMothersHaveThreeOrFourChicksOfTheirOwnColor() {
        List<Townsfolk> mothers = Stream.of(Townsfolk.values())
                .filter(who -> who.chicks().isPresent())
                .toList();
        assertEquals(3, mothers.size());
        Set<Down> colors = new HashSet<>();
        for (Townsfolk mother : mothers) {
            Townsfolk.Chicks chicks = mother.chicks().orElseThrow();
            assertTrue(chicks.count() == 3 || chicks.count() == 4, mother.id());
            assertTrue(colors.add(chicks.down()), mother.id());
            assertTrue(mother.swims() && !mother.hasPost(), mother.id());
            assertEquals(
                    List.of("duck/chick"),
                    DuckLook.chick(chicks.down()).layers().stream()
                            .map(Layer::model)
                            .toList());
        }
    }

    @Test
    void nobodyLooksLikeSomebodyElse() {
        Set<DuckLook> looks = new HashSet<>();
        for (Townsfolk who : Townsfolk.values()) assertTrue(looks.add(who.look()), who.id());
    }

    @ParameterizedTest
    @EnumSource(Townsfolk.class)
    void sentencesAreShort(Townsfolk who) {
        Messages messages = TestMessages.bundled();
        List<String> lines = messages.rawLines(who.linesKey());
        assertTrue(!lines.isEmpty() && lines.size() <= 3, who.id());
        for (String line : lines) assertTrue(line.length() <= LONGEST, line);
    }

    // region Homes
    private static TownLayout town(Map<Kind, Integer> kinds) {
        List<Spot> spots = new ArrayList<>();
        kinds.forEach((kind, count) -> {
            for (int i = 1; i <= count; i++) spots.add(SmallTown.spot(kind + "_" + i, kind, spots.size(), 0));
        });
        return new TownLayout(50, spots, List.of());
    }

    @Test
    void everybodyHasAPlaceOfHisOwn() {
        TownLayout town = town(Map.of(
                Kind.HALL,
                1,
                Kind.WORKSHOP,
                1,
                Kind.BANK,
                1,
                Kind.TOUR,
                5,
                Kind.HARBOUR,
                3,
                Kind.STALL,
                6,
                Kind.DOOR,
                18,
                Kind.SWIM,
                1));
        Map<Townsfolk, Spot> homes = Homes.of(town);
        assertEquals(Set.of(Townsfolk.values()), homes.keySet());
        assertEquals(21, new HashSet<>(homes.values()).size());
        homes.forEach((who, home) -> assertEquals(who.base(), home.kind()));
        assertEquals("TOUR_1", homes.get(Townsfolk.FRIDOLIN).id());
    }

    @Test
    void inASmallTownTheyTakeWhatIsThere() {
        Map<Townsfolk, Spot> homes = Homes.of(town(Map.of(Kind.DOOR, 2, Kind.CROSSING, 2, Kind.SWIM, 9)));
        assertEquals(4, homes.size());
        assertTrue(homes.values().stream().noneMatch(home -> home.kind() == Kind.SWIM));
    }

    @Test
    void twoNeverGoToTheSameSpot() {
        TownLayout town = town(Map.of(Kind.DOOR, 1, Kind.CROSSING, 2));
        Spot home = town.spots(Kind.DOOR).getFirst();
        FreeSpots spots = new FreeSpots(town, Map.of(Townsfolk.PAULINE, home));
        Random random = new Random(3);
        assertEquals(Optional.empty(), spots.take(Townsfolk.NELE, Kind.DOOR, spot -> true, random));
        Spot first =
                spots.take(Townsfolk.NELE, Kind.CROSSING, spot -> true, random).orElseThrow();
        Spot second =
                spots.take(Townsfolk.IDA, Kind.CROSSING, spot -> true, random).orElseThrow();
        assertTrue(!first.equals(second));
        assertEquals(Optional.empty(), spots.take(Townsfolk.THEO, Kind.CROSSING, spot -> true, random));
        spots.leave(Townsfolk.IDA);
        assertEquals(Optional.empty(), spots.take(Townsfolk.THEO, Kind.CROSSING, first::equals, random));
        assertEquals(Optional.of(second), spots.take(Townsfolk.THEO, Kind.CROSSING, spot -> true, random));
    }
    // endregion
}
