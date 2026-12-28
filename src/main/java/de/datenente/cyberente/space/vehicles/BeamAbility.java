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

import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** What the UFO can do: flashes and the tractor beam below it, see {@link UfoBeam}. */
final class BeamAbility implements ShipAbility {

    private final Ship ship;
    private final UfoBeam beam;

    BeamAbility(Ship ship) {
        this.ship = ship;
        this.beam = new UfoBeam(ship.fleet()::fallSafely);
    }

    @Override
    public void strike(Player pilot) {
        if (!this.beam.strike(this.ship.ticks())) return;
        Location place = this.ship.place();
        UfoBeam.flash(place, this.ship.gap());
        UfoBeam.hurt(pilot, place);
    }

    @Override
    public void use(Player pilot) {
        if (!this.beam.press(this.ship.ticks())) return;
        boolean on = this.beam.mode() != UfoBeam.Mode.OFF;
        this.ship.sound(on ? Sound.BLOCK_BEACON_ACTIVATE : Sound.BLOCK_BEACON_DEACTIVATE, 0.7f, 1.8f);
    }

    @Override
    public void tick(Player pilot) {
        Consumer<Player> aboard = this.ship.freeSeat() == null
                ? null
                : player -> this.ship.fleet().pullAboard(player, this.ship);
        this.beam.tick(pilot, this.ship.place(), this.ship.gap(), this.ship.ticks(), aboard);
    }

    @Override
    public void stop() {
        this.beam.stop();
    }

    @Override
    public String statusKey() {
        return switch (this.beam.mode()) {
            case OFF -> "ufo.status";
            case BOARD -> "ufo.status-board";
            case HOLD -> "ufo.status-hold";
        };
    }
}
