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
package de.datenente.cyberente.space.missions.site;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;

/**
 * Lets {@link Site}s appear and disappear. A site stands at its place as soon as its player comes close, so this also
 * works in worlds that were explored long ago. When its chunk is loaded again it goes: whoever needs it gets a new one.
 */
public final class Sites implements Listener {

    /** A site appears when the player is this close. */
    private static final double SIGHT = 64;

    /** A finished site stays for a moment, to be looked at. */
    private static final long FINISHED_TICKS = 15 * 20L;

    /** The last work at a site is marked as finished a moment after it is counted; that has to stay visible. */
    private static final long TIDY_TICKS = 20L;

    /** @param stage see {@link Assignment#stageId} */
    private record Shown(Site site, Location place, String stage) {}

    private final TaskScheduler scheduler;
    private final MissionBoard board;
    private final MissionPlaces places;

    /** The last site of each player. */
    private final Map<UUID, Shown> shown = new ConcurrentHashMap<>();

    public Sites(TaskScheduler scheduler, MissionBoard board, MissionPlaces places) {
        this.scheduler = scheduler;
        this.board = board;
        this.places = places;
    }

    /** Shows the site if the player is close enough. On the player's thread. */
    public void show(Player player, Assignment assignment, Location place, Site site) {
        show(player, assignment, place, site, middle -> {});
    }

    /** @param then gets the middle of the site, on its region */
    public void show(Player player, Assignment assignment, Location place, Site site, Consumer<Block> then) {
        if (!FieldWork.isNear(player, place, SIGHT)) return;
        Shown before = this.shown.put(player.getUniqueId(), new Shown(site, place, assignment.stageId()));
        // The next step, or something came in the way of the last place
        if (before != null && !before.place().equals(place)) {
            this.scheduler.runAtLater(before.place(), () -> takeAway(before), TIDY_TICKS);
        }
        this.scheduler.runAt(place, () -> {
            if (!place.isChunkLoaded()) return;
            boolean isThere = SiteBlocks.find(site, place.getChunk()).isPresent();
            if (!isThere && !this.places.mayUse(place, () -> assignment.place(place.getWorld()))) return;
            Block middle = SiteBlocks.raise(site, place);
            SiteBlocks.signal(middle);
            then.accept(middle);
        });
    }

    /** The work at this site is done: it shows that and goes. From any thread. */
    void finish(Site site, Location place) {
        this.scheduler.runAt(place, () -> {
            if (place.isChunkLoaded()) SiteBlocks.finish(site, place.getChunk());
        });
        this.scheduler.runAtLater(
                place,
                () -> {
                    if (place.isChunkLoaded() && SiteBlocks.isFinished(site, place.getChunk())) {
                        SiteBlocks.clear(site, place.getChunk());
                    }
                },
                FINISHED_TICKS);
    }

    /** The missions of a player have changed: the site of one that rests or is over goes. From any thread. */
    public void tidy(UUID player) {
        Shown last = this.shown.get(player);
        if (last == null || isTracked(player, last)) return;
        this.scheduler.runAtLater(
                last.place(),
                () -> {
                    // Chosen again meanwhile
                    if (isTracked(player, last)) return;
                    this.shown.remove(player, last);
                    takeAway(last);
                },
                TIDY_TICKS);
    }

    /** On the region of the site. */
    private void takeAway(Shown site) {
        if (isNeeded(site) || !site.place().isChunkLoaded()) return;
        Chunk chunk = site.place().getChunk();
        if (!SiteBlocks.isFinished(site.site(), chunk)) SiteBlocks.clear(site.site(), chunk);
    }

    /** Whether somebody else of the same party still has to go there. */
    private boolean isNeeded(Shown site) {
        return this.shown.entrySet().stream()
                .anyMatch(other -> other.getValue().site() == site.site()
                        && other.getValue().place().equals(site.place())
                        && isTracked(other.getKey(), other.getValue()));
    }

    private boolean isTracked(UUID player, Shown site) {
        return this.board
                .tracked(player)
                .filter(assignment -> assignment.stageId().equals(site.stage()))
                .isPresent();
    }

    /** The blocks go with the chunk. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.shown.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (Planet.of(block.getWorld()).isPresent() && SiteBlocks.at(block).isPresent()) event.setCancelled(true);
    }

    /** What was left behind, also from before a restart. */
    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.isNewChunk() || Planet.of(event.getWorld()).isEmpty()) return;
        Chunk chunk = event.getChunk();
        for (Site site : Site.values()) {
            // Blocks can only be changed once the chunk is completely loaded
            SiteBlocks.find(site, chunk)
                    .map(Block::getLocation)
                    .ifPresent(place -> this.scheduler.runAtLater(
                            place,
                            () -> {
                                if (place.isChunkLoaded()) SiteBlocks.clear(site, chunk);
                            },
                            1L));
        }
    }
}
