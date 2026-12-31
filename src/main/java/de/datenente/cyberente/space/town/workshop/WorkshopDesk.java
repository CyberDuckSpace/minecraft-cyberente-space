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
package de.datenente.cyberente.space.town.workshop;

import de.datenente.cyberente.menu.MenuEntry;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** One visit to the professor. Menus can stay open for long, so every click asks again whether the player still stands there. */
final class WorkshopDesk {

    private static final double REACH = 8;

    private final WorkshopMenu menu;
    private final Location place;

    WorkshopDesk(WorkshopMenu menu, Location place) {
        this.menu = menu;
        this.place = place;
    }

    /** Tells the player why not. */
    boolean serves(Player player) {
        return this.menu.serves(player, isNear(player));
    }

    private boolean isNear(Player player) {
        return !player.isDead()
                && player.getWorld().equals(this.place.getWorld())
                && player.getLocation().distanceSquared(this.place) <= REACH * REACH;
    }

    /** Back to all services. */
    void open(Player player) {
        this.menu.open(player, this);
    }

    MenuEntry backButton() {
        return MenuEntry.of(this.menu.backLabel(), Material.ARROW, this::open);
    }

    /** Something is done. */
    void ring(Player player) {
        player.playSound(this.place, Sound.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 0.7f, 1.3f);
    }
}
