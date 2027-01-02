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
import de.datenente.cyberente.space.lobby.TutorialPlaces;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Finds a duck that hides somewhere in the hall. Only he sees it. */
final class DuckTask implements TutorialTask {

    /** Hides a duck from everybody but one player. */
    interface Hider {

        /**
         * On the region of the place.
         *
         * @param onFound on the thread of the player
         * @return takes it away, from any thread
         */
        Runnable hide(Player seeker, Location place, Runnable onFound);
    }

    private @Nullable Runnable duck;
    private boolean isOver;
    private volatile boolean isFound;

    private DuckTask() {}

    static TutorialTask begin(Player player, World lobby, TaskScheduler scheduler, Hider hider) {
        DuckTask task = new DuckTask();
        List<Location> hideouts = TutorialPlaces.HIDEOUTS.in(lobby);
        Location place = hideouts.get(ThreadLocalRandom.current().nextInt(hideouts.size()))
                .add(0.5, 0, 0.5);
        place.setYaw(ThreadLocalRandom.current().nextInt(360));
        scheduler.runAt(place, () -> task.hide(player, place, hider));
        return task;
    }

    private synchronized void hide(Player player, Location place, Hider hider) {
        if (this.isOver) return;
        if (!place.getBlock().isPassable()) {
            this.isFound = true;
            return;
        }
        this.duck = hider.hide(player, place, () -> {
            if (!this.isFound) player.playSound(player, Sound.ENTITY_CHICKEN_AMBIENT, 1, 1.2F);
            this.isFound = true;
        });
    }

    @Override
    public String textKey() {
        return "tutorial.task.duck";
    }

    @Override
    public boolean isDone() {
        return this.isFound;
    }

    @Override
    public synchronized void end() {
        this.isOver = true;
        if (this.duck != null) this.duck.run();
        this.duck = null;
    }
}
