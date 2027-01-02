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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.race.run.RaceClock;
import de.datenente.cyberente.space.race.run.RaceProgress;
import de.datenente.cyberente.space.race.run.RaceView;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Makes what somebody in a duck boat sees: the way to the next gate, and in the bar how it goes.
 *
 * @param isBedrock who cannot see what is fixed in front of the eyes
 */
public record PondViews(Plugin plugin, TaskScheduler scheduler, Messages messages, Predicate<Player> isBedrock) {

    private static final double MILLIS = 1000.0;

    /** In a race against others, or alone against the clock. */
    RaceView race(Player driver, PondPlace pond, int laps) {
        return new PondView(this, driver, pond, (progress, place, drivers) -> {
            String time = RaceClock.show(RaceClock.millis(progress.ticks()));
            return drivers < 2
                    ? this.messages.text("town.race.bar.alone", gate(progress), progress.lap(), laps, time)
                    : this.messages.text(
                            "town.race.bar.place", gate(progress), progress.lap(), laps, place, drivers, time);
        });
    }

    /** One lap with a limit. */
    public RaceView lap(Player driver, PondPlace pond, long limitMillis) {
        return new PondView(
                this,
                driver,
                pond,
                (progress, place, drivers) -> progress.passedInLap() == 0
                        ? this.messages.text("town.mission.race.first-gate")
                        : this.messages.text(
                                "town.mission.race.left",
                                gate(progress),
                                Math.round(Math.max(0, PondCourse.leftMillis(limitMillis, progress.lapTicks()))
                                        / MILLIS)));
    }

    /** As: gate 2/6, or the finish. */
    Component gate(RaceProgress progress) {
        return progress.passedInLap() == progress.gatesInLap()
                ? this.messages.text("town.race.finish")
                : this.messages.text("town.race.gate", progress.passedInLap() + 1, progress.gatesInLap());
    }
}
