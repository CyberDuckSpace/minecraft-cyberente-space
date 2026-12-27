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
package de.datenente.cyberente.space.worlds;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Slow falling only until the ground: a short effect that is renewed on the way down, however high it was. */
public final class SafeFall {

    static final int EFFECT_TICKS = 3 * 20;
    private static final int ANIMAL_TICKS = 10 * 20;
    private static final long RENEW_TICKS = 20;

    private SafeFall() {}

    /** On the player's thread. */
    public static void start(TaskScheduler scheduler, Player player) {
        slow(player);
        scheduler.runOnTimer(player, task -> renew(task, player), null, RENEW_TICKS, RENEW_TICKS);
    }

    private static void renew(TaskHandle task, Player player) {
        if (!hasLanded(player)) {
            slow(player);
            return;
        }
        task.cancel();
        end(player);
    }

    /** Takes it away, but not the effect of the moon or of a potion. */
    static void end(Player player) {
        PotionEffect left = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
        if (left != null && left.getAmplifier() == 0 && !left.isInfinite() && left.getDuration() <= EFFECT_TICKS) {
            player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        }
    }

    static boolean hasLanded(Player player) {
        return player.isOnGround()
                || player.isInWater()
                || player.isInsideVehicle()
                || player.isFlying()
                || player.isGliding()
                || player.isDead();
    }

    /** A stronger or longer one stays. */
    public static void slow(LivingEntity target) {
        slow(target, EFFECT_TICKS);
    }

    /** Nobody renews it for animals, so it lasts for the whole way down. */
    public static void slowAnimal(LivingEntity target) {
        slow(target, ANIMAL_TICKS);
    }

    private static void slow(LivingEntity target, int ticks) {
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, ticks, 0, true, false));
    }
}
