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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;

/**
 * Lets a spectator look through an invisible entity that nobody else sees and that moves along a {@link CameraPath}. The game of the
 * player makes the steps smooth, without any mod. He sees himself stand at the end, and the camera flies into him. Runs on the timer of that entity.
 */
final class CameraFlight implements Consumer<TaskHandle> {

    private static final int STEP_TICKS = 2;

    /** A little longer than a step, so the camera never stands still between two. */
    private static final int SMOOTH_TICKS = 3;

    /** The game of the player has to know the entity first. */
    private static final int PATIENCE_TICKS = 60;

    /** Nearer the camera would be inside his head. */
    private static final double INSIDE = 0.7;

    private final TaskScheduler scheduler;
    private final Player guest;
    private final CameraPath path;
    private final ItemDisplay camera;
    private final OwnFigure figure;
    private final Runnable onEnd;
    private int ticks;
    private int waited;
    private boolean isLooking;
    private volatile boolean isOver;

    private CameraFlight(
            TaskScheduler scheduler,
            Player guest,
            CameraPath path,
            ItemDisplay camera,
            OwnFigure figure,
            Runnable onEnd) {
        this.scheduler = scheduler;
        this.guest = guest;
        this.path = path;
        this.camera = camera;
        this.figure = figure;
        this.onEnd = onEnd;
    }

    /**
     * On the thread of the player, who is a spectator at the start of the path.
     *
     * @param onEnd also if he sneaks or it does not work, on his thread; not after {@link #cancel}
     */
    static CameraFlight start(Plugin plugin, TaskScheduler scheduler, Player guest, CameraPath path, Runnable onEnd) {
        Location start = path.at(guest.getWorld(), 0);
        ItemDisplay camera = start.getWorld().spawn(start, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setTeleportDuration(SMOOTH_TICKS);
        });
        guest.showEntity(plugin, camera);
        Location feet = path.at(guest.getWorld(), path.ticks()).subtract(0, guest.getEyeHeight(true), 0);
        OwnFigure figure = OwnFigure.stand(plugin, scheduler, guest, feet);
        CameraFlight flight = new CameraFlight(scheduler, guest, path, camera, figure, onEnd);
        scheduler.runOnTimer(camera, flight, null, STEP_TICKS, STEP_TICKS);
        return flight;
    }

    @Override
    public void accept(TaskHandle task) {
        if (this.isOver) return;
        if (!this.isLooking) {
            lookThrough();
            return;
        }
        this.ticks += STEP_TICKS;
        if (this.ticks >= this.path.ticks() || !this.camera.equals(this.guest.getSpectatorTarget())) {
            end();
            return;
        }
        Location next = this.path.at(this.camera.getWorld(), this.ticks);
        if (next.distance(this.path.at(this.camera.getWorld(), this.path.ticks())) < INSIDE) this.figure.remove();
        this.camera.teleportAsync(next, TeleportCause.PLUGIN);
    }

    private void lookThrough() {
        this.waited += STEP_TICKS;
        if (this.waited >= PATIENCE_TICKS) {
            end();
            return;
        }
        if (!this.camera.getTrackedBy().contains(this.guest)) return;
        this.isLooking = true;
        this.scheduler.runOn(
                this.guest,
                () -> {
                    if (this.isOver) return;
                    // On Folia the rules of the world he comes from give him another game mode only now
                    BeforeTutorial.takeOff(this.guest);
                    this.guest.setSpectatorTarget(this.camera);
                },
                null);
    }

    private void end() {
        if (this.isOver) return;
        cancel();
        this.scheduler.runOn(this.guest, this.onEnd, null);
    }

    /** From any thread. The player stays a spectator where he is. */
    void cancel() {
        this.isOver = true;
        this.figure.remove();
        this.scheduler.runOn(
                this.guest,
                () -> {
                    if (this.camera.equals(this.guest.getSpectatorTarget())) this.guest.setSpectatorTarget(null);
                },
                null);
        this.scheduler.runOn(this.camera, this.camera::remove, null);
    }
}
