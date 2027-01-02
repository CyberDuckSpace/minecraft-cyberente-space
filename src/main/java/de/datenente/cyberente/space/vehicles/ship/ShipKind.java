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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueBoxes;
import de.datenente.cyberente.space.vehicles.ship.animals.UfoAbility;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoHold;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import de.datenente.cyberente.space.vehicles.ship.flight.PlaneStart;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** The kinds of spaceships and planes. Their shape, seats included, is in {@link ShipModels}. */
public enum ShipKind {
    UFO("ufo", null, 1.0, "ship.name.ufo", "ufo.item.description", null, UfoAbility::new),
    /** Alone and fast. */
    SCOUT("ship_scout", "cyan", 1.8, "ship.name.scout", "ship.description.scout-menu", null, ship -> ShipAbility.NONE),
    /** Takes animals and rescued people along in boxes. */
    RESCUE(
            "ship_rescue",
            "white",
            0.9,
            "ship.name.rescue",
            "ship.description.rescue-beam",
            "ship.hint.animals",
            RescueBoxes::new),
    /** Slow, with a hold as large as a double chest. */
    FREIGHTER(
            "ship_freighter",
            "orange",
            0.6,
            "ship.name.freighter",
            "ship.description.freighter-menu",
            "ship.hint.hold",
            CargoHold::armed),
    /** Shoots, see {@link FighterGuns}. */
    FIGHTER(
            "ship_fighter",
            "red",
            1.3,
            "ship.name.fighter",
            "ship.description.fighter-menu",
            "ship.hint.laser",
            FighterGuns::ofShip),
    /** Alone and faster than every ship, but only in its world, like all planes. */
    SPORT_PLANE(
            "plane_sport",
            "yellow",
            2.0,
            "plane.name.sport",
            "plane.description.sport",
            null,
            ship -> ShipAbility.NONE),
    /** For a whole party. */
    TRAVEL_PLANE(
            "plane_travel",
            "light_blue",
            1.3,
            "plane.name.travel",
            "plane.description.travel",
            null,
            ship -> ShipAbility.NONE),
    /** With the hold of the freighter, faster than that. */
    CARGO_PLANE("plane_cargo", "green", 1.0, "plane.name.cargo", "plane.description.cargo", null, CargoHold::new),
    COMBAT_PLANE(
            "plane_combat", "gray", 1.6, "plane.name.combat", "plane.description.combat", null, FighterGuns::ofPlane);

    private static final BeamPower UFO_BEAM = BeamPower.usual(8, 4, 1, false);
    private static final BeamPower RESCUE_BEAM = BeamPower.usual(8, 8, 2, false);
    private static final BeamPower FREIGHTER_BEAM = BeamPower.usual(12, 12, 4, true);
    private static final BeamPower CARGO_PLANE_BEAM = BeamPower.usual(8, 8, 4, true);
    private static final float RESCUE_STERN = -4.2f;

    private final String id;
    private final @Nullable String defaultColor;
    private final double pace;
    private final String nameKey;
    private final String descriptionKey;
    private final @Nullable String hintKey;
    private final Function<Ship, ShipAbility> ability;

    ShipKind(
            String id,
            @Nullable String defaultColor,
            double pace,
            String nameKey,
            String descriptionKey,
            @Nullable String hintKey,
            Function<Ship, ShipAbility> ability) {
        this.id = id;
        this.defaultColor = defaultColor;
        this.pace = pace;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.hintKey = hintKey;
        this.ability = ability;
    }

    static Optional<ShipKind> parse(String id) {
        for (ShipKind kind : values()) {
            if (kind.id.equals(id)) return Optional.of(kind);
        }
        return Optional.empty();
    }

    /** The kinds this switch is for. */
    public static List<ShipKind> of(Feature feature) {
        return Arrays.stream(values()).filter(kind -> kind.feature() == feature).toList();
    }

    /** The UFO was there first and has its own switch. */
    public Feature feature() {
        return switch (this) {
            case UFO -> Feature.UFO;
            case SCOUT, RESCUE, FREIGHTER, FIGHTER -> Feature.SHIPS;
            case SPORT_PLANE, TRAVEL_PLANE, CARGO_PLANE, COMBAT_PLANE -> Feature.PLANES;
        };
    }

    /** Planes stay in their world and can need a run-up, see {@link PlaneStart}. */
    public boolean isPlane() {
        return feature() == Feature.PLANES;
    }

    /** Whether missions can put something into it that is too heavy for players. */
    public boolean takesHeavyFreight() {
        return beam().takesLarge();
    }

    /** The name of its item in {@code /give} as {@code cyberente:<id>}, of its recipe and, with the colour, of its item model. */
    public String id() {
        return this.id;
    }

    /** The colour of a new one; null for the UFO, which has none until somebody paints it. */
    @Nullable String defaultColor() {
        return this.defaultColor;
    }

    /** How fast it is, 1 = like the UFO. */
    public double pace() {
        return this.pace;
    }

    /** Without colour tags: the name goes into other texts. */
    String nameKey() {
        return this.nameKey;
    }

    String descriptionKey() {
        return this.descriptionKey;
    }

    /** What the pilot reads about its ability; null if there is nothing to say. Planes say how they start. */
    @Nullable String hintKey() {
        return this.hintKey;
    }

    /** How strong its tractor beam is, and how much it takes in. */
    public BeamPower beam() {
        return switch (this) {
            case UFO -> UFO_BEAM;
            case RESCUE -> RESCUE_BEAM;
            case FREIGHTER -> FREIGHTER_BEAM;
            case CARGO_PLANE -> CARGO_PLANE_BEAM;
            default -> BeamPower.NONE;
        };
    }

    /** Behind its middle: there it opens for cargo (blocks). Null if it only takes it from below. */
    public @Nullable Float stern() {
        return switch (this) {
            case RESCUE -> RESCUE_STERN;
            case FREIGHTER, CARGO_PLANE -> Freighters.STERN;
            default -> null;
        };
    }

    public ShipAbility ability(Ship ship) {
        return this.ability.apply(ship);
    }
}
