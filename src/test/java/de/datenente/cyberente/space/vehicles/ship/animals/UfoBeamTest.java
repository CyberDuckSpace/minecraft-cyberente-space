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
package de.datenente.cyberente.space.vehicles.ship.animals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.ship.ShipKind;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import java.util.List;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The tractor beam and how its pilot uses it. */
class UfoBeamTest {

    @Test
    void leftClicksFlashWithAPause() {
        UfoBeam beam = new UfoBeam(ShipKind.UFO::beam, (pilot, target) -> true, () -> 6, player -> {});
        assertTrue(beam.strike(0));
        assertFalse(beam.strike(UfoBeam.FLASH_PAUSE - 1));
        assertTrue(beam.strike(UfoBeam.FLASH_PAUSE));
        assertEquals(UfoBeam.State.OFF, beam.state());
    }

    @Test
    void aShortClickDropsWhomTheBeamHolds() {
        assertEquals(BeamAbility.Tap.NOTHING, new BeamAbility.Situation(false, false).tap());
        assertEquals(BeamAbility.Tap.DROP, new BeamAbility.Situation(false, true).tap());
        assertEquals(BeamAbility.Tap.STOP_PULLING, new BeamAbility.Situation(true, true).tap());
    }

    @Test
    void theSwitchPullsHoldsAndDrops() {
        assertEquals(BeamAbility.Tap.START_PULLING, new BeamAbility.Situation(false, false).next());
        assertEquals(BeamAbility.Tap.STOP_PULLING, new BeamAbility.Situation(true, true).next());
        assertEquals(BeamAbility.Tap.DROP, new BeamAbility.Situation(false, true).next());
    }

    @Test
    void aBeamThatHasCaughtNobodyIsOffWhenTheButtonIsLetGo() {
        UfoBeam beam = new UfoBeam(ShipKind.UFO::beam, (pilot, target) -> true, () -> 6, player -> {});
        beam.pull();
        assertEquals(UfoBeam.State.PULLING, beam.state());
        beam.hold();
        assertEquals(UfoBeam.State.OFF, beam.state());
    }

    @Test
    void whomTheBeamHoldsComesAlong() {
        // The UFO flies and climbs at its top speed, somebody hangs below
        Vector ufo = new Vector(0, 0, 0);
        Vector cow = new Vector(1, -9, 0);
        for (int tick = 0; tick < 200; tick++) {
            ufo.add(new Vector(ShipFlight.MAX_SPEED, tick < 100 ? 0.4 : 0, 0));
            cow.add(UfoBeam.follow(ufo.clone().subtract(cow).subtract(new Vector(0, 9, 0))));
            assertTrue(Math.abs(ufo.getX() - cow.getX()) < UfoBeam.HOLD_RADIUS, "lost after " + tick);
        }
        assertEquals(ufo.getY() - 9, cow.getY(), 0.01);
    }

    @Test
    void theBeamPullsUpToTheHatch() {
        double gap = ShipKind.UFO.beam().reach();
        for (int tick = 0; tick < 140; tick++)
            gap = UfoBeam.closer(gap, ShipKind.UFO.beam().lift());
        assertTrue(gap <= UfoBeam.BOARD_GAP, "inside within seven seconds, also from far below");
        for (int tick = 0; tick < 100; tick++)
            gap = UfoBeam.closer(gap, ShipKind.UFO.beam().lift());
        assertEquals(UfoBeam.UFO_GAP, gap, 1e-9);
        assertEquals(1, UfoBeam.closer(1, ShipKind.UFO.beam().lift()), "nobody is pushed down");
        assertEquals(9, UfoBeam.shifted(8, 1, 20), "the pilot pushes them down");
        assertEquals(20, UfoBeam.shifted(19.5, 1, 20), "not into the ground");
        assertEquals(UfoBeam.UFO_GAP, UfoBeam.shifted(3, -2, 20), "not into the UFO");
        assertEquals(UfoBeam.UFO_GAP, UfoBeam.shifted(3, 1, 0.5), "over a roof");
    }

    /** Moon cows wear a helmet of a display and a stand. */
    @Test
    void theBeamTakesCowsWithAHelmetButNotWithARider() {
        Cow cow = mock(Cow.class);
        when(cow.getPassengers()).thenReturn(List.of(mock(BlockDisplay.class), mock(ArmorStand.class)));
        assertFalse(UfoBeam.carriesSomebody(cow));
        when(cow.getPassengers()).thenReturn(List.of(mock(Player.class)));
        assertTrue(UfoBeam.carriesSomebody(cow));
    }

    @Test
    void whoeverIsPulledUpGetsInWhileTheUfoClimbs() {
        // At full climbing speed they lag behind by speed / hold ratio
        double climbing = UfoBeam.UFO_GAP + 0.51 / 0.35;
        assertTrue(UfoBeam.reachesHatch(UfoBeam.UFO_GAP, climbing));
        assertFalse(UfoBeam.reachesHatch(UfoBeam.UFO_GAP + 1, climbing));
        assertTrue(UfoBeam.reachesHatch(UfoBeam.UFO_GAP + 1, UfoBeam.BOARD_GAP));
        assertFalse(UfoBeam.reachesHatch(UfoBeam.UFO_GAP, UfoBeam.CLIMBING_GAP + 0.1));
    }
}
