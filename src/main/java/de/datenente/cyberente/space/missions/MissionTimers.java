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

import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * How much of their time limits the players on this server have used. Counted here every second and saved now and then, so
 * the database does not have to be asked. From any thread.
 */
final class MissionTimers {

    /**
     * @param last how the mission stood when it was counted
     * @param used in milliseconds
     * @param saved what the database knows of it
     */
    private record Timer(Assignment last, long used, long saved) {}

    /** By the seed: a party has one for all. */
    private final Map<String, Timer> timers = new ConcurrentHashMap<>();

    /** Milliseconds; another server, or this one before a restart, can know more. */
    private long used(Assignment assignment) {
        Timer timer = this.timers.get(assignment.seed());
        long saved = assignment.progress().usedMillis();
        return timer == null ? saved : Math.max(timer.used(), saved);
    }

    /** What is left in milliseconds, empty without a limit. */
    OptionalLong left(Assignment assignment) {
        Failing failing = assignment.mission().failing();
        if (!failing.hasLimit() || !assignment.progress().active()) return OptionalLong.empty();
        return OptionalLong.of(
                Math.max(0, failing.limitMillis(assignment.progress().stage(assignment.mission())) - used(assignment)));
    }

    void count(Assignment assignment, long millis) {
        long used = used(assignment) + millis;
        this.timers.compute(
                assignment.seed(),
                (seed, before) -> new Timer(
                        assignment, used, before == null ? assignment.progress().usedMillis() : before.saved()));
    }

    /** Hands out what the database does not know yet. */
    void save(Predicate<Assignment> which, BiConsumer<Assignment, Long> save) {
        for (Timer timer : List.copyOf(this.timers.values())) {
            if (timer.used() == timer.saved() || !which.test(timer.last())) continue;
            this.timers.computeIfPresent(
                    timer.last().seed(), (seed, now) -> new Timer(now.last(), now.used(), timer.used()));
            save.accept(timer.last(), timer.used());
        }
    }

    /** They are over, or somebody else counts them. */
    void forget(Predicate<Assignment> which) {
        this.timers.values().removeIf(timer -> which.test(timer.last()));
    }
}
