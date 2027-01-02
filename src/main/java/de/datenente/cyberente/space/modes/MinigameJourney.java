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
package de.datenente.cyberente.space.modes;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.travel.TravelFade;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The way into a minigame and back. */
public final class MinigameJourney {

    /** Where the minigame is. */
    public interface Destination {

        Component name();

        /** Whether the world belongs to the minigame, also while it is closed. From any thread. */
        boolean isHere(World world);

        /** The world players come to; empty while the minigame is closed. From any thread. */
        Optional<World> world();

        /** Where this player arrives, asked on his thread. */
        CompletableFuture<Location> arrival(Player player, World world);
    }

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TravelFade fade;
    private final Supplier<Location> home;
    private final Destination destination;

    /** @param home where players go who leave, asked on the global region */
    public MinigameJourney(
            TaskScheduler scheduler,
            Messages messages,
            TravelFade fade,
            Supplier<Location> home,
            Destination destination) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.fade = fade;
        this.home = home;
        this.destination = destination;
    }

    /** Whether there is somewhere to go. From any thread. */
    public boolean isOpen() {
        return this.destination.world().isPresent();
    }

    /** On the player's thread. */
    public void enter(Player player) {
        if (this.destination.isHere(player.getWorld())) {
            this.messages.send(player, "game.already-here");
            return;
        }
        this.destination
                .world()
                .ifPresentOrElse(
                        world -> bring(player, world),
                        () -> this.messages.send(player, "game.closed", this.destination.name()));
    }

    /**
     * To where everybody arrives, also if he is in the minigame already. On the player's thread.
     *
     * @return whether he is there, always completes; on any thread
     */
    public CompletableFuture<Boolean> bring(Player player) {
        return this.destination
                .world()
                .map(world -> bring(player, world))
                .orElseGet(() -> CompletableFuture.completedFuture(false));
    }

    private CompletableFuture<Boolean> bring(Player player, World world) {
        CompletableFuture<Boolean> arrived = new CompletableFuture<>();
        Runnable gone = () -> arrived.complete(false);
        this.destination.arrival(player, world).whenComplete((place, error) -> {
            if (error != null) {
                arrived.completeExceptionally(error);
                return;
            }
            Runnable go = () -> depart(player, place).whenComplete((isThere, problem) -> {
                if (problem == null) arrived.complete(isThere);
                else arrived.completeExceptionally(problem);
            });
            if (this.scheduler.runOn(player, go, gone) == null) gone.run();
        });
        return arrived;
    }

    /**
     * On the player's thread.
     *
     * @return false if he is somewhere else
     */
    public boolean leave(Player player) {
        if (!this.destination.isHere(player.getWorld())) return false;
        this.scheduler.runGlobal(() -> {
            Location target = this.home.get();
            this.scheduler.runOn(player, () -> depart(player, target), null);
        });
        return true;
    }

    private CompletableFuture<Boolean> depart(Player player, Location target) {
        return this.fade.depart(player, target, () -> {
            // What it drops belongs to this world
            player.closeInventory();
            // Folia moves nobody who rides something
            player.leaveVehicle();
            return player.teleportAsync(target);
        });
    }
}
