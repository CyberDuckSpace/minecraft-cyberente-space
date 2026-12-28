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
package de.datenente.cyberente.space.flags;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;

/**
 * The spawned models of the placed flags. The entities are not persistent (ADR-013): they are spawned when their chunk
 * loads and disappear with it. A model is only touched on the region thread of its mast.
 */
final class FlagSpawner {

    static final long BEDROCK_DELAY_TICKS = 20L;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final FlagIndex index;
    private final FlagDesigns designs;
    private final BedrockFlagModel bedrock;
    private final FlagWind wind;
    private final int period;

    /** Called with the flag's id if its mast is gone. */
    private final Consumer<UUID> onMastLost;

    private final Map<UUID, FlagModel> spawned = new ConcurrentHashMap<>();
    /** Hitbox entity → flag. */
    private final Map<UUID, UUID> byHitbox = new ConcurrentHashMap<>();

    private volatile boolean shown = true;

    private final Set<String> warnedDesigns = ConcurrentHashMap.newKeySet();

    FlagSpawner(
            Logger logger,
            TaskScheduler scheduler,
            FlagIndex index,
            FlagDesigns designs,
            BedrockFlagModel bedrock,
            FlagWind wind,
            int period,
            Consumer<UUID> onMastLost) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.index = index;
        this.designs = designs;
        this.bedrock = bedrock;
        this.wind = wind;
        this.period = period;
        this.onMastLost = onMastLost;
    }

    Optional<FlagData> byHitbox(Entity entity) {
        if (!(entity instanceof Interaction)) return Optional.empty();
        UUID id = this.byHitbox.get(entity.getUniqueId());
        return id == null ? Optional.empty() : Optional.ofNullable(this.index.get(id));
    }

    /** Forgets the model without touching its entities (the world is not loaded or about to be deleted). */
    void forget(UUID id) {
        FlagModel model = this.spawned.remove(id);
        if (model != null) model.hitboxes.forEach(hitbox -> this.byHitbox.remove(hitbox.getUniqueId()));
    }

    /**
     * A chunk was sent to a player: Bedrock players get to see the Bedrock models of its flags.
     * Models spawned after this (a tick after the chunk load) are shown by {@link #showBedrock}.
     */
    void onPlayerChunkLoad(Player player, Chunk chunk) {
        if (!this.bedrock.isBedrock(player)) return;
        World world = chunk.getWorld();
        for (FlagData data : this.index.inChunk(chunk)) {
            this.scheduler.runAt(new Location(world, data.x(), data.y(), data.z()), () -> {
                FlagModel model = this.spawned.get(data.id());
                if (model != null && model.bedrockStand != null) this.bedrock.show(player, model.bedrockStand);
            });
        }
    }

    /** Removes all spawned models (plugin disable on Paper; on Folia they vanish with their chunks). */
    void despawnAll() {
        for (FlagModel model : List.copyOf(this.spawned.values())) model.remove();
        this.spawned.clear();
        this.byHitbox.clear();
    }

    /** Hidden flags stay in the index and are spawned again later; each on the region thread of its mast. */
    void setShown(boolean shown) {
        if (this.shown == shown) return;
        this.shown = shown;
        for (FlagData data : this.index.all()) {
            if (shown) {
                scheduleSpawn(data);
                continue;
            }
            Location mast = data.mastLocation();
            if (mast == null) forget(data.id());
            else this.scheduler.runAt(mast, () -> despawnHidden(data.id()));
        }
    }

    /** Unless it was switched on again meanwhile. */
    private void despawnHidden(UUID id) {
        if (!this.shown) despawn(id);
    }

    void scheduleSpawn(FlagData data) {
        Location mast = data.mastLocation();
        if (mast == null) return; // world not loaded (yet): its ChunkLoadEvents spawn the flag later
        this.scheduler.runAt(mast, () -> spawn(data.id()));
    }

    /** Spawns the model if the chunk is loaded and it is not spawned yet. On the region thread of the mast. */
    void spawn(UUID id) {
        FlagData data = this.index.get(id);
        if (data == null || !this.shown) return;
        World world = Bukkit.getWorld(data.world());
        if (world == null || !world.isChunkLoaded(data.x() >> 4, data.z() >> 4)) return;

        FlagModel existing = this.spawned.get(id);
        if (existing != null) {
            if (existing.isValid()) {
                // Its chunk came back before it was really unloaded: the wind went on without it
                step(world, existing);
                return;
            }
            despawn(id);
        }

        Block mast = world.getBlockAt(data.x(), data.y(), data.z());
        if (!FlagMasts.isValid(mast, data.mount())) {
            this.logger.info("Flag " + id + " at " + data.mast() + " has no mast anymore, removing it.");
            this.onMastLost.accept(id);
            return;
        }
        Optional<FlagDesign> design = this.designs.get(data.design());
        if (design.isEmpty()) {
            if (this.warnedDesigns.add(data.design())) {
                this.logger.warning("Flag design '" + data.design()
                        + "' is unknown: flags with it are not shown, but stay in the database.");
            }
            return;
        }

        BedrockFlagModel bedrockModel = this.designs.inResourcePack(design.get().id()) ? this.bedrock : null;
        FlagTurn turn = this.wind.start(world, data, design.get());
        FlagModel model = FlagModel.spawn(world, data, design.get(), turn, this.period, bedrockModel);
        this.spawned.put(id, model);
        model.hitboxes.forEach(hitbox -> this.byHitbox.put(hitbox.getUniqueId(), id));

        BlockDisplay anchor = model.anchor();
        this.scheduler.runOnTimer(
                anchor, handle -> animate(handle, model), () -> retired(id, model), this.period, this.period);
        this.scheduler.runOnLater(anchor, () -> showBedrock(model), null, BEDROCK_DELAY_TICKS);
    }

    void animate(TaskHandle handle, FlagModel model) {
        if (this.spawned.get(model.data.id()) != model) {
            handle.cancel();
            return;
        }
        // Its chunk is about to be unloaded, but may still come back with the same entities
        if (model.isValid()) step(model.anchor().getWorld(), model);
    }

    private void step(World world, FlagModel model) {
        boolean watched = !model.anchor().getTrackedBy().isEmpty();
        this.wind.blow(world, model, this.period, watched);
        // Nobody looks: costs next to nothing
        if (watched) model.animate(this.period, this.wind.wave(world, model.turn.angle()));
        else model.rest();
    }

    /** Where the flag points right now, or where it was placed to if it is not spawned. */
    double angle(FlagData data) {
        FlagModel model = this.spawned.get(data.id());
        return model == null ? data.baseAngle() : model.turn.angle();
    }

    /** The anchor was removed (chunk unload, killed …): forget the model, it is respawned on the next chunk load. */
    void retired(UUID id, FlagModel model) {
        if (!this.spawned.remove(id, model)) return;
        model.hitboxes.forEach(hitbox -> this.byHitbox.remove(hitbox.getUniqueId()));
        try {
            model.remove();
        } catch (RuntimeException ex) {
            // Folia: the rest may belong to another thread by now; it is not persistent anyway
            this.logger.log(Level.FINE, "Could not remove the rest of flag " + id, ex);
        }
    }

    void despawn(UUID id) {
        FlagModel model = this.spawned.remove(id);
        if (model == null) return;
        model.hitboxes.forEach(hitbox -> this.byHitbox.remove(hitbox.getUniqueId()));
        model.remove();
    }

    /**
     * Shows a freshly spawned Bedrock model to the Bedrock players in its world. The stand is hidden
     * by default, so it is tracked by nobody yet: all players of the world are candidates.
     */
    void showBedrock(FlagModel model) {
        ArmorStand stand = model.bedrockStand;
        if (stand == null || this.spawned.get(model.data.id()) != model) return;
        for (Player player : Bukkit.getOnlinePlayers()) this.bedrock.show(player, stand);
    }
}
