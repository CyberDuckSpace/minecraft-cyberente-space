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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.CarViewers;
import de.datenente.cyberente.space.vehicles.HeldButton;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.RayTraceResult;
import org.jspecify.annotations.Nullable;

/**
 * The buttons of the {@link GravityLaser}. A right click takes the object or monster the player aims at and lets it go
 * again, a left click flings it away, the mouse wheel moves it while sneaking. On Bedrock a right click into the air does not
 * arrive: there a tap or left click takes it too, and what the next one does is up to {@link Held#tap}.
 */
final class GravityListener implements Listener {

    /** How far away the laser finds something (blocks). */
    static final double REACH = 12;

    /** The aim can be this far off. */
    private static final double AIM_SIZE = 0.3;

    private static final double PUSH = 1;
    private static final int SLOTS = 9;
    private static final long TICK_NANOS = 50_000_000L;

    private final HeavyObjects objects;
    private final HeldMobs mobs;
    private final LaserHands hands;
    private final Messages messages;
    private final CarViewers viewers;

    /** A held button and a click that arrives twice count once. */
    private final Map<UUID, HeldButton> buttons = new ConcurrentHashMap<>();

    GravityListener(HeavyObjects objects, HeldMobs mobs, LaserHands hands, Messages messages, CarViewers viewers) {
        this.objects = objects;
        this.mobs = mobs;
        this.hands = hands;
        this.messages = messages;
        this.viewers = viewers;
    }

    // region Clicks
    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !this.hands.laser().is(event.getItem())) return;
        Player player = event.getPlayer();
        if (event.getAction().isLeftClick()) {
            // Nothing is mined with what hangs in front of it
            if (this.hands.heldBy(player.getUniqueId()) != null) event.setCancelled(true);
            pressLeft(player);
            return;
        }
        if (!event.getAction().isRightClick()) return;
        // Doors and chests open as with any other item, unless the laser holds something
        boolean opens = event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable()
                && this.hands.heldBy(player.getUniqueId()) == null;
        if (opens) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (isNew(player)) toggle(player);
    }

    /** Before the vehicles: with the laser in the hand a freighter gives out its load. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        Entity clicked = event.getRightClicked();
        HeavyObject object = this.objects.of(clicked).orElse(null);
        boolean isArmed = event.getHand() == EquipmentSlot.HAND && this.hands.isArmed(player);
        if (!isArmed) {
            if (object == null) return;
            event.setCancelled(true);
            if (event.getHand() != EquipmentSlot.HAND || !isNew(player)) return;
            if (!object.owner().click(player, object)) this.messages.send(player, "gravity.too-heavy");
            return;
        }
        boolean isBusy = this.hands.heldBy(player.getUniqueId()) != null;
        if (isBusy || object != null || this.mobs.isMonster(clicked)) {
            event.setCancelled(true);
            if (isNew(player)) toggle(player, clicked);
            return;
        }
        if (!this.objects.isEnabled() || !isPlaying(player)) return;
        // Repeated clicks of a button that is still down must not get the player into the ship
        if (!isNew(player) || this.objects.takeOut(player, clicked)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        Entity attacked = event.getAttacked();
        boolean isObject = this.objects.of(attacked).isPresent();
        if (this.hands.heldBy(player.getUniqueId()) != null) {
            event.setCancelled(true);
            pressLeft(player);
            return;
        }
        boolean takes = this.viewers.isBedrock(player)
                && this.hands.isArmed(player)
                && (isObject || this.mobs.isMonster(attacked));
        if (isObject || takes) event.setCancelled(true);
        if (takes && isNew(player)) toggle(player, attacked);
    }

    /** For Bedrock players it is the only button that works everywhere. */
    private void pressLeft(Player player) {
        boolean isBedrock = this.viewers.isBedrock(player);
        Held held = this.hands.heldBy(player.getUniqueId());
        if (held == null && !isBedrock || !isNew(player)) return;
        if (held == null) toggle(player);
        else if (isBedrock) held.tap(player.getUniqueId(), player.isSneaking());
        else held.fling(player.getUniqueId());
    }

    private boolean isNew(Player player) {
        int tick = (int) (System.nanoTime() / TICK_NANOS);
        return this.buttons
                .computeIfAbsent(player.getUniqueId(), id -> new HeldButton())
                .press(tick);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.buttons.remove(event.getPlayer().getUniqueId());
    }
    // endregion

    // region Holding
    private void toggle(Player player) {
        toggle(player, this.hands.heldBy(player.getUniqueId()) == null ? aim(player) : null);
    }

    /** @param aimed null if there is nothing: then what is held is only let go */
    private void toggle(Player player, @Nullable Entity aimed) {
        if (!isPlaying(player)) return;
        if (!this.objects.isEnabled()) {
            this.messages.send(player, "gravity.off");
            return;
        }
        Held held = this.hands.heldBy(player.getUniqueId());
        if (held != null) held.release(player.getUniqueId());
        else if (aimed == null)
            GravityBeam.miss(
                    player.getEyeLocation(), REACH, this.objects.services().scheduler());
        else take(player, aimed);
    }

    private void take(Player player, Entity aimed) {
        HeavyObject object = this.objects.of(aimed).orElse(null);
        if (object != null) {
            this.objects.grab(player, object);
        } else if (player.isInsideVehicle()) {
            this.messages.send(player, "gravity.in-vehicle");
        } else if (aimed instanceof Mob mob) {
            String controls = this.viewers.isBedrock(player) ? "gravity.mob.keys.bedrock" : "gravity.mob.keys.java";
            this.messages.send(player, this.mobs.grab(player, mob).orElse(controls));
        }
    }

    private static boolean isPlaying(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR && !player.isDead();
    }

    /** What the laser could take where the player looks, if no wall is in between. */
    private @Nullable Entity aim(Player player) {
        Location eye = player.getEyeLocation();
        // Folia: the reach is shorter than a chunk
        if (!Bukkit.isOwnedByCurrentRegion(eye, 1)) return null;
        RayTraceResult hit = eye.getWorld()
                .rayTrace(
                        eye,
                        eye.getDirection(),
                        REACH,
                        FluidCollisionMode.NEVER,
                        true,
                        AIM_SIZE,
                        entity -> this.objects.of(entity).isPresent() || this.mobs.isMonster(entity));
        return hit == null ? null : hit.getHitEntity();
    }

    /** The mouse wheel, and on Bedrock the other places of the hotbar. Without sneaking the laser is put away. */
    @EventHandler(ignoreCancelled = true)
    public void onScroll(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        Held held = this.hands.heldBy(player.getUniqueId());
        if (held == null || !player.isSneaking()) return;
        event.setCancelled(true);
        held.push(player.getUniqueId(), isDown(event.getPreviousSlot(), event.getNewSlot()) ? -PUSH : PUSH);
    }

    /** From the last place to the first one is one step on. */
    static boolean isDown(int from, int to) {
        return Math.floorMod(to - from, SLOTS) <= SLOTS / 2;
    }
    // endregion
}
