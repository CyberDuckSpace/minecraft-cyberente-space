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
package de.datenente.cyberente.space.moon.air;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** The air generator and the air duct as items. */
public final class AirItems {

    private static final int DUCTS_PER_RECIPE = 8;

    private final AirItem generator;
    private final AirItem duct;

    public AirItems(Messages messages) {
        this.generator = new AirItem(
                messages, "air_generator", AirBlock.GENERATOR, "air.item.generator.name", "air.item.generator.lore");
        this.duct = new AirItem(messages, "air_duct", AirBlock.DUCT, "air.item.duct.name", "air.item.duct.lore");
    }

    public AirItem generator() {
        return this.generator;
    }

    public AirItem duct() {
        return this.duct;
    }

    public List<AirItem> all() {
        return List.of(this.generator, this.duct);
    }

    public boolean isAny(ItemStack item) {
        return all().stream().anyMatch(each -> each.matches(item));
    }

    public void registerRecipes(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("air_generator")
                .shape("CGC", "IRI", "IDI")
                .ingredient('C', Material.COPPER_INGOT)
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('D', Material.DIAMOND)
                .result(this.generator.create(1))
                .register(plugin);
        CustomShapedRecipe.of()
                .key("air_duct")
                .shape("CCC", "G G", "CCC")
                .ingredient('C', Material.COPPER_INGOT)
                .ingredient('G', Material.GLASS)
                .result(this.duct.create(DUCTS_PER_RECIPE))
                .register(plugin);
    }
}
