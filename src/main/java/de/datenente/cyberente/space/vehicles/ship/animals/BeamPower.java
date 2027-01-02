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

import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipKind;

/**
 * How strong the tractor beam of a ship is and how much it takes in. Each kind has its own ({@link ShipKind#beam}), the levels of
 * a ship make it stronger ({@link Ship#beam}).
 *
 * @param reach how far down it reaches (blocks)
 * @param lift how fast it pulls (blocks per tick)
 * @param targets how many it holds at the same time
 * @param creatures how many animals and passengers fit in together
 * @param boxes how many cargo boxes fit in, by the beam or through the back
 * @param takesLarge whether large boxes fit as well
 */
public record BeamPower(double reach, double lift, int targets, int creatures, int boxes, boolean takesLarge) {

    private static final double USUAL_LIFT = 0.25;

    /** For ships without a beam. */
    public static final BeamPower NONE = new BeamPower(0, 0, 0, 0, 0, false);

    public static BeamPower usual(int targets, int creatures, int boxes, boolean takesLarge) {
        return new BeamPower(UfoBeam.REACH, USUAL_LIFT, targets, creatures, boxes, takesLarge);
    }

    /** With its levels; how much fits into the ship stays the same. */
    public BeamPower with(BeamBoost boost) {
        if (equals(NONE)) return this;
        return new BeamPower(
                Math.max(this.reach, boost.reach()),
                Math.max(this.lift, boost.lift()),
                this.targets + boost.moreTargets(),
                this.creatures,
                this.boxes,
                this.takesLarge);
    }

    /** How many animals still have a place next to these passengers. */
    public int animals(int passengers) {
        return Math.max(0, this.creatures - passengers);
    }
}
