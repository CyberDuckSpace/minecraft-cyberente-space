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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.npc.PackFigure;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** A player who sees himself stand where a flight of the camera brings him, with his skin and what he wears. Nobody else sees it. */
final class OwnFigure {

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Player guest;
    private final Location place;
    private @Nullable Mannequin figure;
    private boolean isGone;

    OwnFigure(Plugin plugin, TaskScheduler scheduler, Player guest, Location place) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.guest = guest;
        this.place = place;
    }

    /** On the thread of the player. */
    void stand() {
        ResolvableProfile profile = ResolvableProfile.resolvableProfile(this.guest.getPlayerProfile());
        ItemStack[] armor = this.guest.getInventory().getArmorContents();
        this.scheduler.runAt(this.place, () -> {
            Mannequin spawned = this.place.getWorld().spawn(this.place, Mannequin.class, body -> {
                PackFigure.prepare(body);
                body.setVisibleByDefault(false);
                body.setProfile(profile);
                body.setDescription(null);
                body.getEquipment().setArmorContents(armor);
            });
            if (keep(spawned)) this.scheduler.runOn(this.guest, () -> show(spawned), this::remove);
            else spawned.remove();
        });
    }

    private void show(Mannequin spawned) {
        this.guest.showEntity(this.plugin, spawned);
    }

    /** @return false if it has to go again already */
    private synchronized boolean keep(Mannequin spawned) {
        if (this.isGone) return false;
        this.figure = spawned;
        return true;
    }

    /** From any thread. */
    synchronized void remove() {
        this.isGone = true;
        if (this.figure == null) return;
        this.scheduler.runOn(this.figure, this.figure::remove, null);
        this.figure = null;
    }
}
