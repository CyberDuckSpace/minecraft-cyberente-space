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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * One step at a time per player: while the database works on one, further clicks are ignored. The answer comes back on the
 * player's thread.
 */
final class MissionSteps {

    /** While another step of the player is saved, the next one waits for this long. */
    static final long RETRY_TICKS = 5L;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    MissionSteps(Logger logger, TaskScheduler scheduler, Messages messages) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
    }

    boolean isBusy(UUID player) {
        return this.busy.contains(player);
    }

    /** Whoever gets true has to call {@link #end}. */
    boolean begin(UUID player) {
        return this.busy.add(player);
    }

    void end(UUID player) {
        this.busy.remove(player);
    }

    /** Runs {@code work} and then {@code next}, or {@code undo} if it failed, on the player's thread. */
    <T> void step(Player player, Supplier<CompletableFuture<T>> work, Runnable undo, Consumer<T> next) {
        UUID uuid = player.getUniqueId();
        if (!begin(uuid)) return;
        work.get()
                .whenComplete((answer, error) -> run(
                        player,
                        () -> {
                            end(uuid);
                            if (error != null) {
                                this.logger.warning(
                                        uuid + " left while the database failed, handed in items may be lost");
                            }
                        },
                        () -> {
                            end(uuid);
                            if (error == null) {
                                next.accept(answer);
                                return;
                            }
                            undo.run();
                            this.messages.send(player, "mission.unavailable");
                        }));
    }

    /** Like {@link #begin} for what is not done by the player: waits until their step is saved. */
    <T> CompletableFuture<T> inTurn(UUID player, Supplier<CompletableFuture<T>> work) {
        CompletableFuture<T> answer = new CompletableFuture<>();
        inTurn(player, work, answer);
        return answer;
    }

    private <T> void inTurn(UUID player, Supplier<CompletableFuture<T>> work, CompletableFuture<T> answer) {
        if (!begin(player)) {
            this.scheduler.runGlobalLater(() -> inTurn(player, work, answer), RETRY_TICKS);
            return;
        }
        work.get().whenComplete((value, error) -> {
            end(player);
            if (error == null) answer.complete(value);
            else answer.completeExceptionally(error);
        });
    }

    /** On the player's thread, or {@code gone} if the player has left. */
    void run(Player player, Runnable gone, Runnable task) {
        if (this.scheduler.runOn(player, task, gone) == null) gone.run();
    }
}
