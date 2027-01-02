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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Where everything is in the town: spots with a name and a kind, and the ways between them. Relative to the middle of the town
 * and its floor, like all blueprints; {@link TownPlace} turns them into places of the world. The builder of the blocks makes it
 * too, so the ways are always where the streets are. The contract is in {@code docs/features/duck-town.md}.
 *
 * @param radius everything lies this close to the middle
 * @param spots in the order in which they are visited, for the kinds that have one
 */
public record TownLayout(int radius, List<Spot> spots, List<Way> ways) {

    /** What a spot is for. */
    public enum Kind {
        /** Inside a house, behind its {@link #DOOR} with the same number. */
        HOME,
        /** In front of a house. */
        DOOR,
        /** Behind a market stall: who sells there looks at the customers. */
        STALL,
        /** At the edge of a jetty; the next step leads into the water. */
        JETTY,
        /** In the water of the pond, the canal or the harbour. */
        SWIM,
        /** On the quay. */
        HARBOUR,
        /** Of the mayor, in front of the town hall. */
        HALL,
        /** Of the inventor, in front of the workshop. */
        WORKSHOP,
        /** Of the duck with the money, beside the town hall. */
        BANK,
        /** A stop of the tour, in the order of the tour. */
        TOUR,
        /** In front of something that can break. */
        REPAIR,
        /** Where something can be hidden; no way leads there, but players get there on foot. */
        HIDE,
        /** Two in a row are a gate for boats, in the order of the race; no way leads there. */
        BUOY,
        /** A letter box at a house, the block itself; no way leads there. */
        LETTER_BOX,
        /** Only a crossing or a corner of the ways. */
        CROSSING;

        /** Whether ways lead there. */
        public boolean isOnWays() {
            return this != HIDE && this != BUOY && this != LETTER_BOX;
        }
    }

    /**
     * A place for somebody.
     *
     * @param id unique, like {@code home_1}
     * @param feet the block above the floor; in the water the block of the surface
     * @param yaw where they look: 0 is south, 90 is west
     */
    public record Spot(String id, Kind kind, BlockPos feet, float yaw) {}

    /** How one moves along a way. */
    public enum Movement {
        WALK,
        SWIM,
        /** Through the door of a house. */
        DOOR
    }

    /** A straight way between two spots, open in both directions. */
    public record Way(String from, String to, Movement movement) {

        /** The other end; empty if the way does not touch this spot. */
        public Optional<String> other(String id) {
            if (this.from.equals(id)) return Optional.of(this.to);
            return this.to.equals(id) ? Optional.of(this.from) : Optional.empty();
        }
    }

    public TownLayout {
        spots = List.copyOf(spots);
        ways = List.copyOf(ways);
        Set<String> ids = new HashSet<>();
        for (Spot spot : spots) {
            if (!ids.add(spot.id())) throw new IllegalArgumentException("two spots are called " + spot.id());
        }
        for (Way way : ways) {
            if (!ids.contains(way.from()) || !ids.contains(way.to())) {
                throw new IllegalArgumentException("a way without an end: " + way);
            }
        }
    }

    public List<Spot> spots(Kind kind) {
        return this.spots.stream().filter(spot -> spot.kind() == kind).toList();
    }

    public Optional<Spot> spot(String id) {
        return this.spots.stream().filter(spot -> spot.id().equals(id)).findFirst();
    }

    /** All ways that begin or end at this spot. */
    public List<Way> waysFrom(String id) {
        return this.ways.stream().filter(way -> way.other(id).isPresent()).toList();
    }
}
