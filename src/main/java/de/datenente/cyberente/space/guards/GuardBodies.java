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
package de.datenente.cyberente.space.guards;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.StartMark;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.updater.Version;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Gives mobs the {@link GuardModel} of the resource pack, for everybody who has it. */
public final class GuardBodies implements Listener {

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final NpcViewers viewers;
    private final Predicate<Version> isInPack;
    private final Predicate<Player> hasOnBedrock;
    private final StartMark mark;

    /** By mob. */
    private final Map<UUID, GuardBody> bodies = new ConcurrentHashMap<>();

    /** @param isInPack whether the pack of the server is at least this version */
    public GuardBodies(
            Plugin plugin,
            TaskScheduler scheduler,
            NpcViewers viewers,
            Predicate<Version> isInPack,
            BedrockPacks packs) {
        this(
                plugin,
                scheduler,
                viewers,
                isInPack,
                player -> packs.version(player.getUniqueId(), BedrockPacks.CYBERENTE)
                        .filter(pack -> pack.compareTo(GuardModel.SINCE) >= 0)
                        .isPresent());
    }

    /** @param hasOnBedrock whether the game of a Bedrock player has the models */
    public GuardBodies(
            Plugin plugin,
            TaskScheduler scheduler,
            NpcViewers viewers,
            Predicate<Version> isInPack,
            Predicate<Player> hasOnBedrock) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.isInPack = isInPack;
        this.hasOnBedrock = hasOnBedrock;
        this.mark = new StartMark(SpaceKeys.of("guard_body"), scheduler);
    }

    /** From now on, until it is gone. On the region of the mob, which is in the world. */
    public void wear(Mob mob, GuardModel model) {
        GuardBody body = new GuardBody(this, mob, model);
        UUID id = mob.getUniqueId();
        Runnable gone = () -> {
            body.clear();
            this.bodies.remove(id);
        };
        this.bodies.put(id, body);
        Object started = this.scheduler.runOnTimer(
                mob,
                task -> {
                    body.accept(task);
                    if (!mob.isValid()) this.bodies.remove(id);
                },
                gone,
                1,
                GuardBody.PERIOD_TICKS);
        if (started == null) gone.run();
    }

    /** The mob behind something a player has clicked. From any thread. */
    Optional<Mob> behind(Entity clicked) {
        return this.bodies.values().stream()
                .filter(body -> body.isBox(clicked))
                .map(GuardBody::mob)
                .findFirst();
    }

    // region Viewers
    /** On Java. */
    boolean seesModel(Player player) {
        return this.viewers.seesSkin(player) && this.isInPack.test(GuardModel.SINCE);
    }

    boolean seesBedrock(Player player) {
        return this.viewers.bedrock().test(player) && this.hasOnBedrock.test(player);
    }

    void set(Player player, Entity part, boolean isVisible) {
        if (player.canSee(part) == isVisible) return;
        if (isVisible) player.showEntity(this.plugin, part);
        else player.hideEntity(this.plugin, part);
    }

    /** The game tells what it wears first. */
    @EventHandler
    public void onTrack(PlayerTrackEntityEvent event) {
        GuardBody body = this.bodies.get(event.getEntity().getUniqueId());
        if (body == null) return;
        Player player = event.getPlayer();
        this.scheduler.runOnLater(event.getEntity(), () -> body.dress(player), () -> {}, 1);
    }
    // endregion

    // region Entities
    /** Before the entity is in the world. */
    void mark(Entity entity) {
        this.mark.put(entity);
    }

    /** Somebody may have brought an old one back. */
    @EventHandler
    public void onAppear(EntityAddToWorldEvent event) {
        this.mark.sweep(event.getEntity());
    }

    /** From any thread. */
    void remove(Entity entity) {
        this.scheduler.runOn(entity, entity::remove, null);
    }
    // endregion
}
