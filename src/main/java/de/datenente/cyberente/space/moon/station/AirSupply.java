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
package de.datenente.cyberente.space.moon.station;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Looks for the air generator of a tight room: in the room, at the end of a duct that touches it, or in another tight room
 * that a duct leads to. Ducts are followed first, that costs little; rooms are only looked at if there is nothing else, small
 * ones before caves.
 */
final class AirSupply {

    /** Ducts of one search, whatever way they take. */
    static final int MAX_DUCTS = 512;

    /** Blocks of air in other rooms of one search. */
    static final int MAX_BLOCKS = 30_000;

    /** Looked at first: rooms players build are small, caves are not. */
    private static final int SMALL_ROOM = 1_000;

    /** What a block is for the way of the air. */
    enum Part {
        NONE,
        DUCT,
        /** With its base, so it works. */
        GENERATOR,
        /** Not loaded, or in another region (Folia). */
        UNKNOWN
    }

    /** The devices in a world. */
    interface Devices {

        Part part(BlockPos pos);

        /** Whether it is the metal below a generator: ducts may end there as well. */
        boolean isBase(BlockPos pos);
    }

    enum Result {
        FOUND,
        NONE,
        /** Nothing found, but a part of the way is not loaded. */
        UNKNOWN
    }

    private final AirScan.Blocks blocks;
    private final Devices devices;

    private final Set<BlockPos> ducts = new HashSet<>();
    private final Deque<BlockPos> next = new ArrayDeque<>();

    /** Air beside ducts, nobody knows yet of what. */
    private final Deque<BlockPos> openings = new ArrayDeque<>();

    /** The same, too big for the first look. */
    private final Deque<BlockPos> bigOpenings = new ArrayDeque<>();

    /** The air that is known, of rooms and of the outside. */
    private final List<Set<BlockPos>> known = new ArrayList<>();

    /** The part of big rooms and caves that the first look has seen. */
    private final List<Set<BlockPos>> begun = new ArrayList<>();

    private int looked;
    private boolean found;
    private boolean unknown;

    private AirSupply(AirScan.Blocks blocks, Devices devices) {
        this.blocks = blocks;
        this.devices = devices;
    }

    /**
     * What was found.
     *
     * @param looked how many blocks of air in other rooms it took
     */
    record Found(Result result, int looked) {}

    /**
     * @param inside the air of the room
     * @param walls the blocks around it
     */
    static Found of(Set<BlockPos> inside, Collection<BlockPos> walls, AirScan.Blocks blocks, Devices devices) {
        AirSupply supply = new AirSupply(blocks, devices);
        supply.known.add(inside);
        supply.search(walls);
        Result result = supply.found ? Result.FOUND : supply.unknown ? Result.UNKNOWN : Result.NONE;
        return new Found(result, supply.looked);
    }

    private void search(Collection<BlockPos> walls) {
        walls.forEach(this::reach);
        while (!this.found) {
            if (!this.next.isEmpty()) follow(this.next.remove());
            else if (!this.openings.isEmpty()) lookAround(this.openings.remove());
            else if (!this.bigOpenings.isEmpty()) lookFurther(this.bigOpenings.remove());
            else return;
        }
    }

    private Part reach(BlockPos pos) {
        Part part = this.devices.part(pos);
        switch (part) {
            case DUCT -> {
                if (this.ducts.size() < MAX_DUCTS && this.ducts.add(pos)) this.next.add(pos);
            }
            case GENERATOR -> this.found = true;
            case UNKNOWN -> this.unknown = true;
            case NONE -> {}
        }
        return part;
    }

    private void follow(BlockPos duct) {
        for (BlockPos beside : AirScan.neighbours(duct)) {
            if (reach(beside) != Part.NONE) continue;
            if (this.devices.isBase(beside)) this.found = true;
            else if (this.blocks.kind(beside) == AirScan.Kind.OPEN) this.openings.add(beside);
        }
    }

    // region Rooms
    private void lookAround(BlockPos opening) {
        if (isIn(this.known, opening) || isIn(this.begun, opening)) return;
        AirScan.Found room = scan(opening, SMALL_ROOM);
        if (room.result() != AirScan.Result.TOO_BIG) {
            enter(room);
            return;
        }
        this.begun.add(room.inside());
        this.bigOpenings.add(opening);
    }

    private void lookFurther(BlockPos opening) {
        if (isIn(this.known, opening) || this.looked >= MAX_BLOCKS) return;
        enter(scan(opening, AirScan.MAX_BLOCKS));
    }

    private AirScan.Found scan(BlockPos opening, int maxBlocks) {
        AirScan.Found room = AirScan.from(opening, this.blocks, Math.min(maxBlocks, MAX_BLOCKS - this.looked));
        this.looked += room.inside().size();
        return room;
    }

    /** Only a tight room hands the air on. */
    private void enter(AirScan.Found room) {
        this.known.add(room.inside());
        if (room.result() == AirScan.Result.UNKNOWN) this.unknown = true;
        if (room.result() == AirScan.Result.TIGHT) room.walls().keySet().forEach(this::reach);
    }

    private static boolean isIn(List<Set<BlockPos>> rooms, BlockPos pos) {
        return rooms.stream().anyMatch(room -> room.contains(pos));
    }
    // endregion
}
