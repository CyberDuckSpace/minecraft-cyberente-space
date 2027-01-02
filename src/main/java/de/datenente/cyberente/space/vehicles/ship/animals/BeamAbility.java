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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.upgrades.Numbers;
import de.datenente.cyberente.space.vehicles.controls.HeldButton;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The tractor beam below a ship as its pilot uses it, see {@link UfoBeam}. It pulls as long as the pilot holds the right
 * button; a tap drops whom it holds. Players get a seat, creatures come into the {@link AnimalBoxes store} and cargo boxes
 * into the hold ({@link ShipCargo}).
 */
final class BeamAbility {

    /** The beam shines this long for an animal on its way down (ticks). */
    private static final int GLOW_TICKS = 40;

    /** Not more often than this the pilot hears that somebody cannot come in (ticks). */
    private static final int TELL_PAUSE = 100;

    /** Below the ship, so far down a box comes out (blocks). */
    private static final double BOX_GAP = 2.5;

    /** How far whoever hangs in the beam goes up or down with a click, and with a tap on Bedrock or in the menu (blocks). */
    private static final double SHIFT = 1;

    private static final double TAP_SHIFT = 2;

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

    BeamAbility(Ship ship, AnimalBoxes boxes, UfoBeam.Catches catches) {
        this.ship = ship;
        this.beam = new UfoBeam(ship::beam, catches, () -> boxes.places() - boxes.load(), ship.fleet()::fallSafely);
        this.boxes = boxes;
        this.hatch = new AnimalHatch(ship, this.boxes);
    }

    // region Clicks
    /** @param isOn whether the ship has the beam at the moment */
    List<VehicleTool> tools(BooleanSupplier isOn) {
        return List.of(
                new VehicleTool(
                        VehicleAction.BEAM,
                        isOn,
                        this::nextKey,
                        this.beam::size,
                        pilot -> this.button.press(this.ship.ticks()),
                        pilot -> act(situation().next()),
                        this::letGoOfButton),
                VehicleTool.of(VehicleAction.LET_DOWN, this::aboard, this::letDown)
                        .when(isOn),
                shifting(VehicleAction.BEAM_UP, -1),
                shifting(VehicleAction.BEAM_DOWN, 1));
    }

    /** Only as long as somebody hangs there. */
    private VehicleTool shifting(VehicleAction action, int direction) {
        return new VehicleTool(
                action,
                () -> this.beam.state() == UfoBeam.State.HOLDING,
                action::nameKey,
                () -> 0,
                pilot -> shift(direction * SHIFT),
                pilot -> shift(direction * TAP_SHIFT),
                () -> {});
    }

    private void shift(double down) {
        this.beam.shift(down, this.ship.gap(), this.ship.services().beamMovesPlayers());
        this.ship.sound(Sound.BLOCK_BEACON_POWER_SELECT, 0.3f, down < 0 ? 2f : 1.5f);
    }

    /** Whom the beam has caught hangs on, also with another tool. */
    private void letGoOfButton() {
        this.button.reset();
        this.pullingBySwitch = false;
    }

    private void letDown(Player pilot) {
        int tick = this.ship.ticks();
        if (!this.hatchButton.press(tick)) return;
        boolean isBox = this.boxes.load() == 0 && cargo().count(this.ship) > 0;
        if (isBox ? letDownBox(pilot) : this.hatch.letDownLast(pilot)) this.glowUntil = tick + GLOW_TICKS;
    }

    private boolean letDownBox(Player pilot) {
        double reach = this.ship.beam().reach();
        if (this.ship.gap() > reach) {
            this.ship.services().messages().send(pilot, "ship.animals.over-reach", Numbers.text(reach));
            return false;
        }
        Location place = this.ship.gap() >= BOX_GAP
                ? this.ship.place().subtract(0, BOX_GAP, 0)
                : this.ship.exit(this.ship.seat());
        return place != null && cargo().letDownLast(pilot, this.ship, place);
    }

    private ShipCargo cargo() {
        return this.ship.services().cargo();
    }

    /** Animals and boxes that can be let down. */
    private int aboard() {
        return this.boxes.load() + Math.max(0, cargo().count(this.ship));
    }

    private Situation situation() {
        return new Situation(this.pullingBySwitch, this.beam.state() != UfoBeam.State.OFF);
    }

    /** What the switch would do now. */
    private String nextKey() {
        return switch (situation().next()) {
            case STOP_PULLING -> this.beam.size() == 0 ? "ufo.beam.next-hold-nobody" : "ufo.beam.next-hold";
            case DROP -> "ufo.beam.next-drop";
            default -> "ship.menu.beam-pull";
        };
    }

    private void act(Tap tap) {
        switch (tap) {
            case DROP -> {
                this.beam.stop();
                cargo().dropBeam(this.ship);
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
    void tick(Player pilot) {
        int tick = this.ship.ticks();
        if (this.button.wasTapped(tick)) act(situation().tap());
        boolean pulls = this.pullingBySwitch || this.button.isHeld(tick);
        boolean pulled = this.beam.state() == UfoBeam.State.PULLING;
        if (pulls && !pulled) this.ship.sound(Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.8f);
        if (pulls) this.beam.pull();
        else if (pulled) this.beam.hold();
        if (tick < this.glowUntil) {
            UfoBeam.glow(this.ship.place(), this.ship.gap(), this.ship.beam().reach(), tick);
        }
        if (this.beam.state() != UfoBeam.State.OFF) {
            this.beam.setBoxes(cargo().beam(pilot, this.ship, this.beam.state() == UfoBeam.State.PULLING));
        }
        this.beam.tick(pilot, this.ship.place(), this.ship.gap(), tick, target -> takeIn(target, pilot));
    }

    private boolean takeIn(LivingEntity target, Player pilot) {
        if (target instanceof Player player)
            return hasRoomForPlayer() && this.ship.fleet().pullAboard(player, this.ship);
        if (!(target instanceof Mob)) return false;
        String problem = problem(target, pilot);
        if (problem != null) {
            tellNowAndThen(pilot, problem);
            return false;
        }
        if (!this.boxes.take(target, pilot)) return false;
        this.ship.services().messages().send(pilot, "ship.animals.stored", this.boxes.load(), this.boxes.places());
        return true;
    }

    /** Animals and passengers share the places, once all ships have the beam. */
    private boolean hasRoomForPlayer() {
        return !this.ship.services().hasBeams().getAsBoolean()
                || this.ship.creatures() < this.ship.beam().creatures();
    }

    /** @return the key of the message that says why an animal stays below the UFO, null if it may come in */
    private @Nullable String problem(LivingEntity animal, Player pilot) {
        // It could not be let down there again
        if (LobbyGenerator.isLobby(animal.getWorld())) return "ship.animals.not-at-station";
        if (AnimalBoxes.belongsToOther(animal, pilot)) return "ship.animals.not-yours";
        return this.boxes.hasRoom() ? null : "ship.animals.none-fits";
    }

    private void tellNowAndThen(Player pilot, String key) {
        int tick = this.ship.ticks();
        if (tick - this.lastTold < TELL_PAUSE) return;
        this.lastTold = tick;
        this.ship.services().messages().send(pilot, key);
    }

    void stop() {
        this.beam.stop();
        cargo().dropBeam(this.ship);
        letGoOfButton();
    }
    // endregion

    /** See {@link UfoBeam#strike}. */
    boolean strike(int tick) {
        return this.beam.strike(tick);
    }
}
