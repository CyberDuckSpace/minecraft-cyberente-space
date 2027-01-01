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
package de.datenente.cyberente.space.tools;

import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;

/**
 * Tells the game of a Bedrock player what it does not know about the device in the own hand. The resource pack can only ask for
 * cooldowns, so these are some that belong to no item: they block nothing, and nobody sees them. Without the pack nothing happens.
 *
 * <p>{@code scripts/device_bedrock.py} of the resource pack has the same names. On the player's thread.
 */
final class BedrockSignals {

    private static final Key WORKS = Key.key("cyberente", "works");

    /** Longer than any block takes. It is stopped before, but if that is ever missed, it must not glow for long. */
    private static final int LONG_TICKS = 15 * 20;

    private BedrockSignals() {}

    /**
     * The game knows what is left of the pause, but not how long it is, which depends on the upgrades. This one is twice as long, so
     * the difference is the pause.
     *
     * @param gun its look, which is also the name of its own cooldown
     */
    static void shoots(Player player, String gun, int pause) {
        player.setCooldown(Key.key(gun + "_charge"), 2 * pause);
    }

    static void works(Player player) {
        player.setCooldown(WORKS, LONG_TICKS);
    }

    /** It stops after this time if nothing follows; at once is one tick, as an end without a beginning would say nothing. */
    static void stops(Player player, int ticks) {
        if (player.getCooldown(WORKS) > ticks) player.setCooldown(WORKS, ticks);
    }

    static void worksOnce(Player player, int ticks) {
        player.setCooldown(WORKS, ticks);
    }
}
