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
package de.datenente.cyberente.space.gravity;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Shulker;
import org.bukkit.entity.Warden;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/** The monsters a {@link GravityLaser} holds or has flung away, and which ones it can take. */
public final class HeldMobs implements Listener {

    /** Marks those that do not think for themselves at the moment. It is saved with them, like that they do not. */
    static final NamespacedKey KEY = SpaceKeys.of("gravity_held");

    /** Larger ones are too heavy for every laser; how wide they can be is up to its level (blocks). */
    private static final double MAX_HEIGHT = 3;

    /**
     * What they need.
     *
     * @param rules who may be hurt where: the others are not taken, and nothing gets into a protected zone
     * @param enabled while it is off the laser finds no monsters
     */
    public record Services(
            boolean folia,
            TaskScheduler scheduler,
            Messages messages,
            CarViewers viewers,
            LaserHands hands,
            HitRules rules,
            BooleanSupplier enabled) {}

    private final Services services;
    private final Room room;

    /** Held or still flying. */
    private final Map<UUID, HeldMob> mobs = new ConcurrentHashMap<>();

    public HeldMobs(Services services) {
        this.services = services;
        this.room = new Room(block -> services.rules().isProtected(block.getLocation()));
    }

    Services services() {
        return this.services;
    }

    boolean isEnabled() {
        return this.services.enabled().getAsBoolean();
    }

    // region Taking
    /** Something the laser aims at, also if it cannot take it. */
    boolean isMonster(Entity entity) {
        return entity instanceof Enemy && entity instanceof Mob mob && !mob.isDead() && isEnabled();
    }

    /**
     * The laser takes hold of it. On the region of both.
     *
     * @return the message why not; empty if it worked
     */
    public Optional<String> grab(LivingEntity holder, Mob mob) {
        if (!isMonster(mob)
                || this.mobs.containsKey(mob.getUniqueId())
                || !isFree(mob)
                || !this.services.rules().canHit(holder, mob)) {
            return Optional.of("gravity.mob.refused");
        }
        double size = this.services.hands().power(holder).size();
        if (isTooBig(mob.getWidth(), mob.getHeight(), size)) return Optional.of("gravity.mob.too-big");
        HeldMob held = new HeldMob(this, mob, holder);
        this.mobs.put(mob.getUniqueId(), held);
        held.start();
        return Optional.empty();
    }

    /** Bosses, shulkers in their place, and those that others keep somewhere or make stand still. */
    private static boolean isFree(Mob mob) {
        boolean isBoss = mob instanceof Boss || mob instanceof Warden;
        boolean isBound = mob instanceof Shulker || mob.isInsideVehicle() || !mob.isEmpty() || mob.isLeashed();
        return !isBoss && !isBound && mob.hasAI() && mob.isAware();
    }

    static boolean isTooBig(double width, double height, double size) {
        return width > size || height > MAX_HEIGHT;
    }

    void forget(HeldMob held) {
        this.mobs.remove(held.mob().getUniqueId(), held);
    }
    // endregion

    /**
     * Lets it move this far in the next tick, or not at all if it would leave the region or get into a protected zone. On its
     * region, before it moves itself.
     *
     * @return false if it has to stay
     */
    boolean moves(Mob mob, Vector way) {
        BoundingBox next = mob.getBoundingBox().shift(way);
        boolean isOpen = RegionRay.isHere(mob.getWorld(), next) && !this.room.isProtected(mob.getWorld(), next);
        mob.setVelocity(isOpen ? way : new Vector());
        // The laser breaks the fall; what it does on impact counts instead
        mob.setFallDistance(0);
        return isOpen;
    }

    /** Ravagers break leaves they are pushed into: nobody uses them as a tool. */
    @EventHandler(ignoreCancelled = true)
    public void onChangeBlock(EntityChangeBlockEvent event) {
        if (this.mobs.containsKey(event.getEntity().getUniqueId())) event.setCancelled(true);
    }

    // region Thinking
    static void calm(Mob mob) {
        mob.getPersistentDataContainer().set(KEY, PersistentDataType.BOOLEAN, true);
        mob.setAware(false);
    }

    static void wake(Mob mob) {
        mob.getPersistentDataContainer().remove(KEY);
        mob.setAware(true);
    }

    /** Whatever happened while it was held, for example a stop of the server or a portal: here it thinks again. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mob mob)
                || !mob.getPersistentDataContainer().has(KEY)) return;
        HeldMob before = this.mobs.get(mob.getUniqueId());
        if (before != null) before.gone();
        wake(mob);
    }
    // endregion
}
