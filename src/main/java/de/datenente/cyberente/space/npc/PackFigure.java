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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.profile.PlayerTextures;
import org.jspecify.annotations.Nullable;

/**
 * The second figure of an NPC, with the skin of the resource pack. It stands in the first one, which wears a skin of the
 * game, and looks the same way; every player sees only one of them. Runs on the timer of the first figure.
 */
final class PackFigure implements Consumer<TaskHandle> {

    static final long PERIOD_TICKS = 5;

    /** The pack may be loaded long after the join. */
    private static final int SHOW_EVERY_RUNS = 2;

    private static final long ORPHAN_CHECK_TICKS = 20;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final NpcViewers viewers;
    private final Mannequin plain;
    private final NpcPerson person;
    private final String job;

    private @Nullable Mannequin figure;
    private int runs;

    /** @param job the mark of this figure, so clicks on it count as well */
    PackFigure(
            Plugin plugin, TaskScheduler scheduler, NpcViewers viewers, Mannequin plain, NpcPerson person, String job) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.plain = plain;
        this.person = person;
        this.job = job;
    }

    @Override
    public void accept(TaskHandle task) {
        // Its chunk is at the edge of the loaded ones: nobody is there, and a new figure would not be valid either
        if (!this.plain.isValid()) return;
        Mannequin present = this.figure;
        if (present == null || !present.isValid()) {
            present = spawn();
            this.figure = present;
        }
        Location place = this.plain.getLocation();
        if (present.getLocation().distanceSquared(place) > 0) present.teleportAsync(place);
        present.setRotation(place.getYaw(), place.getPitch());
        if (this.runs++ % SHOW_EVERY_RUNS == 0) showToPlayers(present);
    }

    private Mannequin spawn() {
        Mannequin spawned = this.plain.getWorld().spawn(this.plain.getLocation(), Mannequin.class, npc -> {
            prepare(npc);
            npc.getPersistentDataContainer().set(StationNpcs.MARK_KEY, PersistentDataType.STRING, this.job);
            npc.setVisibleByDefault(false);
            npc.customName(this.person.name());
            npc.setCustomNameVisible(true);
            npc.setDescription(this.person.description());
            npc.setProfile(ResolvableProfile.resolvableProfile()
                    .skinPatch(skin -> skin.body(this.person.skin().texture()).model(PlayerTextures.SkinModel.CLASSIC))
                    .build());
        });
        // On its own timer: that of the plain figure ends with it
        this.scheduler.runOnTimer(
                spawned,
                task -> {
                    if (!this.plain.isValid()) spawned.remove();
                },
                null,
                ORPHAN_CHECK_TICKS,
                ORPHAN_CHECK_TICKS);
        return spawned;
    }

    /** Nobody can push, hurt or save it. */
    static void prepare(Mannequin npc) {
        npc.setPersistent(false);
        npc.setInvulnerable(true);
        npc.setImmovable(true);
        npc.setGravity(false);
        npc.setSilent(true);
        npc.setCollidable(false);
        npc.setCanPickupItems(false);
    }

    /** On the region of the NPC: hiding touches the tracker of the figure. */
    private void showToPlayers(Mannequin present) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(present.getWorld())) continue;
            boolean skin = this.viewers.seesSkin(player);
            Mannequin shown = skin ? present : this.plain;
            Mannequin hidden = skin ? this.plain : present;
            if (!player.canSee(shown)) player.showEntity(this.plugin, shown);
            if (player.canSee(hidden)) player.hideEntity(this.plugin, hidden);
        }
    }
}
