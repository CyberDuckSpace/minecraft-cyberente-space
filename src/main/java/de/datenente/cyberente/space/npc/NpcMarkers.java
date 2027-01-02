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
package de.datenente.cyberente.space.npc;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.StartMark;
import de.datenente.cyberente.updater.Version;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;

/** Lets an {@link NpcMarker} float over people, for everybody whose resource pack has it. */
public final class NpcMarkers implements Listener {

    /** On every entity of a marker. */
    public static final NamespacedKey MARK = SpaceKeys.of("npc_marker");

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final NpcViewers viewers;
    private final Predicate<Version> isInPack;
    private final BiPredicate<Player, NpcMarker> hasOnBedrock;
    private final StartMark mark;

    /** @param isInPack whether the pack of the server is at least this version, asked again and again */
    public NpcMarkers(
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
                (player, marker) -> packs.version(player.getUniqueId(), BedrockPacks.CYBERENTE)
                        .filter(marker::isIn)
                        .isPresent());
    }

    /** @param hasOnBedrock whether the game of a Bedrock player has a marker */
    public NpcMarkers(
            Plugin plugin,
            TaskScheduler scheduler,
            NpcViewers viewers,
            Predicate<Version> isInPack,
            BiPredicate<Player, NpcMarker> hasOnBedrock) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.isInPack = isInPack;
        this.hasOnBedrock = hasOnBedrock;
        this.mark = new StartMark(MARK, scheduler);
    }

    /**
     * From now on the marker is over this figure, and goes with it. On the region of the figure, which is in the world.
     *
     * @param isShown whether it is there at the moment; asked again and again on that region
     */
    public void above(Entity figure, NpcMarker marker, BooleanSupplier isShown) {
        above(figure, marker, MarkerEntities.OVER_PEOPLE, isShown);
    }

    /** @param height of its middle above the place of the figure; over a {@link Display} it is seen from as far as that */
    public void above(Entity figure, NpcMarker marker, double height, BooleanSupplier isShown) {
        MarkerPost post = new MarkerPost(this, figure, marker, height, isShown);
        this.scheduler.runOnTimer(figure, post, post::clear, 1, MarkerPost.PERIOD_TICKS);
    }

    /**
     * From now on a model of the pack is where the figure is, and goes with it. On the region of the figure, which is in the world.
     *
     * @param place from the figure, which does not move
     */
    public void model(Entity figure, PackPictures.Picture model, Transformation place) {
        ModelPost post = new ModelPost(this, figure, model, place);
        this.scheduler.runOnTimer(figure, post, post::clear, 1, MarkerPost.PERIOD_TICKS);
    }

    boolean seesDisplay(Player player, NpcMarker marker) {
        return seesModel(player, marker.since());
    }

    /** On Java. */
    boolean seesModel(Player player, Version since) {
        return this.viewers.seesSkin(player) && this.isInPack.test(since);
    }

    boolean seesStand(Player player, NpcMarker marker) {
        return this.viewers.bedrock().test(player) && this.hasOnBedrock.test(player, marker);
    }

    Plugin plugin() {
        return this.plugin;
    }

    /** Before the entity is in the world. */
    void mark(Entity entity) {
        this.mark.put(entity);
    }

    /** From any thread. */
    void remove(Entity entity) {
        this.scheduler.runOn(entity, entity::remove, null);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        this.mark.sweep(event.getEntity());
    }
}
