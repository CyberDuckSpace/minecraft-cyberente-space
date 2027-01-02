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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.tools.HandMotion;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.Track;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.function.BooleanSupplier;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * The buttons of a {@link Gun}: a right click shoots, a held one again and again. On Bedrock a right click into the
 * air does not arrive: there a tap or left click shoots too.
 */
final class GunListener implements Listener {

    private final Gun gun;
    private final LaserShot shot;
    private final Track<GunPower> levels;
    private final Messages messages;
    private final BedrockPlayers bedrockPlayers;
    private final DeviceKind kind;
    private final DevicePower power;
    private final HandMotion motion;
    private final BooleanSupplier enabled;
    private final AutoFire autoFire;

    GunListener(
            Gun gun,
            LaserShot shot,
            Track<GunPower> levels,
            Messages messages,
            BedrockPlayers bedrockPlayers,
            DeviceKind kind,
            DevicePower power,
            HandMotion motion,
            BooleanSupplier enabled,
            TaskScheduler scheduler) {
        this.gun = gun;
        this.shot = shot;
        this.levels = levels;
        this.messages = messages;
        this.bedrockPlayers = bedrockPlayers;
        this.kind = kind;
        this.power = power;
        this.motion = motion;
        this.enabled = enabled;
        this.autoFire = new AutoFire(scheduler, this::fire);
    }

    /** Clicks into the air arrive as cancelled. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !this.gun.is(event.getItem())) return;
        Player player = event.getPlayer();
        if (event.getAction().isLeftClick()) {
            if (!this.bedrockPlayers.isBedrock(player)) return;
            event.setCancelled(true);
            shoot(player);
            return;
        }
        if (!event.getAction().isRightClick()) return;
        // Doors and chests open as with any other item
        boolean opens = event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable()
                && !player.isSneaking();
        if (opens) return;
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        shoot(player);
    }

    /** Close to somebody. Villagers, vehicles and the like do what they always do. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !LaserShot.isTarget(event.getRightClicked())) return;
        if (!this.gun.isHeldBy(player)) return;
        event.setCancelled(true);
        shoot(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        if (!LaserShot.isTarget(event.getAttacked()) || !this.gun.isHeldBy(player)) return;
        if (!this.bedrockPlayers.isBedrock(player)) return;
        event.setCancelled(true);
        shoot(player);
    }

    private void shoot(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (this.levels.at(this.gun.levels(item)).isRapid()) this.autoFire.click(player);
        else fire(player, true);
    }

    /** Whether somebody may shoot at all; they read why not. */
    private boolean isReady(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) return false;
        if (!this.enabled.getAsBoolean()) {
            player.sendActionBar(this.messages.text("guns.off"));
            return false;
        }
        if (player.isInsideVehicle()) {
            player.sendActionBar(this.messages.text("guns.in-vehicle"));
            return false;
        }
        return true;
    }

    /** See {@link AutoFire.Shot}. */
    private int fire(Player player, boolean isFirst) {
        // Meanwhile it can be put away
        if (!this.gun.isHeldBy(player) || !isReady(player)) return AutoFire.Shot.NONE;
        // The same click can arrive several times, a held button goes on clicking
        ItemStack item = player.getInventory().getItemInMainHand();
        if (isFirst && player.hasCooldown(item)) return AutoFire.Shot.NONE;
        if (!this.power.check(player, item, this.kind)) return AutoFire.Shot.NONE;
        GunPower strength = this.levels.at(this.gun.levels(item));
        player.setCooldown(item, strength.pause());
        this.shot.fire(player, player.getEyeLocation(), strength);
        this.motion.shoots(player, strength.pause());
        this.power.use(player, item, this.kind, 1);
        this.power.show(player, item, this.kind);
        return strength.pause();
    }
}
