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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.utils.CustomShapedRecipe;
import org.bukkit.Material;
import org.bukkit.plugin.Plugin;

/**
 * The crafting recipes of the spaceships. Everything for them can be found on the earth: the first flight starts there.
 * The UFO is the cheapest one.
 */
final class ShipRecipes {

    private final ShipItems items;

    ShipRecipes(ShipItems items) {
        this.items = items;
    }

    void register(Plugin plugin) {
        ufo(plugin);
        scout(plugin);
        rescue(plugin);
        freighter(plugin);
        fighter(plugin);
    }

    private void ufo(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ufo")
                .shape(" G ", "IEI", "DRD")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('E', Material.ENDER_PEARL)
                .ingredient('D', Material.DIAMOND)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .result(this.items.create(ShipKind.UFO))
                .register(plugin);
    }

    private void scout(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ship_scout")
                .shape(" G ", "IEI", "FDF")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('E', Material.ENDER_EYE)
                .ingredient('F', Material.FIREWORK_ROCKET)
                .ingredient('D', Material.DIAMOND_BLOCK)
                .result(this.items.create(ShipKind.SCOUT))
                .register(plugin);
    }

    private void rescue(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ship_rescue")
                .shape("GGG", "IEI", "LDL")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('E', Material.ENDER_EYE)
                .ingredient('L', Material.LEAD)
                .ingredient('D', Material.DIAMOND_BLOCK)
                .result(this.items.create(ShipKind.RESCUE))
                .register(plugin);
    }

    private void freighter(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ship_freighter")
                .shape("ICI", "CEC", "IDI")
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('C', Material.CHEST)
                .ingredient('E', Material.ENDER_EYE)
                .ingredient('D', Material.DIAMOND_BLOCK)
                .result(this.items.create(ShipKind.FREIGHTER))
                .register(plugin);
    }

    private void fighter(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("ship_fighter")
                .shape("RGR", "IEI", "DND")
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_BLOCK)
                .ingredient('E', Material.ENDER_EYE)
                .ingredient('D', Material.DIAMOND_BLOCK)
                .ingredient('N', Material.NETHERITE_INGOT)
                .result(this.items.create(ShipKind.FIGHTER))
                .register(plugin);
    }
}
