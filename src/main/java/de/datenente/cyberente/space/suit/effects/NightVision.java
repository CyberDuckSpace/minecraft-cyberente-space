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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.function.Predicate;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Seeing in the dark: level 1 on moon and Mars, level 2 everywhere, level 3 also takes away the darkness of wardens. */
final class NightVision {

    private static final int EVERYWHERE = 2;
    private static final int AGAINST_DARKNESS = 3;

    /** Below ten seconds the picture would blink. */
    private static final int TICKS = 30 * 20;

    private static final int RENEW_BELOW_TICKS = 15 * 20;

    private final Predicate<World> spaceWorld;

    NightVision(Predicate<World> spaceWorld) {
        this.spaceWorld = spaceWorld;
    }

    void tick(Player player, Worn worn) {
        int level = worn.level(SuitModule.NIGHT_VISION);
        if (level == 0 || level < EVERYWHERE && !this.spaceWorld.test(player.getWorld())) {
            end(player);
            return;
        }
        PotionEffect present = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (present != null && (present.isInfinite() || present.getDuration() > RENEW_BELOW_TICKS)) return;
        // Without picture and particles; it ends by itself if nobody renews it
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, TICKS, 0, true, false, false));
    }

    /** A potion of the player goes on. */
    static void end(Player player) {
        PotionEffect present = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (present != null && isOurs(present)) player.removePotionEffect(PotionEffectType.NIGHT_VISION);
    }

    private static boolean isOurs(PotionEffect effect) {
        return effect.isAmbient() && !effect.hasIcon() && !effect.isInfinite() && effect.getDuration() <= TICKS;
    }

    static boolean stopsDarkness(Worn worn) {
        return worn.level(SuitModule.NIGHT_VISION) >= AGAINST_DARKNESS;
    }
}
