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
package de.datenente.cyberente.space.guns;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.upgrades.RiflePower;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** The heavy laser rifle as item: more damage and range than the {@link LaserGun}, but slow. */
public final class LaserRifle extends Gun {

    /** Of the extra item and of the look in the resource pack. */
    public static final String ID = "laser_rifle";

    public LaserRifle(Messages messages) {
        super(messages, ID, "guns.rifle.name", "guns.rifle.about", RiflePower.DEVICE, RiflePower.USUAL.pause());
    }

    /** @param crystal a moon crystal: it needs a trip to the moon first */
    void registerRecipe(Plugin plugin, ItemStack crystal) {
        CustomShapedRecipe.of()
                .key("laser_rifle")
                .shape("CCC", "DRD", "III")
                .ingredient('C', crystal)
                .ingredient('D', Material.DIAMOND_BLOCK)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('I', Material.IRON_BLOCK)
                .result(create())
                .register(plugin);
    }
}
