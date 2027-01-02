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

import de.datenente.cyberente.space.tools.HandTool;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ChargedProjectiles;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Both bodies of a {@link Gun}. Java lifts the arms only for a loaded crossbow, so there the gun is one that looks like the
 * usual item, and the resource pack holds it in another way. Everything else about the gun stays the same.
 */
final class GunBody {

    /** What a crossbow has by itself and a gun does not. */
    private static final List<DataComponentType> FOREIGN =
            List.of(DataComponentTypes.ENCHANTABLE, DataComponentTypes.MAX_DAMAGE, DataComponentTypes.DAMAGE);

    private static final List<DataComponentType> OWN = List.of(
            DataComponentTypes.ITEM_MODEL,
            DataComponentTypes.CHARGED_PROJECTILES,
            DataComponentTypes.SWING_ANIMATION,
            DataComponentTypes.TOOLTIP_DISPLAY);

    private GunBody() {}

    static boolean isAimed(ItemStack gun) {
        return gun.getType() == HandTool.AIMED;
    }

    /** The one for both arms. */
    static ItemStack aimed(ItemStack gun) {
        if (isAimed(gun)) return gun;
        List<DataComponentType> missing =
                FOREIGN.stream().filter(type -> !gun.hasData(type)).toList();
        ItemStack aimed = gun.withType(HandTool.AIMED);
        missing.forEach(aimed::unsetData);
        aimed.setData(DataComponentTypes.ITEM_MODEL, HandTool.MATERIAL.getKey());
        aimed.setData(
                DataComponentTypes.CHARGED_PROJECTILES,
                ChargedProjectiles.chargedProjectiles(List.of(ItemStack.of(Material.ARROW))));
        aimed.setData(
                DataComponentTypes.SWING_ANIMATION,
                SwingAnimation.swingAnimation().type(SwingAnimation.Animation.NONE));
        aimed.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.CHARGED_PROJECTILES));
        return aimed;
    }

    /** The one as it was made. */
    static ItemStack plain(ItemStack gun) {
        if (!isAimed(gun)) return gun;
        List<DataComponentType> missing =
                FOREIGN.stream().filter(type -> !gun.hasData(type)).toList();
        ItemStack plain = gun.withType(HandTool.MATERIAL);
        OWN.forEach(plain::resetData);
        missing.forEach(plain::resetData);
        return plain;
    }
}
