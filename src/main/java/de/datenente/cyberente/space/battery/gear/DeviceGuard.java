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
package de.datenente.cyberente.space.battery.gear;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.Durability;
import java.util.function.BooleanSupplier;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * No device is lost. The bar makes the game think it could be repaired with a second one, which would then be gone; and the
 * energy blade would break. Parts of the suit have a guard of their own.
 */
public final class DeviceGuard implements Listener {

    private final Devices devices;
    private final Messages messages;
    private final BooleanSupplier enabled;

    public DeviceGuard(Devices devices, Messages messages, BooleanSupplier enabled) {
        this.devices = devices;
        this.messages = messages;
        this.enabled = enabled;
    }

    private boolean hasBatteryBar(@Nullable ItemStack item) {
        return this.devices.of(item).filter(kind -> !kind.hasDurability()).isPresent();
    }

    /** Also while batteries are off: the bar may still be there. */
    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        if (hasBatteryBar(event.getInventory().getSecondItem())) event.setResult(null);
    }

    @EventHandler
    public void onGrindstone(PrepareGrindstoneEvent event) {
        boolean isDevice = hasBatteryBar(event.getInventory().getUpperItem())
                || hasBatteryBar(event.getInventory().getLowerItem());
        if (isDevice) event.setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(PlayerItemDamageEvent event) {
        ItemStack item = event.getItem();
        DeviceKind kind = this.devices.of(item).orElse(null);
        if (kind == null) return;
        if (!kind.hasDurability()) {
            event.setCancelled(true);
            return;
        }
        if (kind != DeviceKind.ENERGY_BLADE || !this.enabled.getAsBoolean()) return;
        int left = Durability.spare(item);
        if (event.getDamage() < left) return;
        if (left <= 0) {
            event.setCancelled(true);
            return;
        }
        event.setDamage(left);
        this.messages.send(event.getPlayer(), "battery.blade-worn-out");
    }
}
