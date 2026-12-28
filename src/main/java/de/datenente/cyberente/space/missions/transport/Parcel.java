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
package de.datenente.cyberente.space.missions.transport;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Freight from one leader to another. It only counts for the player and the step it was fetched for, so nobody can collect
 * parcels in advance.
 *
 * @param step see {@code Assignment#stepId}
 */
record Parcel(Messages messages, Leader receiver, String step) implements MissionItem {

    /** Cannot be placed; the look of a barrel comes from the game. */
    private static final Material MATERIAL = Material.PAPER;

    private static final NamespacedKey MODEL = NamespacedKey.minecraft("barrel");
    private static final NamespacedKey KEY = SpaceKeys.of("mission_parcel");

    @Override
    public Component name() {
        return this.messages.text("mission.parcel.name", this.receiver.name(this.messages));
    }

    @Override
    public ItemStack create(int amount) {
        ItemStack item = ItemStack.of(MATERIAL, amount);
        item.editMeta(meta -> {
            meta.displayName(name().decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("mission.parcel.lore").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setItemModel(MODEL);
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, this.step);
        });
        return item;
    }

    @Override
    public boolean matches(@Nullable ItemStack item) {
        return item != null
                && item.getType() == MATERIAL
                && this.step.equals(item.getPersistentDataContainer().get(KEY, PersistentDataType.STRING));
    }
}
