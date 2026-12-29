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
package de.datenente.cyberente.space.missions.haul;

import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyOwner;
import de.datenente.cyberente.space.missions.Assignment;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The object of one step of a mission. It is in the world, in a freighter or on its way between the two, never in both: the
 * {@link HaulWork} has one for each step.
 */
final class HaulCargo implements HeavyOwner {

    /** After this long in a freighter it is back at its start: the ship can be lost with it. */
    private static final long MAX_TRIP_MILLIS = 30 * 60 * 1000L;

    /** @param since in milliseconds */
    record Aboard(UUID freighter, long since) {}

    private final HaulWork work;
    private final HaulTask task;
    private final UUID first;
    private final String stage;
    private final String step;

    /** It is being counted at the moment. */
    final AtomicBoolean arriving = new AtomicBoolean();

    /** It just came out of a freighter, and has to leave it before it can go in again. */
    volatile boolean fresh;

    /** Somebody has picked it up: it does not lie at its start any more. */
    volatile boolean moved;

    /** Where it was held at the last check. */
    volatile @Nullable Location seen;

    volatile @Nullable HeavyObject object;
    volatile @Nullable Aboard aboard;

    HaulCargo(HaulWork work, HaulTask task, Assignment assignment) {
        this.work = work;
        this.task = task;
        this.first = assignment.player();
        this.stage = assignment.stageId();
        this.step = assignment.stepId();
    }

    HaulTask task() {
        return this.task;
    }

    /** For whom it appeared. */
    UUID first() {
        return this.first;
    }

    String stage() {
        return this.stage;
    }

    String step() {
        return this.step;
    }

    boolean belongsTo(Assignment assignment) {
        return this.step.equals(assignment.stepId());
    }

    boolean isIn(UUID freighter) {
        Aboard where = this.aboard;
        return where != null && where.freighter().equals(freighter);
    }

    boolean isLost() {
        Aboard where = this.aboard;
        return where != null && System.currentTimeMillis() - where.since() > MAX_TRIP_MILLIS;
    }

    @Override
    public boolean mayMove(Player player) {
        return !this.arriving.get() && this.work.isWorking(player.getUniqueId(), this);
    }

    @Override
    public void check(HeavyObject here) {
        this.work.check(this, here);
    }

    @Override
    public void gone(HeavyObject here) {
        this.object = null;
        if (this.aboard == null) this.work.forget(this);
    }
}
