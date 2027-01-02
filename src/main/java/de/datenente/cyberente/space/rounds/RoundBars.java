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
package de.datenente.cyberente.space.rounds;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** The bar on top of the screen of everybody who plays one round: how far he is and how much time is left. */
final class RoundBars {

    private final RoundServices services;
    private final Map<UUID, BossBar> bars = new ConcurrentHashMap<>();

    RoundBars(RoundServices services) {
        this.services = services;
    }

    /** On the player's thread. */
    void show(Player player, Component status, int secondsLeft, int seconds) {
        Component text = this.services.messages().text("rounds.bar", status, time(secondsLeft));
        float progress = Math.clamp((float) secondsLeft / seconds, 0f, 1f);
        BossBar bar = this.bars.computeIfAbsent(
                player.getUniqueId(),
                id -> BossBar.bossBar(text, progress, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS));
        bar.name(text);
        bar.progress(progress);
        player.showBossBar(bar);
    }

    static String time(int seconds) {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    void hide(Collection<UUID> players) {
        this.services.onEach(players, player -> {
            BossBar bar = this.bars.remove(player.getUniqueId());
            if (bar != null) player.hideBossBar(bar);
        });
    }
}
