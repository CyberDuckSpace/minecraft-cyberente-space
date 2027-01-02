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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.items.ExtraItems;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/** Something to bring to the mission leader or to get from them. */
public interface MissionItem {

    Component name();

    boolean matches(@Nullable ItemStack item);

    ItemStack create(int amount);

    /** Whether there is a way to get it at the moment. */
    default boolean isAvailable() {
        return true;
    }

    /** The only planet that has it; empty if it is not bound to one. */
    default Optional<Planet> planet() {
        return Optional.empty();
    }

    /** An item of Minecraft. Named, enchanted or used ones do not count: nobody should lose them by accident. */
    static MissionItem plain(Material material) {
        return plain(material, () -> true);
    }

    /** @param available whether there is a way to get it at the moment */
    static MissionItem plain(Material material, BooleanSupplier available) {
        return new MissionItem() {
            @Override
            public boolean isAvailable() {
                return available.getAsBoolean();
            }

            @Override
            public Component name() {
                return Component.translatable(material.translationKey());
            }

            @Override
            public boolean matches(@Nullable ItemStack item) {
                return item != null && item.isSimilar(ItemStack.of(material));
            }

            @Override
            public ItemStack create(int amount) {
                return ItemStack.of(material, amount);
            }
        };
    }

    /** {@code amount} of it in stacks of the usual size. */
    default List<ItemStack> stacks(int amount) {
        return ExtraItems.stacks(create(1), amount);
    }

    default int count(PlayerInventory inventory) {
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && matches(item)) count += item.getAmount();
        }
        return count;
    }

    /** Takes up to {@code amount} and tells how many it were. */
    default int take(PlayerInventory inventory, int amount) {
        int missing = amount;
        for (int slot = 0; slot < inventory.getSize() && missing > 0; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || !matches(item)) continue;
            int taken = Math.min(missing, item.getAmount());
            missing -= taken;
            inventory.setItem(slot, taken == item.getAmount() ? null : item.asQuantity(item.getAmount() - taken));
        }
        return amount - missing;
    }
}
