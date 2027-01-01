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
package de.datenente.cyberente.space.recipes;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import de.datenente.cyberente.places.SafePlace;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.modes.MinigameMode;
import de.datenente.cyberente.space.worlds.SavedPlace;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Where players are in the worlds with random recipes: who comes back stands where he was last, and who dies wakes up in his bed of
 * there or at the spawn. The game knows only one bed for all worlds, and that one belongs to Space; so this keeps its own.
 */
final class RecipeStay implements Listener {

    private static final SavedPlace LAST =
            new SavedPlace(SpaceKeys.of("recipe_last_world"), SpaceKeys.of("recipe_last_place"));

    private static final SavedPlace BED =
            new SavedPlace(SpaceKeys.of("recipe_bed_world"), SpaceKeys.of("recipe_bed_place"));

    private final TaskScheduler scheduler;
    private final MinigameMode mode;

    RecipeStay(TaskScheduler scheduler, MinigameMode mode) {
        this.scheduler = scheduler;
        this.mode = mode;
    }

    // region Coming back
    /** However he leaves: this is the last moment where he still is there. Folia reports no teleports. */
    @EventHandler
    public void onLeave(EntityRemoveFromWorldEvent event) {
        // isDead would also be true for somebody who is only taken out of the world
        if (!(event.getEntity() instanceof Player player) || player.getHealth() <= 0) return;
        if (!this.mode.isIn(event.getWorld())) return;
        Location place = player.getLocation();
        place.setWorld(event.getWorld());
        LAST.save(player, place);
    }

    /** Where he was last in any of the worlds, otherwise the spawn of this one. On the player's thread. */
    CompletableFuture<Location> arrival(Player player, World world) {
        return LAST.read(player)
                .filter(place -> this.mode.isIn(place.getWorld()))
                .map(place -> find(place, here -> SafePlace.near(here).orElse(here)))
                .orElseGet(() -> spawn(world));
    }

    private CompletableFuture<Location> spawn(World world) {
        CompletableFuture<Location> spawn = new CompletableFuture<>();
        // It is world data, on Folia it belongs to the global region
        this.scheduler.runGlobal(() -> spawn.complete(world.getSpawnLocation()));
        return spawn.thenCompose(place -> find(place, RecipeStay::ground));
    }

    /** Asks on the region of the place, with its chunk loaded. */
    private CompletableFuture<Location> find(Location place, UnaryOperator<Location> question) {
        CompletableFuture<Location> answer = new CompletableFuture<>();
        place.getWorld()
                .getChunkAtAsync(place)
                .thenRun(() -> this.scheduler.runAt(place, () -> answer.complete(question.apply(place))));
        return answer;
    }

    /** The spawn itself, or on top of what stands there. */
    private static Location ground(Location spawn) {
        Location middle = spawn.toCenterLocation();
        middle.setY(spawn.getBlockY());
        // After a death far away: without its chunk no place would count as free
        middle.getChunk();
        return SafePlace.near(middle).orElseGet(() -> {
            middle.setY(spawn.getWorld().getHighestBlockYAt(middle) + 1.0);
            return middle;
        });
    }
    // endregion

    // region Bed
    /** The one of Space stays as it is. */
    @EventHandler(ignoreCancelled = true)
    public void onSetSpawn(PlayerSetSpawnEvent event) {
        Location place = event.getLocation();
        if (place == null || !this.mode.isIn(place.getWorld())) return;
        event.setCancelled(true);
        if (event.getCause() != PlayerSetSpawnEvent.Cause.BED) return;
        Player player = event.getPlayer();
        boolean isNew = BED.read(player)
                .filter(bed -> bed.getBlock().equals(place.getBlock()))
                .isEmpty();
        BED.save(player, place);
        if (isNew && event.willNotifyPlayer() && event.getNotification() != null) {
            player.sendMessage(event.getNotification());
        }
    }

    /** Beside the bed; empty if it is gone or nobody can stand there. On its region. */
    private static Optional<Location> beside(Location bed) {
        return Tag.BEDS.isTagged(bed.getBlock().getType()) ? SafePlace.near(bed) : Optional.empty();
    }
    // endregion

    // region Death
    /** After everybody who decides for the other worlds. Folia reports no respawns, see {@link #follow}. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        World world = player.getWorld();
        if (!this.mode.isIn(world)) return;
        event.setRespawnLocation(
                bed(player).flatMap(RecipeStay::beside).orElseGet(() -> ground(world.getSpawnLocation())));
    }

    /** On Folia, on his thread. */
    void follow(Player player, World diedIn) {
        if (!this.mode.isIn(diedIn)) return;
        bed(player)
                .map(bed -> find(bed, place -> beside(place).orElse(null)))
                .orElseGet(() -> CompletableFuture.completedFuture(null))
                .thenCompose(place -> place == null ? spawn(diedIn) : CompletableFuture.completedFuture(place))
                .thenAccept(place -> this.scheduler.runOn(player, () -> player.teleportAsync(place), null));
    }

    private Optional<Location> bed(Player player) {
        return BED.read(player).filter(place -> this.mode.isIn(place.getWorld()));
    }
    // endregion
}
