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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/** A car that somebody drives for a while, see {@link LentCars}. On its region, if nothing else is said. */
public final class LentCar {

    private final TaskScheduler scheduler;
    private final CarFleet fleet;
    private final Car car;
    private final Consumer<Player> onClick;

    LentCar(TaskScheduler scheduler, CarFleet fleet, Car car, Consumer<Player> onClick) {
        this.scheduler = scheduler;
        this.fleet = fleet;
        this.car = car;
        this.onClick = onClick;
    }

    void click(Player player) {
        this.onClick.accept(player);
    }

    boolean is(Car other) {
        return this.car == other;
    }

    /**
     * Puts somebody at the wheel. They have to be next to it.
     *
     * @return whether they sit there now
     */
    public boolean seat(Player player) {
        if (isGone() || this.car.driver() != null || player.isInsideVehicle()) return false;
        if (!this.fleet.boarding.seat(player, this.car.seat())) return false;
        this.fleet.started(player, this.car);
        return true;
    }

    /** From any thread. */
    public boolean isGone() {
        return this.car.isRemoved();
    }

    public boolean isDrivenBy(Player player) {
        return player.equals(this.car.driver());
    }

    /** Whether it has to stand still, whatever its driver does. From any thread. */
    public void hold(boolean isHeld) {
        this.car.hold(isHeld);
    }

    /**
     * Takes it away; whoever sits in it gets out. Also when it is gone: while cars are off its root is still there, and a new
     * car would come from it. From any thread.
     */
    public void takeBack() {
        this.scheduler.runOn(
                isGone() ? this.car.root() : this.car.seat(),
                () -> {
                    this.fleet.dissolve(this.car);
                    this.fleet.take(this.car.root());
                },
                null);
    }
}
