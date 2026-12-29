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
package de.datenente.cyberente.space.combat.gear;

import de.datenente.cyberente.messages.Messages;
import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** A right click with a med kit heals at once. */
final class MedKitListener implements Listener {

    private static final int TICKS_PER_SECOND = 20;

    /** One click can arrive several times: only later ones are told to wait. */
    private static final int SAME_CLICK_TICKS = 10;

    private final CombatConfig.MedKit values;
    private final Messages messages;
    private final BooleanSupplier enabled;

    MedKitListener(CombatConfig.MedKit values, Messages messages, BooleanSupplier enabled) {
        this.values = values;
        this.messages = messages;
        this.enabled = enabled;
    }

    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        if (hand == null || !event.getAction().isRightClick() || !CombatItem.MED_KIT.is(event.getItem())) return;
        Player player = event.getPlayer();
        // Doors and chests open as with any other item
        Block block = event.getClickedBlock();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) return;
        use(player, hand);
    }

    private void use(Player player, EquipmentSlot hand) {
        ItemStack item = player.getInventory().getItem(hand);
        if (!this.enabled.getAsBoolean()) {
            player.sendActionBar(this.messages.text("combat.off"));
            return;
        }
        int left = player.getCooldown(item);
        if (left > 0) {
            if (left > this.values.cooldownTicks() - SAME_CLICK_TICKS) return;
            player.sendActionBar(this.messages.text("combat.med-kit.wait", seconds(left)));
            return;
        }
        double before = player.getHealth();
        player.heal(this.values.heal(), EntityRegainHealthEvent.RegainReason.CUSTOM);
        // Nothing to heal, or another plugin is against it: then it is not used up
        if (player.getHealth() <= before) {
            player.sendActionBar(this.messages.text("combat.med-kit.healthy"));
            return;
        }
        player.setCooldown(item, this.values.cooldownTicks());
        if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().setItem(hand, item.subtract());
        player.getWorld()
                .playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, SoundCategory.PLAYERS, 0.8f, 1.6f);
        player.getWorld().spawnParticle(Particle.HEART, player.getEyeLocation(), 4, 0.3, 0.3, 0.3, 0);
    }

    /** Rounded up: never "0 seconds". */
    static int seconds(int ticks) {
        return Math.ceilDiv(ticks, TICKS_PER_SECOND);
    }
}
