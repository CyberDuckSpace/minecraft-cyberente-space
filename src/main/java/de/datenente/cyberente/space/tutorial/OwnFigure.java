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

/** A player who sees himself stand where a {@link CameraFlight} brings him, with his skin and what he wears. Nobody else sees it. */
final class OwnFigure {

    private final TaskScheduler scheduler;
    private @Nullable Mannequin figure;
    private boolean isGone;

    private OwnFigure(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** On the thread of the player. */
    static OwnFigure stand(Plugin plugin, TaskScheduler scheduler, Player guest, Location place) {
        ResolvableProfile profile = ResolvableProfile.resolvableProfile(guest.getPlayerProfile());
        ItemStack[] armor = guest.getInventory().getArmorContents();
        OwnFigure own = new OwnFigure(scheduler);
        scheduler.runAt(place, () -> {
            Mannequin figure = place.getWorld().spawn(place, Mannequin.class, body -> {
                PackFigure.prepare(body);
                body.setVisibleByDefault(false);
                body.setProfile(profile);
                body.setDescription(null);
                body.getEquipment().setArmorContents(armor);
            });
            if (!own.keep(figure)) {
                figure.remove();
                return;
            }
            scheduler.runOn(guest, () -> guest.showEntity(plugin, figure), own::remove);
        });
        return own;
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
