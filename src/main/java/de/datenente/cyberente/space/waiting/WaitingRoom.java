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
package de.datenente.cyberente.space.waiting;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Whoever has no room for his {@link WaitingItems} gets them as soon as there is some. */
public final class WaitingRoom {

    private static final long LOOK_AGAIN_TICKS = 5 * 20;

    private final TaskScheduler scheduler;

    /** Those somebody already looks after. */
    private final Set<UUID> waiting = ConcurrentHashMap.newKeySet();

    public WaitingRoom(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    public WaitingItems of(Player player) {
        return new WaitingItems(player, () -> lookAgain(player));
    }

    private void lookAgain(Player player) {
        UUID uuid = player.getUniqueId();
        if (!this.waiting.add(uuid)) return;
        Object next = this.scheduler.runOnLater(
                player,
                () -> {
                    this.waiting.remove(uuid);
                    of(player).handBack();
                },
                () -> this.waiting.remove(uuid),
                LOOK_AGAIN_TICKS);
        // He is leaving
        if (next == null) this.waiting.remove(uuid);
    }

    /** On the player's thread, if he is here; later at the earliest after so many ticks. */
    public void visit(UUID player, long ticks, Consumer<Player> work) {
        // He may be back with a new body
        Runnable find = () -> {
            Player here = Bukkit.getPlayer(player);
            if (here != null) this.scheduler.runOn(here, () -> work.accept(here), null);
        };
        if (ticks <= 0) this.scheduler.runGlobal(find);
        else this.scheduler.runGlobalLater(find, ticks);
    }
}
