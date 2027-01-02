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
package de.datenente.cyberente.space.town.goods;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.PaperItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import java.util.function.BooleanSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** The only goods of the town to eat, at any time. The mapping for Geyser in the resource pack says the same. */
final class PondBiscuits extends PaperItem implements Listener {

    /** As much as a biscuit of the game. */
    private static final int NUTRITION = 2;

    private static final float SATURATION = 0.4F;

    PondBiscuits(Messages messages, NamespacedKey mark, Look look, BooleanSupplier available) {
        super(messages, mark, look, available);
    }

    @Override
    public ItemStack create(int amount) {
        ItemStack item = super.create(amount);
        bake(item);
        return item;
    }

    private static void bake(ItemStack item) {
        item.setData(
                DataComponentTypes.FOOD,
                FoodProperties.food()
                        .nutrition(NUTRITION)
                        .saturation(SATURATION)
                        .canAlwaysEat(true));
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable());
    }

    /** Those from before this could not be eaten: the first click changes them. */
    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        EquipmentSlot hand = event.getHand();
        if (hand == null || !matches(item) || item.hasData(DataComponentTypes.CONSUMABLE)) return;
        ItemStack fresh = item.clone();
        bake(fresh);
        event.getPlayer().getInventory().setItem(hand, fresh);
    }
}
