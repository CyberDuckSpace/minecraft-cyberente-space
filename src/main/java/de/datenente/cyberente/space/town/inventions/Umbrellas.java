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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Whoever holds the umbrella in the main hand falls slowly. It is an effect that lasts for a moment and is given again and
 * again, so it is gone when the umbrella is, whatever happens in between. There is only a task for those who hold one.
 */
final class Umbrellas implements Listener {

    static final int PERIOD_TICKS = 5;

    /** A little longer than the pause between two. */
    static final int EFFECT_TICKS = 15;

    private final TaskScheduler scheduler;
    private final InventionRules rules;

    /** Who has a task. */
    private final Set<UUID> holders = ConcurrentHashMap.newKeySet();

    Umbrellas(TaskScheduler scheduler, InventionRules rules) {
        this.scheduler = scheduler;
        this.rules = rules;
    }

    /** Also when another slot is chosen. */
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

    private static boolean holds(Player player) {
        return InventionItems.is(player.getInventory().getItemInMainHand(), Invention.FEATHER_UMBRELLA);
    }

    private void look(Player player) {
        UUID id = player.getUniqueId();
        if (!holds(player) || !this.holders.add(id)) return;
        TaskHandle task = this.scheduler.runOnTimer(
                player, renewal -> renew(renewal, player), () -> this.holders.remove(id), 1L, PERIOD_TICKS);
        if (task == null) this.holders.remove(id);
    }

    private void renew(TaskHandle task, Player player) {
        if (!holds(player)) {
            task.cancel();
            this.holders.remove(player.getUniqueId());
            close(player);
            return;
        }
        if (this.rules.work(player) && isInTheAir(player)) open(player);
    }

    private static boolean isInTheAir(Player player) {
        return !player.isInsideVehicle() && !player.isFlying() && !player.isGliding() && !player.isInWater();
    }

    /** The effect of the moon or of a potion stays: it is longer or stronger. */
    private static void open(Player player) {
        PotionEffect present = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (present != null && !isOurs(present)) return;
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, EFFECT_TICKS, 0, false, false, false));
    }

    private static void close(Player player) {
        PotionEffect present = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (present != null && isOurs(present)) player.removePotionEffect(PotionEffectType.SLOW_FALLING);
    }

    /** Nothing else gives one that is so short and shows no picture. */
    static boolean isOurs(PotionEffect effect) {
        return effect.getAmplifier() == 0
                && !effect.isInfinite()
                && !effect.isAmbient()
                && effect.getDuration() <= EFFECT_TICKS
                && !effect.hasIcon();
    }
}
