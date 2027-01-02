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

import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.Strength;
import de.datenente.cyberente.space.vehicles.ship.ShipKind;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import org.junit.jupiter.api.Test;

/** How much the ships take with their beam. */
class BeamPowerTest {

    @Test
    void onlyFreightersTakeLargeBoxes() {
        for (ShipKind kind : ShipKind.values()) {
            BeamPower power = kind.beam();
            assertEquals(kind == ShipKind.FREIGHTER || kind == ShipKind.CARGO_PLANE, power.takesLarge(), kind.name());
            // Heavy freight goes in through the back
            if (kind.takesHeavyFreight()) assertEquals(Freighters.STERN, kind.stern(), kind.name());
            // Whatever goes in through the back must have a place there
            if (kind.stern() != null) assertTrue(power.boxes() > 0, kind.name());
        }
        assertEquals(0, ShipKind.SCOUT.beam().boxes());
        assertEquals(0, ShipKind.FIGHTER.beam().boxes());
        assertEquals(0, ShipKind.COMBAT_PLANE.beam().boxes());
    }

    @Test
    void aLevelMakesItStrongerButNotLarger() {
        BeamPower usual = ShipKind.FREIGHTER.beam();
        BeamPower better = usual.with(new BeamBoost(48, 0.4, 4));
        assertEquals(48, better.reach());
        assertEquals(0.4, better.lift());
        assertEquals(usual.targets() + 4, better.targets());
        assertEquals(usual.boxes(), better.boxes());
        assertEquals(usual.creatures(), better.creatures());
        assertTrue(better.takesLarge());
        assertEquals(usual, usual.with(new BeamBoost(1, 0.01, 0)), "never worse than before");
        assertEquals(usual, usual.with(BeamBoost.of(Strength.USUAL)), "without levels");
        assertEquals(BeamPower.NONE, BeamPower.NONE.with(new BeamBoost(80, 1, 9)), "no beam stays none");
    }

    @Test
    void animalsAndPassengersShareThePlaces() {
        BeamPower power = ShipKind.RESCUE.beam();
        assertEquals(8, power.animals(0));
        assertEquals(2, power.animals(6));
        assertEquals(0, power.animals(9));
        assertFalse(power.takesLarge());
        assertTrue(ShipKind.FREIGHTER.beam().creatures() > power.creatures());
    }
}
