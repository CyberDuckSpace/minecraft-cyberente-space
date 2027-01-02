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
package de.datenente.cyberente.space.town.times;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.race.run.RaceClock;
import de.datenente.cyberente.space.race.times.RaceTimes;
import de.datenente.cyberente.space.race.times.TimedCourse;
import de.datenente.cyberente.space.race.times.TimesBoard;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** The best laps on the pond, in the same table as those of the car races. */
public final class PondTimes {

    /** The buoys of the pond and the way through them. Whoever changes one of them changes the id, so that the times can be compared. */
    private record Pond(String id, String messageKey) implements TimedCourse {}

    public static final TimedCourse COURSE = new Pond("quakenburg_pond_2", "town.times.course");

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final RaceTimes times;
    private final TimesBoard board;

    public PondTimes(TaskScheduler scheduler, Messages messages, RaceTimes times) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.times = times;
        this.board = new TimesBoard(messages, times, List.of(COURSE));
    }

    /** Somebody has finished a lap. Tells them how long it took. On their thread. */
    public void finished(Player player, long millis) {
        String shown = RaceClock.show(millis);
        this.messages.send(player, "town.times.lap", shown);
        // Without a database there are no best times
        this.times
                .add(COURSE, player.getUniqueId(), player.getName(), millis)
                .thenCompose(isBest -> isBest ? praise(player, shown) : CompletableFuture.completedFuture(null))
                .exceptionally(error -> null);
    }

    private CompletableFuture<Void> praise(Player player, String shown) {
        this.scheduler.runOn(player, () -> this.messages.send(player, "town.times.record", shown), null);
        return refresh();
    }

    /** Reads them anew, also those of the other servers. */
    CompletableFuture<Void> refresh() {
        return this.board.refresh();
    }

    /**
     * Reads them anew and goes on, also without a database.
     *
     * @param then runs on the thread of the player
     */
    public void refreshFor(Player player, Runnable then) {
        refresh().thenRun(() -> this.scheduler.runOn(player, then, null));
    }

    /** As they were read last. From any thread. */
    public Component text() {
        return this.board.text(COURSE);
    }
}
