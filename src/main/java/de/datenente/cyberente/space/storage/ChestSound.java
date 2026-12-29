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
package de.datenente.cyberente.space.storage;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Our windows are no real chests, so the game is silent: the sounds of the block that was clicked. */
public enum ChestSound {
    CHEST("chest"),
    ENDER_CHEST("ender_chest"),
    BARREL("barrel");

    private static final float VOLUME = 0.6f;

    private final String name;

    ChestSound(String name) {
        this.name = "minecraft:block." + name;
    }

    static ChestSound of(Material block) {
        return switch (block) {
            case ENDER_CHEST -> ENDER_CHEST;
            case BARREL -> BARREL;
            default -> CHEST;
        };
    }

    /** Folia: after a teleport the block can belong to another region. */
    public static ChestSound at(Location place) {
        return Bukkit.isOwnedByCurrentRegion(place) ? of(place.getBlock().getType()) : CHEST;
    }

    public void open(Player player) {
        player.playSound(player, this.name + ".open", VOLUME, 1);
    }

    public void close(Player player) {
        player.playSound(player, this.name + ".close", VOLUME, 1);
    }
}
