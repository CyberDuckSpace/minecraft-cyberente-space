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
import de.datenente.cyberente.space.upgrades.SmgPower;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** The laser SMG as item: less damage and range than the {@link LaserGun}, but it shoots as long as the button is held. */
public final class LaserSmg extends Gun {

    /** Of the extra item and of the look in the resource pack. */
    public static final String ID = "laser_smg";

    public LaserSmg(Messages messages) {
        super(messages, ID, "guns.smg.name", "guns.smg.about", SmgPower.DEVICE, SmgPower.USUAL.pause());
    }

    /** @param crystal a moon crystal: it needs a trip to the moon first */
    void registerRecipe(Plugin plugin, ItemStack crystal) {
        CustomShapedRecipe.of()
                .key("laser_smg")
                .shape("CCC", "DRD", "I I")
                .ingredient('C', crystal)
                .ingredient('D', Material.DIAMOND)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('I', Material.IRON_BLOCK)
                .result(create())
                .register(plugin);
    }
}
