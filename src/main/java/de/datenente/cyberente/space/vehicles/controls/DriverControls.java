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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The {@link OwnControls} of everybody online. Until they are loaded everything is as usual, and nothing can be changed:
 * it would replace what is saved.
 */
public final class DriverControls implements ControlChoice, Listener {

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final Function<UUID, CompletableFuture<OwnControls>> load;
    private final BiFunction<UUID, OwnControls, CompletableFuture<Void>> save;
    private final ControlStyle style;

    private final Map<UUID, OwnControls> known = new ConcurrentHashMap<>();
    /** The last save of each player: the next one waits for it. */
    private final Map<UUID, CompletableFuture<Void>> saving = new ConcurrentHashMap<>();

    public DriverControls(
            TaskScheduler scheduler,
            Messages messages,
            Function<UUID, CompletableFuture<OwnControls>> load,
            BiFunction<UUID, OwnControls, CompletableFuture<Void>> save,
            ControlStyle style) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.load = load;
        this.save = save;
        this.style = style;
    }

    @Override
    public ControlLayout of(Player driver, ControlGroup group) {
        return of(driver).of(group, this.style.isOneItem(driver));
    }

    OwnControls of(Player player) {
        return this.known.getOrDefault(player.getUniqueId(), OwnControls.USUAL);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        load(event.getPlayer());
    }

    private void load(Player player) {
        UUID id = player.getUniqueId();
        this.load
                .apply(id)
                .thenAccept(controls -> this.scheduler.runOn(
                        player,
                        () -> {
                            if (this.known.putIfAbsent(id, controls) == null) takeOver(player, controls);
                        },
                        null));
    }

    private void takeOver(Player player, OwnControls controls) {
        if (!controls.hadOneItem()) return;
        this.style.takeOverOneItem(player);
        change(player, controls.withoutOneItem());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.known.remove(event.getPlayer().getUniqueId());
    }

    /** From now on, also on the other servers. On the thread of the player. */
    void change(Player player, OwnControls controls) {
        UUID id = player.getUniqueId();
        if (!this.known.containsKey(id)) {
            this.messages.send(player, "common.database-unavailable");
            load(player);
            return;
        }
        this.known.put(id, controls);
        CompletableFuture<Void> before = this.saving.getOrDefault(id, CompletableFuture.completedFuture(null));
        CompletableFuture<Void> now =
                before.handle((done, error) -> done).thenCompose(done -> this.save.apply(id, controls));
        this.saving.put(id, now);
        now.whenComplete((done, error) -> {
            this.saving.remove(id, now);
            if (error != null) this.messages.send(player, "common.database-unavailable");
        });
    }
}
