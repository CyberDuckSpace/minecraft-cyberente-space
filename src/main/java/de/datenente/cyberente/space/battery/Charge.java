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
package de.datenente.cyberente.space.battery;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * The two values of a device in percent, saved in the item like its levels. An item without them, for example one from before
 * there were batteries, is full and new.
 *
 * @param used of the battery; 100 is empty
 * @param worn 100 has to be repaired
 */
public record Charge(int used, int worn) {

    public static final int FULL = 100;

    private static final NamespacedKey USED = SpaceKeys.of("battery_used");
    private static final NamespacedKey WORN = SpaceKeys.of("device_worn");

    public Charge {
        used = Math.clamp(used, 0, FULL);
        worn = Math.clamp(worn, 0, FULL);
    }

    public static Charge of(ItemStack item, DeviceKind kind) {
        PersistentDataContainerView data = item.getPersistentDataContainer();
        return new Charge(
                data.getOrDefault(USED, PersistentDataType.INTEGER, 0),
                kind.hasDurability() ? Durability.worn(item) : data.getOrDefault(WORN, PersistentDataType.INTEGER, 0));
    }

    /** Into the item itself. What the game counts stays as it is, see {@link DeviceKind#hasDurability}. */
    public void save(ItemStack item, DeviceKind kind) {
        item.editPersistentDataContainer(data -> {
            write(data, USED, this.used);
            if (!kind.hasDurability()) write(data, WORN, this.worn);
        });
    }

    /** A full or new one looks like one that was never used. */
    private static void write(PersistentDataContainer data, NamespacedKey key, int percent) {
        if (percent == 0) data.remove(key);
        else data.set(key, PersistentDataType.INTEGER, percent);
    }

    /** What is left in the battery. */
    public int left() {
        return FULL - this.used;
    }

    public boolean isEmpty() {
        return this.used >= FULL;
    }

    public boolean isWornOut() {
        return this.worn >= FULL;
    }

    /** @param percent less than 0 charges it */
    public Charge drainedBy(int percent) {
        return new Charge(this.used + percent, this.worn);
    }

    /** @param percent less than 0 repairs it */
    public Charge wornBy(int percent) {
        return new Charge(this.used, this.worn + percent);
    }
}
