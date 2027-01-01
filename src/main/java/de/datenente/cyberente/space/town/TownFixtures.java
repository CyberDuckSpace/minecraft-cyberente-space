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
package de.datenente.cyberente.space.town;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PigZapEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Entities that belong to the town like its blocks: the gondola and the board. None of them is saved, nobody can break them, and
 * what an earlier start left behind goes.
 */
public final class TownFixtures implements Listener {

    /** On every one of them. */
    public static final NamespacedKey MARK = SpaceKeys.of("town_fixture");

    /** What the mark says; another one is from before the restart. */
    private static final String THIS_START = UUID.randomUUID().toString();

    private final TaskScheduler scheduler;

    public TownFixtures(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** Before the entity is in the world, or right after. */
    public void mark(Entity entity) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(MARK, PersistentDataType.STRING, THIS_START);
    }

    /** They are never saved, but a crash, a copy of a world or another plugin may bring one back. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        String mark = entity.getPersistentDataContainer().get(MARK, PersistentDataType.STRING);
        if (mark == null || mark.equals(THIS_START)) return;
        this.scheduler.runOn(entity, entity::remove, null);
    }

    // region Protection
    /** {@code /kill} still works; they come again. An {@link Interaction} takes no damage, but its clicks need the event. */
    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageEvent event) {
        boolean isKilled = event.getCause() == EntityDamageEvent.DamageCause.KILL;
        if (!isKilled && !(event.getEntity() instanceof Interaction)) protect(event.getEntity(), event);
    }

    /** A mine cart, which breaks at once in creative mode. */
    @EventHandler(priority = EventPriority.LOW)
    public void onVehicleDamage(VehicleDamageEvent event) {
        protect(event.getVehicle(), event);
    }

    /** A seat is a pig: lightning would turn it into a piglin. */
    @EventHandler(priority = EventPriority.LOW)
    public void onZap(PigZapEvent event) {
        protect(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPortal(EntityPortalEvent event) {
        protect(event.getEntity(), event);
    }

    private static void protect(Entity entity, Cancellable event) {
        if (entity.getPersistentDataContainer().has(MARK)) event.setCancelled(true);
    }
    // endregion
}
