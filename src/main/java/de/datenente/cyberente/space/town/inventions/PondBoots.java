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
package de.datenente.cyberente.space.town.inventions;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;

/** The boots themselves are faster in the water, see {@link InventionItems}. This only wears them there, once in a while. */
final class PondBoots implements Listener {

    static final int PERIOD_TICKS = 200;

    /** Who moves less in that time only stands in the water (blocks). */
    static final double MOVED = 5;

    private final TaskScheduler scheduler;

    /** Where those who wear some were the last time. */
    private final Map<UUID, Location> wearers = new ConcurrentHashMap<>();

    PondBoots(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @EventHandler
    public void onEquipment(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof Player player) look(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        look(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        look(event.getPlayer());
    }

    private static boolean wears(Player player) {
        return InventionItems.is(player.getInventory().getBoots(), Invention.POND_BOOTS);
    }

    private void look(Player player) {
        UUID id = player.getUniqueId();
        if (!wears(player) || this.wearers.putIfAbsent(id, player.getLocation()) != null) return;
        TaskHandle task = this.scheduler.runOnTimer(
                player, round -> wear(round, player), () -> this.wearers.remove(id), PERIOD_TICKS, PERIOD_TICKS);
        if (task == null) this.wearers.remove(id);
    }

    private void wear(TaskHandle task, Player player) {
        if (!wears(player)) {
            task.cancel();
            this.wearers.remove(player.getUniqueId());
            return;
        }
        Location here = player.getLocation();
        Location before = this.wearers.put(player.getUniqueId(), here);
        boolean walks = player.isInWater() && !player.isInsideVehicle() && !player.isFlying();
        if (walks && before != null && isFar(before, here)) player.damageItemStack(EquipmentSlot.FEET, 1);
    }

    static boolean isFar(Location before, Location here) {
        return before.getWorld() == here.getWorld() && before.distanceSquared(here) >= MOVED * MOVED;
    }
}
