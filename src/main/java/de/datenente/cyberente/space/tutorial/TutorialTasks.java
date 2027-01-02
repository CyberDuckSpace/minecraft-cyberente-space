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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Gives players their {@link TutorialTask}s. */
final class TutorialTasks {

    private final TaskScheduler scheduler;
    private final SuitItems suits;
    private final LentCars cars;
    private final Set<Integer> takenLots = ConcurrentHashMap.newKeySet();

    TutorialTasks(TaskScheduler scheduler, SuitItems suits, LentCars cars) {
        this.scheduler = scheduler;
        this.suits = suits;
        this.cars = cars;
    }

    /** Empty if he cannot do it at the moment. On his thread. */
    Optional<TutorialTask> begin(TutorialStop.TaskKind kind, Player player, World lobby) {
        return switch (kind) {
            case MENU -> Optional.of(new MenuTask());
            case SUIT -> SuitTask.begin(player, this.suits);
            case RIDE -> RideTask.begin(player, lobby, this.scheduler, this.cars, this.takenLots);
        };
    }
}
