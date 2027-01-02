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
package de.datenente.cyberente.space.build;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.waiting.PutAway;
import de.datenente.cyberente.space.waiting.PutAway.Reason;
import de.datenente.cyberente.space.waiting.ThingsBackEvent;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import de.datenente.cyberente.space.worlds.SafeFall;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Switches {@link BuildMode}. Meanwhile the admin has the {@link AdminItems} and the creative mode, and his own things are
 * {@link PutAway}. They come back with the end of the mode, and that is whenever he leaves his world: with {@code /build}, a
 * death, another world, the end of the visit or of the server. After a crash they come back with the next join.
 */
public final class BuildThings implements Listener {

    private static final long WATCH_TICKS = 20;

    private final BuildMode mode;
    private final AdminItems items;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final WaitingRoom waiting;

    public BuildThings(BuildMode mode, AdminItems items, TaskScheduler scheduler, Messages messages) {
        this.mode = mode;
        this.items = items;
        this.scheduler = scheduler;
        this.messages = messages;
        this.waiting = new WaitingRoom(scheduler);
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        this.scheduler.runOn(player, () -> watch(player), null);
                    }
                },
                WATCH_TICKS,
                WATCH_TICKS);
    }

    /**
     * {@code /build}, or with the items for admins {@code /bases admin setup}. Who builds already and has none gets them.
     * On the player's thread.
     */
    void toggle(Player player, boolean withItems) {
        if (PutAway.isOn(player, Reason.BUILD)) {
            if (withItems && !AdminItems.hasOne(player)) {
                handOut(player);
                return;
            }
            end(player);
            player.saveData();
            this.messages.send(player, "build.ended");
        } else if (player.isDead() || !PutAway.start(player, Reason.BUILD)) {
            this.messages.send(player, "build.not-now");
        } else {
            player.setGameMode(GameMode.CREATIVE);
            this.mode.start(player);
            // What he has just put into a chest must not be in the file as well
            player.saveData();
            this.messages.send(player, "build.started");
            if (withItems) handOut(player);
        }
    }

    private void handOut(Player player) {
        this.messages.send(player, this.items.handOut(player) ? "build.items" : "build.items-none");
    }

    /** What no event tells: the permission is gone, an admin has regrouped the worlds, or Core has changed the items later. */
    private void watch(Player player) {
        if (PutAway.isOn(player, Reason.BUILD)) {
            if (!this.mode.isOn(player)) end(player);
        } else if (this.mode.end(player)) {
            // His things wait in the other worlds
            player.setGameMode(GameMode.SURVIVAL);
        }
    }

    /** Gives back what is his, if he has it not. */
    private void end(Player player) {
        this.mode.end(player);
        if (!PutAway.end(player, Reason.BUILD)) return;
        // He may have been flying
        if (player.getGameMode() != GameMode.CREATIVE) SafeFall.start(this.scheduler, player);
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
        end(event.getPlayer());
    }

    /** Before others look at his items or keep a copy. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        boolean isFlying = PutAway.isOn(player, Reason.BUILD) && player.isFlying();
        end(player);
        // Goes on with the next join
        if (isFlying) SafeFall.slowAnimal(player);
    }

    /** He dies with empty hands: what he has on him are no things to lose, and his own are safe. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (!PutAway.isOn(event.getPlayer(), Reason.BUILD)) return;
        end(event.getPlayer());
        PutAway.dropNothing(event);
    }

    /** Before he is in another world, where Core gives him the items of that one. On Folia every long way is a change. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onLeave(EntityRemoveFromWorldEvent event) {
        if (event.getEntity() instanceof Player player && PutAway.isOn(player, Reason.BUILD)) end(player);
    }

    /** The server stops. On Folia the players belong to other threads: they get their things with the next join. */
    public void close() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (Bukkit.isOwnedByCurrentRegion(player)) end(player);
        }
    }
    // endregion
}
