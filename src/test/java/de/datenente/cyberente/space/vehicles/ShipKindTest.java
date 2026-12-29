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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.vehicles.RescueBoxes.Action;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

/** What is different between the kinds of spaceships. */
class ShipKindTest {

    static final ShipModels MODELS = ShipModels.bundled(Logger.getLogger(ShipKindTest.class.getName()));

    /** In the corner between the gate of a dock in the lobby and its opening, see LobbyBlueprint. */
    static final double FREE_AROUND_A_DOCK = 3.8;

    /** Free around every place on a landing pad, see PadBlueprintTest. */
    static final int FREE_AROUND_A_PAD = 3;

    // region Shape
    @Test
    void everyKindHasItsSeats() {
        Map<ShipKind, Integer> seats = Map.of(
                ShipKind.UFO, 4,
                ShipKind.SCOUT, 1,
                ShipKind.RESCUE, 6,
                ShipKind.FREIGHTER, 2,
                ShipKind.FIGHTER, 2,
                ShipKind.SPORT_PLANE, 1,
                ShipKind.TRAVEL_PLANE, 7,
                ShipKind.CARGO_PLANE, 3,
                ShipKind.COMBAT_PLANE, 2);
        for (ShipKind kind : ShipKind.values()) {
            ShipModel model = MODELS.of(kind);
            assertEquals(seats.get(kind), model.passengers().size() + 1, kind.id());
            assertEquals(kind != ShipKind.UFO, model.ring().isEmpty(), kind.id());
            assertTrue(model.hull().stream().anyMatch(ShipModel.Part::isPainted), kind.id());
        }
    }

    @Test
    void everyShipFitsOnThePadsAndDocks() {
        for (ShipKind kind : ShipKind.values()) {
            ShipModel model = MODELS.of(kind);
            assertTrue(model.ground() <= FREE_AROUND_A_PAD, kind.id());
            for (ShipModel.Part part : model.hull()) {
                double x = Math.abs(part.center().x) + part.size().x / 2;
                double z = Math.abs(part.center().z) + part.size().z / 2;
                assertTrue(Math.hypot(x, z) <= FREE_AROUND_A_DOCK, kind.id() + " " + part);
                assertTrue(part.center().y - part.size().y / 2 > -0.01, kind.id() + " " + part);
                assertTrue(part.center().y + part.size().y / 2 <= model.height() + 0.1, kind.id() + " " + part);
            }
        }
    }

    @Test
    void ridersSitInsideAndGetOutOutside() {
        for (ShipKind kind : ShipKind.values()) {
            ShipModel model = MODELS.of(kind);
            for (Vector2f place : model.passengers()) assertTrue(isInside(model, place.x, place.y), kind + " " + place);
            assertTrue(model.exits().length >= 4, kind.id());
            for (float[] exit : model.exits()) {
                assertFalse(isInside(model, exit[0], exit[1]), kind + " " + exit[0] + "/" + exit[1]);
            }
        }
    }

    static boolean isInside(ShipModel model, float x, float z) {
        return model.hull().stream()
                .anyMatch(part -> Math.abs(x - part.center().x) < part.size().x / 2
                        && Math.abs(z - part.center().z) < part.size().z / 2);
    }

    @Test
    void theSpeedsAreThoseOfThePlan() {
        assertEquals(1.8 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.SCOUT), 1e-9);
        assertEquals(0.9 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.RESCUE), 1e-9);
        assertEquals(0.6 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.FREIGHTER), 1e-9);
        assertEquals(1.3 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.FIGHTER), 1e-9);
        assertEquals(2.0 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.SPORT_PLANE), 1e-9);
        assertEquals(1.3 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.TRAVEL_PLANE), 1e-9);
        assertEquals(1.0 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.CARGO_PLANE), 1e-9);
        assertEquals(1.6 * ShipFlight.MAX_SPEED, topSpeed(ShipKind.COMBAT_PLANE), 1e-9);
    }

    static double topSpeed(ShipKind kind) {
        ShipFlight flight = new ShipFlight(0f, kind.pace());
        ShipTest.steer(flight, ShipTest.FORWARD, 400);
        assertEquals(ShipFlight.MAX_TILT, flight.tilt(), 1e-4);
        return flight.speed();
    }
    // endregion

    // region Saved data
    /** A container that keeps what is written into it. */
    @SuppressWarnings("unchecked")
    static PersistentDataContainer container() {
        Map<NamespacedKey, Object> values = new HashMap<>();
        PersistentDataContainer container = mock(PersistentDataContainer.class);
        doAnswer(call -> values.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(PersistentDataType.class), any());
        when(container.has(any(NamespacedKey.class)))
                .thenAnswer(call -> values.containsKey(call.<NamespacedKey>getArgument(0)));
        when(container.has(any(NamespacedKey.class), any(PersistentDataType.class)))
                .thenAnswer(call -> values.get(call.<NamespacedKey>getArgument(0)) != null
                        && call.<PersistentDataType<?, ?>>getArgument(1)
                                .getComplexType()
                                .isInstance(values.get(call.<NamespacedKey>getArgument(0))));
        when(container.get(any(), any(PersistentDataType.class))).thenAnswer(call -> values.get(call.getArgument(0)));
        when(container.getOrDefault(any(), any(PersistentDataType.class), any()))
                .thenAnswer(call -> values.getOrDefault(call.getArgument(0), call.getArgument(2)));
        return container;
    }

    @Test
    void everyShipIsReadAsItWasWritten() {
        for (ShipKind kind : ShipKind.values()) {
            PersistentDataContainer container = container();
            assertTrue(ShipTag.read(container).isEmpty());
            ShipTag.write(container, ShipData.of(kind));
            assertEquals(ShipData.of(kind), ShipTag.read(container).orElseThrow());
            ShipTag.write(container, ShipData.of(kind).withColor("pink"));
            assertEquals(new ShipData(kind, "pink"), ShipTag.read(container).orElseThrow());
        }
    }

    /** From the item to the root, painted there, and back into an item. */
    @Test
    void theLevelsOfTheBeamStayWithTheShip() {
        PersistentDataContainer item = container();
        ShipTag.write(item, ShipData.of(ShipKind.FREIGHTER));
        assertTrue(ShipTag.read(item).orElseThrow().beam().isNone());
        Levels levels = Levels.single(2).with(BeamBoost.DEVICE.values().getFirst(), 4);
        ShipTag.write(item, ShipTag.read(item).orElseThrow().withBeam(levels));
        PersistentDataContainer root = container();
        ShipTag.write(root, ShipTag.read(item).orElseThrow());
        ShipTag.write(root, ShipTag.read(root).orElseThrow().withColor("pink"));
        PersistentDataContainer packed = container();
        ShipTag.write(packed, ShipTag.read(root).orElseThrow());
        assertEquals(
                new ShipData(ShipKind.FREIGHTER, "pink", levels),
                ShipTag.read(packed).orElseThrow());
    }

    /** As Space 2.0 saved it: one number. */
    @Test
    void aBeamFromBeforeHasItsLevelInEverything() {
        PersistentDataContainer item = container();
        ShipTag.write(item, ShipData.of(ShipKind.UFO));
        item.set(new NamespacedKey("cyberente", "ship_beam_level"), PersistentDataType.INTEGER, 2);
        Levels levels = ShipTag.read(item).orElseThrow().beam();
        BeamBoost.DEVICE.values().forEach(value -> assertEquals(2, levels.of(value), value.id()));
    }

    /** They stand in worlds and lie in chests with nothing but this mark. */
    @Test
    void aUfoFromBeforeIsStillOne() {
        PersistentDataContainer container = container();
        container.set(new NamespacedKey("cyberente", "ufo"), PersistentDataType.BOOLEAN, true);
        ShipData ufo = ShipTag.read(container).orElseThrow();
        assertEquals(ShipKind.UFO, ufo.kind());
        assertNull(ufo.color());
        assertEquals("cyberente:ufo", ufo.itemModel());
    }

    @Test
    void anUnknownKindIsNoShip() {
        PersistentDataContainer container = container();
        container.set(new NamespacedKey("cyberente", "ship"), PersistentDataType.STRING, "ship_later");
        assertTrue(ShipTag.read(container).isEmpty());
    }

    @Test
    void theLoadComesAlong() {
        PersistentDataContainer root = container();
        PersistentDataContainer item = container();
        ShipTag.copyLoad(root, item);
        assertEquals(0, ShipTag.load(item));
        ShipTag.writeHold(root, new byte[] {1, 2, 3}, 2);
        ShipTag.copyLoad(root, item);
        assertArrayEquals(new byte[] {1, 2, 3}, ShipTag.hold(item));
        assertEquals(2, ShipTag.load(item));
        assertEquals(3, ShipTag.size(item));

        PersistentDataContainer rescue = container();
        ShipTag.writeBoxes(rescue, List.of(new byte[] {4}, new byte[] {5, 6}));
        PersistentDataContainer packed = container();
        ShipTag.copyLoad(rescue, packed);
        assertEquals(2, ShipTag.load(packed));
        assertArrayEquals(new byte[] {5, 6}, ShipTag.boxes(packed).get(1));
        assertEquals(3, ShipTag.size(packed));
    }

    @Test
    void onlyTheUfoHasNoColourAtFirst() {
        for (ShipKind kind : ShipKind.values()) {
            String color = kind.defaultColor();
            assertEquals(kind == ShipKind.UFO, color == null);
            assertTrue(color == null || CarColors.BLOCKS.containsKey(color), kind.id());
        }
        assertEquals("cyberente:ship_scout_cyan", ShipData.of(ShipKind.SCOUT).itemModel());
        assertEquals(4, ShipKind.of(Feature.SHIPS).size());
        assertEquals(List.of(ShipKind.UFO), ShipKind.of(Feature.UFO));
        assertEquals(4, ShipKind.of(Feature.PLANES).size());
        assertEquals(
                "cyberente:plane_sport_yellow",
                ShipData.of(ShipKind.SPORT_PLANE).itemModel());
    }
    // endregion

    // region Abilities
    @Test
    void aHeldButtonIsOneClick() {
        HeldButton button = new HeldButton();
        assertTrue(button.press(0));
        for (int tick = 4; tick < 60; tick += 4) assertFalse(button.press(tick));
        assertTrue(button.press(70));
    }

    @Test
    void theBoxesLoadAndUnload() {
        // In the air above animals, then on the way, then at the station
        assertEquals(Action.LOAD, RescueBoxes.choose(0, true, false, true));
        assertEquals(Action.LOAD, RescueBoxes.choose(3, true, false, false));
        assertEquals(Action.FULL, RescueBoxes.choose(4, true, false, false));
        assertEquals(Action.LAND_FIRST, RescueBoxes.choose(4, false, false, true));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, false, true, true));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, true, true, true), "others already wait at the station");
        // On the ground where they got in
        assertEquals(Action.LOAD, RescueBoxes.choose(2, true, true, false));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(2, false, true, false));
        assertEquals(Action.UNLOAD, RescueBoxes.choose(4, true, true, false));
        assertEquals(Action.NOBODY, RescueBoxes.choose(0, false, true, true));
    }

    @Test
    void theFighterShootsOnlyForwards() {
        Vector front = new Vector(0, 0, 1);
        Vector aside = new Vector(1, 0, 2).normalize();
        assertEquals(aside, GunSight.direction(aside, front));
        assertEquals(front, GunSight.direction(new Vector(0, 0, -1), front));
        assertEquals(front, GunSight.direction(new Vector(1, 0, 0), front));
    }
    // endregion
}
