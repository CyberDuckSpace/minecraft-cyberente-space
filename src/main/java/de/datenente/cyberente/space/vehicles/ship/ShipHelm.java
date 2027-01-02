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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.car.Car;
import de.datenente.cyberente.space.vehicles.ship.flight.Airspace;
import de.datenente.cyberente.space.vehicles.ship.flight.HeldKeys;
import de.datenente.cyberente.space.vehicles.ship.flight.RunUp;
import de.datenente.cyberente.space.vehicles.ship.flight.RunwayView;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipFlight.Controls;
import de.datenente.cyberente.space.vehicles.ship.flight.ShipTrip;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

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

    private final HeldKeys heldKeys = new HeldKeys();
    private final RunUp runUp = new RunUp();
    private Airspace.Way way = Airspace.Way.FREE;
    /** Where the ship was in the last tick. */
    private @Nullable Location before;

    ShipHelm(Ship ship, ShipFlight flight, ShipGround ground) {
        this.ship = ship;
        this.flight = flight;
        this.ground = ground;
    }

    /** The pilot has just got in. */
    void takeOver(Player pilot) {
        this.steerByView = this.ship.services().viewers().isBedrock(pilot);
        this.before = null;
    }

    /** On a trip; called off above the sky, the pilot is not asked at once. */
    void letGo() {
        this.askedUpThere = true;
    }

    /** The pilot wants the autopilot to fly, whatever keys are down. */
    void handOver(Player pilot) {
        this.heldKeys.hold(keys(pilot, true));
    }

    /** Whether the pilot presses a key that flies the ship, to get it back from the autopilot. */
    boolean isTakingOver(Player pilot) {
        return this.heldKeys.isPressed(keys(pilot, true));
    }

    /** @param sideways whether left and right count */
    private static Controls keys(Player pilot, boolean sideways) {
        Input input = pilot.getCurrentInput();
        return new Controls(
                input.isForward(),
                input.isBackward(),
                sideways && input.isLeft(),
                sideways && input.isRight(),
                input.isJump(),
                input.isSprint());
    }

    void steer(Player pilot) {
        this.heldKeys.forget();
        Controls controls = keys(pilot, !this.steerByView);
        if (needsRunUp(pilot)) runUp(controls);
        else this.flight.steer(controls, -ShipTrip.descent(this.ground.gap()));
        if (this.steerByView) this.flight.steerTowards(pilot.getYaw());

        boolean aboveSky = this.ground.isAboveSky();
        if (aboveSky) {
            this.flight.ceiling();
            if (!this.askedUpThere && !isPlane()) this.ship.fleet().choose(this.ship, pilot);
        }
        this.askedUpThere = aboveSky;
        if (this.ship.ticks() % STATUS_INTERVAL_TICKS == 0) status(pilot);
    }

    // region Planes
    private boolean isPlane() {
        return this.ship.data().kind().isPlane();
    }

    private boolean needsRunUp(Player pilot) {
        return isPlane() && this.ship.services().planes().needsRunUp(pilot);
    }

    private void runUp(Controls controls) {
        Location now = this.ship.place();
        // While it waits it does not move, but it has not hit anything
        if (this.before != null && this.way == Airspace.Way.FREE) {
            double moved = Math.hypot(now.getX() - this.before.getX(), now.getZ() - this.before.getZ());
            if (this.runUp.hits(this.flight, moved)) this.ship.sound(Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 0.8f, 0.6f);
        }
        this.before = now;
        this.runUp.steer(this.flight, controls, this.ground.isStanding(), this.ground.gap());
    }

    /** A plane neither leaves the world border nor gets ahead of the chunks; up and down it still can. */
    void keepInside(Vector velocity) {
        Location place = this.ship.place();
        this.way = Airspace.ahead(Airspace.of(place.getWorld()), place.getX(), place.getZ(), velocity);
        if (this.way == Airspace.Way.FREE) return;
        if (this.way == Airspace.Way.BORDER) this.flight.halt();
        velocity.setX(0).setZ(0);
    }

    private Component flightStatus(Player pilot, long kmh, long height) {
        Messages messages = this.ship.services().messages();
        switch (this.way) {
            case BORDER -> {
                return messages.text("plane.status.border");
            }
            case NOT_LOADED -> {
                return messages.text("plane.status.not-loaded");
            }
            case FREE -> {}
        }
        if (!needsRunUp(pilot)) return messages.text("ufo.status", kmh, height);
        return switch (RunUp.state(this.flight.speed(), this.ground.isStanding())) {
            case ROLLING ->
                messages.text("plane.status.rolling", kmh, Math.round(RunUp.LIFT_SPEED * Car.BLOCKS_PER_TICK_TO_KMH));
            case READY -> messages.text("plane.status.ready", kmh);
            case STALLING -> messages.text("plane.status.stalling", kmh, height);
            case FLYING ->
                runway().map(runway -> messages.text(
                                "plane.status.runway", kmh, height, String.valueOf(runway.arrow()), runway.distance()))
                        .orElseGet(() -> messages.text("ufo.status", kmh, height));
        };
    }

    private Optional<RunwayView> runway() {
        Location place = this.ship.place();
        return this.ship
                .services()
                .planes()
                .runways()
                .apply(place.getWorld())
                .map(runway -> RunwayView.of(place, runway))
                .filter(RunwayView::isVisible);
    }
    // endregion

    private void status(Player pilot) {
        if (this.ship.tools().isShown()) {
            pilot.sendActionBar(this.ship.tools().line(pilot));
            return;
        }
        long kmh = Math.round(Math.abs(this.flight.speed()) * Car.BLOCKS_PER_TICK_TO_KMH);
        long height = Math.max(0, Math.round(this.ground.gap()));
        Component flight = flightStatus(pilot, kmh, height);
        pilot.sendActionBar(this.ship
                .parking()
                .hint(pilot)
                .map(hint -> this.ship.services().messages().text("ship.parking.status", flight, hint))
                .orElse(flight));
    }
}
