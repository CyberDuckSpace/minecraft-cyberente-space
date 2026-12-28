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
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.util.RayTraceResult;
import org.jspecify.annotations.Nullable;

/**
 * The buttons of the {@link GravityLaser}. A right click takes the object the player aims at and lets it go again, the
 * mouse wheel moves it while sneaking. On Bedrock a right click into the air does not arrive: there a tap or left click
 * does the same, and with sneaking it moves the object one step.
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
    private final Messages messages;
    private final CarViewers viewers;

    /** A held button and a click that arrives twice count once. */
    private final Map<UUID, HeldButton> buttons = new ConcurrentHashMap<>();

    GravityListener(HeavyObjects objects, Messages messages, CarViewers viewers) {
        this.objects = objects;
        this.messages = messages;
        this.viewers = viewers;
    }

    // region Clicks
    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !GravityLaser.isLaser(event.getItem())) return;
        Player player = event.getPlayer();
        if (event.getAction().isLeftClick()) {
            if (this.viewers.isBedrock(player)) tap(player);
            return;
        }
        if (!event.getAction().isRightClick()) return;
        // Doors and chests open as with any other item, unless the laser holds something
        boolean opens = event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable()
                && this.objects.heldBy(player) == null;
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
        boolean isArmed = event.getHand() == EquipmentSlot.HAND && this.objects.isArmed(player);
        if (!isArmed) {
            if (object == null) return;
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND && isNew(player)) this.messages.send(player, "gravity.too-heavy");
            return;
        }
        if (this.objects.heldBy(player) != null || object != null) {
            event.setCancelled(true);
            if (isNew(player)) toggle(player, object);
            return;
        }
        if (!this.objects.isEnabled() || !isPlaying(player)) return;
        // Repeated clicks of a button that is still down must not get the player into the ship
        if (!isNew(player) || this.objects.takeOut(player, clicked)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        HeavyObject object = this.objects.of(event.getAttacked()).orElse(null);
        if (object == null) return;
        event.setCancelled(true);
        if (!this.viewers.isBedrock(player) || !this.objects.isArmed(player)) return;
        if (player.isSneaking() && this.objects.heldBy(player) != null) tap(player);
        else if (isNew(player)) toggle(player, object);
    }

    /** The one button of Bedrock players. */
    private void tap(Player player) {
        if (!isNew(player)) return;
        HeavyObject held = this.objects.heldBy(player);
        if (held != null && player.isSneaking()) held.pushAround(player, 2 * PUSH);
        else toggle(player);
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
        toggle(player, this.objects.heldBy(player) == null ? aim(player) : null);
    }

    /** @param aimed null if there is nothing: then a held one is only let go */
    private void toggle(Player player, @Nullable HeavyObject aimed) {
        if (!isPlaying(player)) return;
        if (!this.objects.isEnabled()) {
            this.messages.send(player, "gravity.off");
            return;
        }
        HeavyObject held = this.objects.heldBy(player);
        if (held != null) held.release(player.getUniqueId());
        else if (aimed != null) this.objects.grab(player, aimed);
        else player.sendActionBar(this.messages.text("gravity.nothing"));
    }

    private static boolean isPlaying(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR && !player.isDead();
    }

    /** What the player looks at, if no wall is in between. */
    private @Nullable HeavyObject aim(Player player) {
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
                        entity -> this.objects.of(entity).isPresent());
        Entity found = hit == null ? null : hit.getHitEntity();
        return found == null ? null : this.objects.of(found).orElse(null);
    }

    /** The mouse wheel, and on Bedrock the other places of the hotbar. Without sneaking the laser is put away. */
    @EventHandler(ignoreCancelled = true)
    public void onScroll(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        HeavyObject held = this.objects.heldBy(player);
        if (held == null || !player.isSneaking()) return;
        event.setCancelled(true);
        held.push(player, isDown(event.getPreviousSlot(), event.getNewSlot()) ? -PUSH : PUSH);
    }

    /** From the last place to the first one is one step on. */
    static boolean isDown(int from, int to) {
        return Math.floorMod(to - from, SLOTS) <= SLOTS / 2;
    }
    // endregion

    // region Crafting
    /** It is no ingredient. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (holdsLaser(event.getInventory())) event.getInventory().setResult(null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter && holdsLaser(crafter.getInventory())) {
            event.setCancelled(true);
        }
    }

    private static boolean holdsLaser(Inventory inventory) {
        return Arrays.stream(inventory.getContents()).anyMatch(GravityLaser::isLaser);
    }
    // endregion
}
