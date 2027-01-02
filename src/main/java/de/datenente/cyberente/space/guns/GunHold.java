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
package de.datenente.cyberente.space.guns;

import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Players hold guns with both arms, like a loaded crossbow. In the hand of a Java player the gun gets that
 * {@linkplain GunBody body}. Bedrock players keep the usual one, as their game would want to load a crossbow; there the resource
 * pack lifts the arms. What Java players see of them is only sent.
 *
 * <p>Without the pack that knows both, everything stays as it was.
 */
public final class GunHold implements Listener {

    /** The game itself tells others about a new item first. */
    private static final int AFTER_GAME = 1;

    private final TaskScheduler scheduler;
    private final Predicate<@Nullable ItemStack> isGun;
    private final Predicate<Player> isBedrock;
    private final BooleanSupplier hasPack;

    /**
     * @param isGun finds all guns
     * @param isBedrock who plays on Bedrock
     * @param hasPack whether the resource pack has the looks for it
     */
    public GunHold(
            TaskScheduler scheduler,
            Predicate<@Nullable ItemStack> isGun,
            Predicate<Player> isBedrock,
            BooleanSupplier hasPack) {
        this.scheduler = scheduler;
        this.isGun = isGun;
        this.isBedrock = isBedrock;
        this.hasPack = hasPack;
    }

    /** How Java players see an item in the hand of somebody else. */
    public ItemStack shown(ItemStack held) {
        return this.isGun.test(held) && this.hasPack.getAsBoolean() ? GunBody.aimed(held) : held;
    }

    @EventHandler
    public void onEquipment(EntityEquipmentChangedEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        EntityEquipmentChangedEvent.EquipmentChange change =
                event.getEquipmentChanges().get(EquipmentSlot.HAND);
        if (change == null || !this.isGun.test(change.newItem())) return;
        later(player, () -> {
            takeUp(player);
            show(player, player.getTrackedBy());
        });
    }

    /** Somebody comes near. */
    @EventHandler
    public void onTrack(PlayerTrackEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !this.isBedrock.test(player)) return;
        Player viewer = event.getPlayer();
        later(player, () -> {
            if (player.getTrackedBy().contains(viewer)) show(player, List.of(viewer));
        });
    }

    private void later(Player player, Runnable action) {
        this.scheduler.runOnLater(player, action, () -> {}, AFTER_GAME);
    }

    /** The item in the hand becomes the one for this player. */
    private void takeUp(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!this.isGun.test(held)) return;
        boolean isAimed = this.hasPack.getAsBoolean() && !this.isBedrock.test(player);
        if (isAimed == GunBody.isAimed(held)) return;
        player.getInventory().setItemInMainHand(isAimed ? GunBody.aimed(held) : GunBody.plain(held));
    }

    private void show(Player player, Collection<Player> viewers) {
        ItemStack held = player.getInventory().getItemInMainHand();
        ItemStack shown = shown(held);
        // Others have got it as it is
        if (shown.equals(held)) return;
        for (Player viewer : viewers) {
            if (!this.isBedrock.test(viewer)) viewer.sendEquipmentChange(player, EquipmentSlot.HAND, shown);
        }
    }
}
