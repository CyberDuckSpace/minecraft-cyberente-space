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
package de.datenente.cyberente.space.race.times;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.run.RaceClock;
import de.datenente.cyberente.space.race.times.RaceTimes.BestTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;

/** The best times as text, for the boards and the menus. From any thread. */
public final class TimesBoard {

    /** The first three stand out. */
    private static final List<String> MEDALS = List.of("race.times.gold", "race.times.silver", "race.times.bronze");

    private final Messages messages;
    private final RaceTimes times;
    private final List<TimedCourse> courses;

    /** As they were read last. */
    private volatile Map<TimedCourse, List<BestTime>> best = Map.of();

    /** @param courses that it knows */
    public TimesBoard(Messages messages, RaceTimes times, List<? extends TimedCourse> courses) {
        this.messages = messages;
        this.times = times;
        this.courses = List.copyOf(courses);
    }

    /** Reads them anew, also those of the other servers. Without a database the last ones stay. */
    public CompletableFuture<Void> refresh() {
        if (!this.times.isAvailable()) return CompletableFuture.completedFuture(null);
        return this.times
                .best(this.courses)
                .thenAccept(found -> this.best = Map.copyOf(found))
                .exceptionally(error -> null);
    }

    /** The name of the course with its best times below. */
    public Component text(TimedCourse course) {
        Component text = this.messages
                .text("race.times.course", this.messages.text(course.messageKey()))
                .appendNewline()
                .append(this.messages.text("race.times.line"));
        List<BestTime> found = this.best.getOrDefault(course, List.of());
        if (found.isEmpty()) return text.appendNewline().append(this.messages.text("race.times.none"));
        for (int place = 0; place < found.size(); place++) {
            BestTime time = found.get(place);
            text = text.appendNewline()
                    .append(this.messages.text(
                            place < MEDALS.size() ? MEDALS.get(place) : "race.times.row",
                            place + 1,
                            time.player(),
                            RaceClock.show(time.millis())));
        }
        return text;
    }
}
