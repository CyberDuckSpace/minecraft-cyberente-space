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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.LeaderPosts;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Lets the leaders appear at the stops. Who stands there anyway is used as he is, all others are only seen by their guest. */
final class Guides {

    /**
     * Somebody who tells about a stop.
     *
     * @param isOwn whether he is only there for this guest
     */
    record Guide(Entity figure, boolean isOwn) {}

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final LeaderPosts posts;

    Guides(Plugin plugin, TaskScheduler scheduler, Messages messages, LeaderPosts posts) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.messages = messages;
        this.posts = posts;
    }

    /** From any thread. Empty if somebody has built at the stop, or if nobody could appear. */
    CompletableFuture<Optional<Guide>> call(TutorialStop stop, World lobby) {
        CompletableFuture<Optional<Guide>> answer = new CompletableFuture<>();
        Location place = stop.spot().guide(lobby);
        lobby.getChunkAtAsync(place)
                .thenCompose(chunk -> lobby.getChunkAtAsync(stop.spot().guest(lobby)))
                .whenComplete((chunk, error) -> {
                    if (error != null) {
                        answer.completeExceptionally(error);
                        return;
                    }
                    this.scheduler.runAt(place, () -> {
                        try {
                            answer.complete(appear(stop, lobby, place));
                        } catch (RuntimeException ex) {
                            answer.completeExceptionally(ex);
                        }
                    });
                });
        return answer;
    }

    /** On the region of the place. */
    private Optional<Guide> appear(TutorialStop stop, World lobby, Location place) {
        if (!stop.spot().isFree(lobby)) return Optional.empty();
        Optional<Entity> present = this.posts
                .present(lobby, stop.guide())
                .filter(figure -> figure.getLocation().distanceSquared(place) < 1);
        if (present.isPresent()) return present.map(figure -> new Guide(figure, false));
        Entity own = this.posts.appear(
                stop.guide(), place, stop.guide().name(this.messages), figure -> figure.setVisibleByDefault(false));
        return own.isValid() ? Optional.of(new Guide(own, true)) : Optional.empty();
    }

    /** On the thread of the guest. */
    void show(Player guest, Guide guide) {
        if (guide.isOwn()) guest.showEntity(this.plugin, guide.figure());
    }

    /** From any thread. */
    void dismiss(Guide guide) {
        if (guide.isOwn()) this.scheduler.runOn(guide.figure(), guide.figure()::remove, null);
    }
}
