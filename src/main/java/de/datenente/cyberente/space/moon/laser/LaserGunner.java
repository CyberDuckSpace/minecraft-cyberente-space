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
package de.datenente.cyberente.space.moon.laser;

import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Lets {@link MoonLasers} do more than stop meteoroids. Everything on the region of the laser. */
public interface LaserGunner {

    /** Whether lasers are good for something there, also without meteoroids. */
    boolean worksIn(World world);

    /**
     * @param isReady whether nothing is missing
     * @return runs every {@link LaserHead#TURN_TICKS} as long as the head is there
     */
    Runnable watch(Block block, LaserHead head, BooleanSupplier isReady);

    /**
     * Somebody clicks on a laser.
     *
     * @return false if it has no menu
     */
    boolean open(Player player, Block block, Component status, Runnable showRange);

    /** How far it shoots (blocks). */
    int rangeOf(Block block);

    /** A laser becomes an item again. */
    void pack(Block block, ItemStack item);
}
