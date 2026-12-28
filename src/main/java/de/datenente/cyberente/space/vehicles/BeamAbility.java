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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What the UFO can do: flashes and the tractor beam below it, see {@link UfoBeam}. The beam pulls as long as the pilot holds
 * the right button; a tap drops whom it holds. Players get a seat, creatures come into the {@link AnimalBoxes store}.
 */
final class BeamAbility implements ShipAbility {

    /** The beam shines this long for an animal on its way down (ticks). */
    private static final int GLOW_TICKS = 40;

    /** Not more often than this the pilot hears that somebody cannot come in (ticks). */
    private static final int TELL_PAUSE = 100;

    /** What a short click or a switch does. */
    enum Tap {
        DROP,
        START_PULLING,
        STOP_PULLING,
        NOTHING
    }

    /**
     * @param pulling whether a switch has started the beam
     * @param holding whether somebody hangs in the beam
     */
    record Situation(boolean pulling, boolean holding) {

        /** A short click; holding the button is what pulls. */
        Tap tap() {
            return this.pulling || this.holding ? next() : Tap.NOTHING;
        }

        /** The place on Bedrock, the menu and the command: pull, hold, drop. */
        Tap next() {
            if (this.pulling) return Tap.STOP_PULLING;
            return this.holding ? Tap.DROP : Tap.START_PULLING;
        }
    }

    private final Ship ship;
    private final UfoBeam beam;
    private final AnimalBoxes boxes;
    private final AnimalHatch hatch;
    private final HeldButton button = new HeldButton();
    private final HeldButton hatchButton = new HeldButton();

    /** Pulls until the next tap or switch. */
    private boolean pullingBySwitch;

    private int glowUntil;
    private int lastTold = -TELL_PAUSE;

    BeamAbility(Ship ship) {
        this.ship = ship;
        this.beam = new UfoBeam(ship.fleet()::fallSafely);
        this.boxes = new AnimalBoxes(ship, ship.services().ufoAnimals());
        this.hatch = new AnimalHatch(ship, this.boxes);
    }

    // region Clicks
    @Override
    public Optional<VehicleTool> weapon() {
        return Optional.of(VehicleTool.of(VehicleAction.FLASH, this::strike));
    }

    private void strike(Player pilot) {
        if (!this.beam.strike(this.ship.ticks())) return;
        Location place = this.ship.place();
        UfoBeam.flash(place, this.ship.gap());
        UfoBeam.hurt(pilot, place);
    }

    @Override
    public List<VehicleTool> tools() {
        return List.of(
                new VehicleTool(
                        VehicleAction.BEAM,
                        () -> true,
                        this::nextKey,
                        this.beam::size,
                        pilot -> this.button.press(this.ship.ticks()),
                        pilot -> act(situation().next()),
                        this::letGoOfButton),
                VehicleTool.of(VehicleAction.LET_DOWN, this::load, this::letDown));
    }

    /** Whom the beam has caught hangs on, also with another tool. */
    private void letGoOfButton() {
        this.button.reset();
        this.pullingBySwitch = false;
    }

    private void letDown(Player pilot) {
        int tick = this.ship.ticks();
        if (this.hatchButton.press(tick) && this.hatch.letDownLast(pilot)) this.glowUntil = tick + GLOW_TICKS;
    }

    private Situation situation() {
        return new Situation(this.pullingBySwitch, this.beam.state() != UfoBeam.State.OFF);
    }

    /** What the switch would do now. */
    private String nextKey() {
        return switch (situation().next()) {
            case STOP_PULLING -> "ship.menu.beam-hold";
            case DROP -> "ship.menu.beam-drop";
            default -> "ship.menu.beam-pull";
        };
    }

    private void act(Tap tap) {
        switch (tap) {
            case DROP -> {
                this.beam.stop();
                off();
            }
            case START_PULLING -> this.pullingBySwitch = true;
            case STOP_PULLING -> this.pullingBySwitch = false;
            case NOTHING -> off();
        }
    }

    private void off() {
        this.ship.sound(Sound.BLOCK_BEACON_DEACTIVATE, 0.7f, 1.8f);
    }
    // endregion

    // region Beam
    @Override
    public void tick(Player pilot) {
        int tick = this.ship.ticks();
        if (this.button.wasTapped(tick)) act(situation().tap());
        boolean pulls = this.pullingBySwitch || this.button.isHeld(tick);
        boolean pulled = this.beam.state() == UfoBeam.State.PULLING;
        if (pulls && !pulled) this.ship.sound(Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.8f);
        if (pulls) this.beam.pull();
        else if (pulled) this.beam.hold();
        if (tick < this.glowUntil) UfoBeam.glow(this.ship.place(), this.ship.gap(), tick);
        this.beam.tick(pilot, this.ship.place(), this.ship.gap(), tick, target -> takeIn(target, pilot));
    }

    private boolean takeIn(LivingEntity target, Player pilot) {
        if (target instanceof Player player) return this.ship.fleet().pullAboard(player, this.ship);
        if (!(target instanceof Mob)) return false;
        String problem = problem(target, pilot);
        if (problem != null) {
            tellNowAndThen(pilot, problem);
            return false;
        }
        if (!this.boxes.take(target, pilot)) return false;
        this.ship.services().messages().send(pilot, "ship.animals.stored", load(), this.boxes.places());
        return true;
    }

    /** @return the key of the message that says why an animal stays below the UFO, null if it may come in */
    private @Nullable String problem(LivingEntity animal, Player pilot) {
        // It could not be let down there again
        if (LobbyGenerator.isLobby(animal.getWorld())) return "ship.animals.not-here";
        if (AnimalBoxes.belongsToOther(animal, pilot)) return "ship.animals.not-yours";
        return this.boxes.hasRoom() ? null : "ship.animals.full";
    }

    private void tellNowAndThen(Player pilot, String key) {
        int tick = this.ship.ticks();
        if (tick - this.lastTold < TELL_PAUSE) return;
        this.lastTold = tick;
        this.ship.services().messages().send(pilot, key);
    }

    @Override
    public void stop() {
        this.beam.stop();
        letGoOfButton();
    }
    // endregion

    // region On board
    @Override
    public Optional<AnimalBoxes> animals() {
        return Optional.of(this.boxes);
    }

    @Override
    public int load() {
        return this.boxes.load();
    }

    @Override
    public String statusKey(Player pilot) {
        boolean bedrock = this.ship.services().viewers().isBedrock(pilot);
        return switch (this.beam.state()) {
            case OFF -> load() == 0 ? "ufo.status" : "ufo.beam.loaded";
            case PULLING -> {
                if (this.beam.size() == 0) yield "ufo.beam.nobody";
                if (bedrock) yield "ufo.beam.pulling-bedrock";
                yield this.pullingBySwitch ? "ufo.beam.pulling-switched" : "ufo.beam.pulling";
            }
            case HOLDING -> bedrock ? "ufo.beam.holding-bedrock" : "ufo.beam.holding";
        };
    }

    /** Whom the beam has caught, or without a beam who is inside. */
    @Override
    public int statusCount() {
        return this.beam.state() == UfoBeam.State.OFF ? load() : this.beam.size();
    }
    // endregion
}
