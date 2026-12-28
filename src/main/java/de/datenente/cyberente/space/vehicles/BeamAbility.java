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

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * What the UFO can do: flashes and the tractor beam below it, see {@link UfoBeam}. The beam pulls as long as the pilot holds
 * the right button; a tap drops whom it holds. Players get a seat, creatures {@link AnimalBoxes take one too}.
 */
final class BeamAbility implements ShipAbility {

    /** What a tap does. */
    enum Tap {
        DROP,
        LET_OUT,
        LAND_FIRST,
        /** Only for Bedrock, see {@link Situation#byTaps}. */
        START_PULLING,
        STOP_PULLING,
        NOTHING
    }

    /**
     * @param byTaps the client does not tell whether the button is held (Bedrock): one tap starts to pull, the next one ends it
     * @param pulling whether a tap has started the beam
     * @param holding whether somebody hangs in the beam
     * @param aboard creatures inside
     */
    record Situation(boolean byTaps, boolean pulling, boolean holding, int aboard, boolean landed) {

        Tap tap() {
            if (this.pulling) return Tap.STOP_PULLING;
            if (this.holding) return Tap.DROP;
            if (this.aboard > 0 && this.landed) return Tap.LET_OUT;
            if (this.byTaps) return Tap.START_PULLING;
            return this.aboard > 0 ? Tap.LAND_FIRST : Tap.NOTHING;
        }
    }

    private final Ship ship;
    private final UfoBeam beam;
    private final AnimalBoxes boxes;
    private final HeldButton button = new HeldButton();

    /** Bedrock: pulls until the next tap. */
    private boolean pullingByTap;

    BeamAbility(Ship ship) {
        this.ship = ship;
        this.beam = new UfoBeam(ship.fleet()::fallSafely);
        this.boxes = new AnimalBoxes(ship, () -> ship.places() - ship.passengers().size());
    }

    // region Clicks
    @Override
    public void strike(Player pilot) {
        if (!this.beam.strike(this.ship.ticks())) return;
        Location place = this.ship.place();
        UfoBeam.flash(place, this.ship.gap());
        UfoBeam.hurt(pilot, place);
    }

    @Override
    public void use(Player pilot) {
        this.button.press(this.ship.ticks());
    }

    private void tap(Player pilot) {
        Situation now = new Situation(
                this.ship.services().viewers().isBedrock(pilot),
                this.pullingByTap,
                this.beam.state() != UfoBeam.State.OFF,
                load(),
                this.ship.gap() < RescueBoxes.LANDED_GAP);
        switch (now.tap()) {
            case DROP -> {
                this.beam.stop();
                off();
            }
            case LET_OUT -> letOut(pilot);
            case LAND_FIRST -> tell(pilot, "ufo.animals.land-first");
            case START_PULLING -> this.pullingByTap = true;
            case STOP_PULLING -> this.pullingByTap = false;
            case NOTHING -> off();
        }
    }

    private void off() {
        this.ship.sound(Sound.BLOCK_BEACON_DEACTIVATE, 0.7f, 1.8f);
    }

    private void tell(Player pilot, String key, Object... values) {
        this.ship.services().messages().send(pilot, key, values);
    }
    // endregion

    // region Beam
    @Override
    public void tick(Player pilot) {
        int tick = this.ship.ticks();
        if (this.button.wasTapped(tick)) tap(pilot);
        boolean pulls = this.pullingByTap || this.button.isHeld(tick);
        boolean pulled = this.beam.state() == UfoBeam.State.PULLING;
        if (pulls && !pulled) this.ship.sound(Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.8f);
        if (pulls) this.beam.pull();
        else if (pulled) this.beam.hold();
        this.beam.tick(pilot, this.ship.place(), this.ship.gap(), tick, target -> takeIn(target, pilot));
    }

    private boolean takeIn(LivingEntity target, Player pilot) {
        if (target instanceof Player player) return this.ship.fleet().pullAboard(player, this.ship);
        if (!(target instanceof Mob) || AnimalBoxes.belongsToOther(target, pilot)) return false;
        if (!this.boxes.take(target, pilot)) return false;
        tell(pilot, "ufo.animals.aboard", load());
        return true;
    }

    private void letOut(Player player) {
        int out = this.boxes.letOut(player);
        tell(player, load() == 0 ? "ufo.animals.out" : "ufo.animals.stuck", out, load());
    }

    @Override
    public void stop() {
        this.beam.stop();
        this.button.reset();
        this.pullingByTap = false;
    }
    // endregion

    // region On board
    @Override
    public void unload(Player player) {
        if (load() > 0) letOut(player);
    }

    @Override
    public int takenSeats() {
        return load();
    }

    @Override
    public int load() {
        return this.boxes.load();
    }

    @Override
    public String statusKey() {
        return switch (this.beam.state()) {
            case OFF -> load() == 0 ? "ufo.beam.off" : "ufo.beam.loaded";
            case PULLING -> this.beam.size() == 0 ? "ufo.beam.nobody" : "ufo.beam.pulling";
            case HOLDING -> "ufo.beam.holding";
        };
    }

    /** Whom the beam has caught, or without a beam who is inside. */
    @Override
    public int statusCount() {
        return this.beam.state() == UfoBeam.State.OFF ? load() : this.beam.size();
    }
    // endregion
}
