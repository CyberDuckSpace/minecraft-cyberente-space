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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.utils.CustomShapedRecipe;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** The recipes of the mining tools: both need moon crystals, so a trip to the moon with a normal pickaxe comes first. */
final class MiningRecipes {

    private MiningRecipes() {}

    /** @param crystal a moon crystal */
    static void register(Plugin plugin, MiningDrill drill, MiningLaser laser, ItemStack crystal) {
        CustomShapedRecipe.of()
                .key("mining_drill")
                .shape("CDC", "IRI", " I ")
                .ingredient('C', crystal)
                .ingredient('D', Material.DIAMOND)
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .result(drill.create())
                .register(plugin);
        CustomShapedRecipe.of()
                .key("mining_laser")
                .shape("CBC", "BNB", "CRC")
                .ingredient('C', crystal)
                .ingredient('B', Material.DIAMOND_BLOCK)
                .ingredient('N', Material.NETHERITE_INGOT)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .result(laser.create())
                .register(plugin);
    }
}
