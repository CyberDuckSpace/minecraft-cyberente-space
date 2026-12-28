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
package de.datenente.cyberente.space.missions;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The mission a party has accepted, at one moment. Who is in the party is not in it: that is up to Core.
 *
 * @param id another one for each accepted mission
 * @param stage its number, that of the player who has accepted it
 * @param delivered of all together, with {@link PartyMode#TOGETHER}
 * @param daily whose daily mission it is, null for nobody
 * @param workers with {@link PartyMode#ALONE}, who has done something
 * @param active false once it is finished or given up
 * @param failed why it is over, null if it is not or was finished or given up
 * @param usedMillis of the time limit, see {@link Failing}
 * @param version higher after each change of the party
 */
record PartyRun(
        UUID party,
        String id,
        String mission,
        int stage,
        PartyMode mode,
        int delivered,
        @Nullable UUID daily,
        Map<UUID, Worker> workers,
        boolean active,
        @Nullable FailReason failed,
        long usedMillis,
        int version) {

    private static final String SEED = "party/";

    /** @param done whether the player has finished it while others still work on it */
    record Worker(int delivered, boolean done) {

        static final Worker NEW = new Worker(0, false);
    }

    PartyRun {
        workers = Map.copyOf(workers);
    }

    Worker worker(UUID player) {
        return this.workers.getOrDefault(player, Worker.NEW);
    }

    /** Whether a member still has to do something. */
    boolean isOpenFor(UUID player) {
        return this.active && !worker(player).done();
    }

    /** What counts for this player. */
    int deliveredBy(UUID player) {
        return this.mode == PartyMode.TOGETHER ? this.delivered : worker(player).delivered();
    }

    /** Whether the player has reached the goal; false if it was given up. */
    boolean isFinishedFor(UUID player, Mission found) {
        return this.mode == PartyMode.TOGETHER
                ? this.delivered >= found.stageAfter(this.stage - 1).goal()
                : worker(player).done();
    }

    boolean isDailyOf(UUID player) {
        return player.equals(this.daily);
    }

    /** The mission as that of one member; empty if the player has nothing to do in it. All have the same target. */
    Optional<Assignment> assignment(UUID player, Mission found) {
        if (!isOpenFor(player)) return Optional.empty();
        MissionProgress progress = new MissionProgress(
                this.stage - 1,
                true,
                deliveredBy(player),
                0,
                isDailyOf(player) ? this.stage : 0,
                0,
                true,
                this.usedMillis,
                false);
        return Optional.of(new Assignment(player, found, progress, SEED + this.id, this.mode));
    }

    /** Whether the mission is this run. */
    boolean isRunOf(Assignment assignment) {
        return assignment.isParty() && assignment.seed().equals(SEED + this.id);
    }
}
