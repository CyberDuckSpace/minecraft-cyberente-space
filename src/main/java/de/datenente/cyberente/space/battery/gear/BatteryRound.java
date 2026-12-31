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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.ChargeLook;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Looks once a second at what everybody has with them: whatever a device was given by a shop, a recipe or the bench, it shows
 * its battery, and none is left over while batteries are switched off.
 */
public final class BatteryRound implements Listener {

    /** Between two rounds. */
    public static final long PERIOD_TICKS = 20;

    private final TaskScheduler scheduler;
    private final Devices devices;
    private final ChargeLook look;
    private final BooleanSupplier enabled;
    private final Consumer<Player> charger;

    /** @param charger comes first, for everybody, while batteries are on */
    public BatteryRound(
            TaskScheduler scheduler,
            Devices devices,
            ChargeLook look,
            BooleanSupplier enabled,
            Consumer<Player> charger) {
        this.scheduler = scheduler;
        this.devices = devices;
        this.look = look;
        this.enabled = enabled;
        this.charger = charger;
    }

    public void start() {
        this.scheduler.runGlobalTimer(
                task -> {
                    if (this.enabled.getAsBoolean()) lookAtAll();
                },
                PERIOD_TICKS,
                PERIOD_TICKS);
    }

    /** Also when the switch was used. */
    public void lookAtAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.scheduler.runOn(player, () -> look(player), null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        look(event.getPlayer());
    }

    private void look(Player player) {
        boolean isOn = this.enabled.getAsBoolean();
        if (isOn) this.charger.accept(player);
        for (Devices.Carried device : this.devices.carriedBy(player)) {
            if (isOn) this.look.show(device.item(), device.kind(), Charge.of(device.item(), device.kind()));
            else ChargeLook.hide(device.item(), device.kind());
        }
    }
}
