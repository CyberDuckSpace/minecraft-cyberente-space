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
package de.datenente.cyberente.space.vacuum;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.sounds.SoundGroup;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** Tells players that there is no air: big on the screen now and then, and all the time above the hotbar. */
final class VacuumWarning {

    private static final Title.Times TIMES =
            Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(2500), Duration.ofMillis(500));

    /** Seconds between two big ones. Out there it matters more. */
    private static final int SHELTERED_PAUSE = 30;

    private static final int OUTSIDE_PAUSE = 10;

    private record Shown(Exposure exposure, int seconds) {}

    private final Messages messages;
    private final Map<UUID, Shown> shown = new ConcurrentHashMap<>();

    VacuumWarning(Messages messages) {
        this.messages = messages;
    }

    void sheltered(Player player) {
        show(player, Exposure.SHELTERED, SHELTERED_PAUSE, "vacuum.sheltered.title", "vacuum.sheltered.subtitle");
        player.sendActionBar(this.messages.text("vacuum.sheltered.bar"));
    }

    void outside(Player player, AirLeft left, AirLeft.Step step) {
        show(player, Exposure.OUTSIDE, OUTSIDE_PAUSE, "vacuum.outside.title", "vacuum.outside.subtitle");
        player.sendActionBar(
                switch (step) {
                    case GRACE -> this.messages.text("vacuum.outside.grace", left.graceSeconds());
                    case RUNNING_OUT -> this.messages.text("vacuum.outside.air", left.airSeconds());
                    case SUFFOCATING, SPARED -> this.messages.text("vacuum.outside.empty");
                });
    }

    private void show(Player player, Exposure exposure, int pause, String title, String subtitle) {
        UUID id = player.getUniqueId();
        Shown before = this.shown.get(id);
        if (before != null && before.exposure() == exposure && before.seconds() < pause) {
            this.shown.put(id, new Shown(exposure, before.seconds() + 1));
            return;
        }
        this.shown.put(id, new Shown(exposure, 1));
        player.showTitle(Title.title(this.messages.text(title), this.messages.text(subtitle), TIMES));
        SoundGroup.WARNINGS.play(
                player, player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.8f, 0.8f);
    }

    void forget(UUID player) {
        this.shown.remove(player);
    }
}
