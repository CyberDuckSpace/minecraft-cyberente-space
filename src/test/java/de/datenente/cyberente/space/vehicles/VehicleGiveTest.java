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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.VehicleGive.Answer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VehicleGiveTest {

    private final CarModels models = CarModels.bundled(Logger.getLogger("test"));
    private final CarGarage garage = mock(CarGarage.class);
    private final Set<Feature> on = new HashSet<>(Set.of(Feature.UFO, Feature.SHIPS));
    private VehicleCatalog catalog;

    @BeforeEach
    void setUp() {
        when(this.garage.models()).thenReturn(this.models);
        when(this.garage.isEnabled()).thenReturn(true);
        ShipHangar hangar = new ShipHangar(null, null, null, Map.of(), null, this.on::contains);
        this.catalog = new VehicleCatalog(List.of(
                new CarCategory("car", "", Material.MINECART, CarModel.Kind.CAR, this.garage, null),
                new CarCategory("boat", "", Material.OAK_BOAT, CarModel.Kind.BOAT, this.garage, null),
                new ShipCategory(hangar, null)));
    }

    @Test
    void everyModelIsInExactlyOneCategory() {
        List<String> cars = this.catalog.find("car").orElseThrow().models();
        List<String> boats = this.catalog.find("boat").orElseThrow().models();
        assertEquals(List.of("speedboat", "motorboat", "fishingboat"), boats);
        assertTrue(cars.contains("rover"));
        assertEquals(this.models.ids().size(), cars.size() + boats.size());
        assertFalse(cars.stream().anyMatch(boats::contains));
        assertEquals("boat", this.catalog.withModel("motorboat").orElseThrow().id());
        assertEquals("spaceship", this.catalog.withModel("scout").orElseThrow().id());
        assertTrue(this.catalog.withModel("plane").isEmpty());
    }

    @Test
    void spaceshipsHaveShortWords() {
        List<String> ships = List.of("ufo", "scout", "rescue", "freighter", "fighter");
        assertEquals(ships, this.catalog.find("spaceship").orElseThrow().models());
        assertEquals(ships, Arrays.stream(ShipKind.values()).map(ShipKind::word).toList());
        assertEquals(ShipKind.SCOUT, ShipKind.byWord("scout").orElseThrow());
        assertEquals(ShipKind.SCOUT, ShipKind.byWord("ship_scout").orElseThrow());
        assertTrue(ShipKind.byWord("ship").isEmpty());
    }

    @Test
    void whatIsSwitchedOffIsNotOffered() {
        this.on.remove(Feature.SHIPS);
        assertEquals(
                List.of("ufo"), this.catalog.find("spaceship").orElseThrow().models());
        this.on.clear();
        assertTrue(this.catalog.find("spaceship").isEmpty());
        when(this.garage.isEnabled()).thenReturn(false);
        assertTrue(this.catalog.offered().isEmpty());
        assertEquals(3, this.catalog.all().size());
    }

    @Test
    void onlyOpsGiveSeveralOrToOthers() {
        assertEquals(Answer.FETCH, Answer.to(false, 1, false));
        assertEquals(Answer.FORBIDDEN, Answer.to(false, 2, false));
        assertEquals(Answer.FORBIDDEN, Answer.to(false, 1, true));
        assertEquals(Answer.GIVE, Answer.to(true, 1, false));
        assertEquals(Answer.GIVE, Answer.to(true, 64, true));
    }

    @Test
    void amountsAreSmallNumbers() {
        assertEquals(1, VehicleGive.amount("1"));
        assertEquals(64, VehicleGive.amount("64"));
        for (String wrong : List.of("0", "-1", "65", "x", "", "99999999999")) {
            assertEquals(0, VehicleGive.amount(wrong), wrong);
        }
    }
}
