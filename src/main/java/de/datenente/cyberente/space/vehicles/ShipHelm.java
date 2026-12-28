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

import de.datenente.cyberente.space.vehicles.ShipFlight.Controls;
import org.bukkit.Input;
import org.bukkit.entity.Player;

/** How the pilot steers a {@link Ship} by hand, and what they read meanwhile. On the region of the ship. */
final class ShipHelm {

    static final int STATUS_INTERVAL_TICKS = 4;

    private final Ship ship;
    private final ShipFlight flight;
    private final ShipGround ground;

    /** The pilot plays Bedrock and steers with the view, see {@link Car}. */
    private boolean steerByView;

    /** The pilot was asked above the sky; again only after the ship was below. */
    private boolean askedUpThere;

    ShipHelm(Ship ship, ShipFlight flight, ShipGround ground) {
        this.ship = ship;
        this.flight = flight;
        this.ground = ground;
    }

    /** The pilot has just got in. */
    void takeOver(Player pilot) {
        this.steerByView = this.ship.services().viewers().isBedrock(pilot);
    }

    /** On a trip; called off above the sky, the pilot is not asked at once. */
    void letGo() {
        this.askedUpThere = true;
    }

    /** Whether the pilot presses a key that flies the ship. */
    static boolean isSteering(Player pilot) {
        Input input = pilot.getCurrentInput();
        return input.isForward()
                || input.isBackward()
                || input.isLeft()
                || input.isRight()
                || input.isJump()
                || input.isSprint();
    }

    void steer(Player pilot) {
        Input input = pilot.getCurrentInput();
        boolean byKeys = !this.steerByView;
        this.flight.steer(
                new Controls(
                        input.isForward(),
                        input.isBackward(),
                        byKeys && input.isLeft(),
                        byKeys && input.isRight(),
                        input.isJump(),
                        input.isSprint()),
                -ShipTrip.descent(this.ground.gap()));
        if (this.steerByView) this.flight.steerTowards(pilot.getYaw());

        boolean aboveSky = this.ground.isAboveSky();
        if (aboveSky) {
            this.flight.ceiling();
            if (!this.askedUpThere) this.ship.fleet().choose(this.ship, pilot);
        }
        this.askedUpThere = aboveSky;
        if (this.ship.ticks() % STATUS_INTERVAL_TICKS == 0) status(pilot);
    }

    private void status(Player pilot) {
        if (this.ship.tools().isShown()) {
            pilot.sendActionBar(this.ship.tools().line(pilot));
            return;
        }
        long kmh = Math.round(Math.abs(this.flight.speed()) * Car.BLOCKS_PER_TICK_TO_KMH);
        long height = Math.max(0, Math.round(this.ground.gap()));
        ShipAbility ability = this.ship.ability();
        pilot.sendActionBar(
                this.ship.services().messages().text(ability.statusKey(pilot), kmh, height, ability.statusCount()));
    }
}
