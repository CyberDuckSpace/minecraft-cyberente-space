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

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a device asks before it does something, and tells afterwards. The item has to be the real one of the inventory, not a
 * copy. On the player's thread.
 *
 * <p>While batteries are switched off, in creative mode and for what is only lent, everything works and nothing is used.
 */
public interface DevicePower {

    /** For everything without a battery. */
    DevicePower ENDLESS = new DevicePower() {
        @Override
        public boolean works(Player player, ItemStack item, DeviceKind kind) {
            return true;
        }

        @Override
        public boolean check(Player player, ItemStack item, DeviceKind kind) {
            return true;
        }

        @Override
        public void use(Player player, ItemStack item, DeviceKind kind, double uses) {}

        @Override
        public void show(Player player, ItemStack item, DeviceKind kind) {}

        @Override
        public Component hint(Player player, ItemStack item, DeviceKind kind) {
            return Component.empty();
        }
    };

    /** Whether it is neither empty nor worn out. */
    boolean works(Player player, ItemStack item, DeviceKind kind);

    /** The same, and the player reads why it does not. */
    boolean check(Player player, ItemStack item, DeviceKind kind);

    /**
     * Drains and wears it. Who used up the last bit is told.
     *
     * @param uses how many, see {@link DeviceKind}; also parts of one
     */
    void use(Player player, ItemStack item, DeviceKind kind, double uses);

    /** The battery in the action bar. */
    void show(Player player, ItemStack item, DeviceKind kind);

    /** The battery for the end of another action bar; empty while nothing is used. */
    Component hint(Player player, ItemStack item, DeviceKind kind);
}
