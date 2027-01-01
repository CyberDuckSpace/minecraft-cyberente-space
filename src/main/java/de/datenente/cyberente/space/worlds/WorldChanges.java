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
package de.datenente.cyberente.space.worlds;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Tells once about each change of the world, on Paper at the moment of its own event. Folia has none: there the player only
 * appears in the new world, and it is told a tick later, when the journey is over. Paper reports both, the second time nothing
 * is new.
 */
public final class WorldChanges implements Listener {

    private final TaskScheduler scheduler;
    private final Consumer<WorldChangedEvent> tell;

    /** In which world everybody was last. */
    private final Map<UUID, World> worlds = new ConcurrentHashMap<>();

    public WorldChanges(TaskScheduler scheduler) {
        this(scheduler, WorldChangedEvent::callEvent);
    }

    WorldChanges(TaskScheduler scheduler, Consumer<WorldChangedEvent> tell) {
        this.scheduler = scheduler;
        this.tell = tell;
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        this.worlds.put(player.getUniqueId(), player.getWorld());
        this.tell.accept(new WorldChangedEvent(player, event.getFrom()));
    }

    /** Also on the join: from then on it is known where the player is. */
    @EventHandler
    public void onAppear(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Player player) this.scheduler.runOn(player, () -> look(player), null);
    }

    private void look(Player player) {
        World here = player.getWorld();
        World before = this.worlds.put(player.getUniqueId(), here);
        if (before != null && !before.equals(here)) this.tell.accept(new WorldChangedEvent(player, before));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.worlds.remove(event.getPlayer().getUniqueId());
    }
}
