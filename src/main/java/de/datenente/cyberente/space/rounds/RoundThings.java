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
package de.datenente.cyberente.space.rounds;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.waiting.PutAway;
import de.datenente.cyberente.space.waiting.PutAway.Reason;
import de.datenente.cyberente.space.waiting.ThingsBackEvent;
import de.datenente.cyberente.space.waiting.WaitingItems;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The own things of those who play with {@link RoundHands#EMPTY}: they are {@link PutAway} and come back with the end of the round for
 * him, however that comes. After a crash they come back with the next join.
 */
final class RoundThings implements Listener {

    private static final long WATCH_TICKS = 20;

    private final TaskScheduler scheduler;
    private final boolean isFolia;
    private final WaitingRoom waiting;

    /** @param isFolia there every long way looks as if somebody left the world */
    RoundThings(TaskScheduler scheduler, boolean isFolia) {
        this.scheduler = scheduler;
        this.isFolia = isFolia;
        this.waiting = new WaitingRoom(scheduler);
    }

    /**
     * Also gives back what no event tells of, for example to somebody who comes back into the game or to life.
     *
     * @param hasEmptyHands whether a player plays with empty hands right now, from any thread
     */
    void start(Predicate<UUID> hasEmptyHands) {
        this.scheduler.runGlobalTimer(
                task -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (hasEmptyHands.test(player.getUniqueId())) continue;
                        this.scheduler.runOn(player, () -> giveBack(player), null);
                    }
                },
                WATCH_TICKS,
                WATCH_TICKS);
    }

    /**
     * On his thread.
     *
     * @return false if it is not possible now, then he still has everything
     */
    boolean putAway(Player player) {
        // Of the round before
        end(player);
        if (isDying(player) || !PutAway.start(player, Reason.ROUND)) return false;
        // What he has just put into a chest must not be in the file as well
        WaitingItems.save(player);
        return true;
    }

    /** If there is something; the dead get it once they live again. On his thread. */
    void giveBack(Player player) {
        if (!isDying(player)) end(player);
    }

    /** While somebody changes the world, isDead() is true for the living as well. */
    private static boolean isDying(Player player) {
        return player.getHealth() <= 0;
    }

    private void end(Player player) {
        if (!PutAway.end(player, Reason.ROUND)) return;
        this.scheduler.runOn(
                player,
                () -> {
                    this.waiting.of(player).handBack();
                    new ThingsBackEvent(player).callEvent();
                },
                null);
    }

    // region Ends
    /** Right after Core, which changes the items for the world before anybody else sees them. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        giveBack(event.getPlayer());
    }

    /** Before others look at his items or keep a copy. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        end(event.getPlayer());
    }

    /** What he has found stays with him until he gets his own things, so it is no loot and in no head. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (PutAway.isOn(event.getPlayer(), Reason.ROUND)) PutAway.dropNothing(event);
    }

    /** Before he is in another world, where Core gives him the items of that one. On Folia they wait until he comes back. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onLeave(EntityRemoveFromWorldEvent event) {
        if (!this.isFolia && event.getEntity() instanceof Player player) giveBack(player);
    }
    // endregion
}
