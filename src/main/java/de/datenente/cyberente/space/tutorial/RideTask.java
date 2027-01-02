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
import de.datenente.cyberente.space.lobby.TutorialSpot;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Gets into a car that is only there for him and does not drive away. */
final class RideTask implements TutorialTask {

    private static final String COLOR = "orange";
    private static final LentCars.Kind CAR = new LentCars.Kind("sports", 20);

    private final Player player;
    private final Runnable leaveLot;

    /** What came of putting it there; from any thread. */
    private volatile @Nullable LentCar car;

    private volatile boolean isMissing;
    private volatile boolean isOver;
    private boolean isBoarded;

    private RideTask(Player player, Runnable leaveLot) {
        this.player = player;
        this.leaveLot = leaveLot;
    }

    /**
     * Empty if there is no room for a car, as others have theirs there.
     *
     * @param taken the numbers of the lots with a car, shared by all
     */
    static Optional<TutorialTask> begin(
            Player player, World lobby, TaskScheduler scheduler, LentCars cars, Set<Integer> taken) {
        List<Location> lots = TutorialSpot.carLots(lobby);
        for (int lot = 0; lot < lots.size(); lot++) {
            int number = lot;
            if (!taken.add(number)) continue;
            RideTask task = new RideTask(player, () -> taken.remove(number));
            Location place = lots.get(lot);
            scheduler.runAt(place, () -> task.park(cars, place));
            return Optional.of(task);
        }
        return Optional.empty();
    }

    /** On the region of the lot. */
    private void park(LentCars cars, Location place) {
        if (this.isOver || !place.getBlock().isPassable()) {
            this.isMissing = true;
            return;
        }
        Optional<LentCar> parked = cars.lend(place, CAR, COLOR, this::board);
        parked.ifPresent(lent -> lent.hold(true));
        this.car = parked.orElse(null);
        this.isMissing = parked.isEmpty();
        // He has left in the meantime
        if (this.isOver) parked.ifPresent(LentCar::takeBack);
    }

    private void board(Player clicker) {
        LentCar parked = this.car;
        if (clicker.equals(this.player) && parked != null) parked.seat(clicker);
    }

    @Override
    public String textKey() {
        return "tutorial.task.vehicle";
    }

    @Override
    public boolean isDone() {
        LentCar parked = this.car;
        if (parked != null && parked.isDrivenBy(this.player)) this.isBoarded = true;
        return this.isBoarded || this.isMissing || parked != null && parked.isGone();
    }

    @Override
    public void end() {
        this.isOver = true;
        LentCar parked = this.car;
        if (parked != null) parked.takeBack();
        this.leaveLot.run();
    }
}
