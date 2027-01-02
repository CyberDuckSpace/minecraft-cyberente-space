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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The bar on top of the screen of a driver: lap, place and time. On the player's thread. */
final class RaceHud implements RaceView {

    private static final int INTERVAL_TICKS = 4;

    private final Messages messages;
    private final Player player;
    private final int laps;
    private int ticks;
    private final BossBar bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);

    RaceHud(Messages messages, Player player, int laps) {
        this.messages = messages;
        this.player = player;
        this.laps = laps;
    }

    @Override
    public void show() {
        this.bar.name(this.messages.text("race.hud.wait"));
        this.player.showBossBar(this.bar);
    }

    @Override
    public void hide() {
        this.player.hideBossBar(this.bar);
    }

    @Override
    public void update(RaceProgress progress, @Nullable LentCar car, int place, int drivers) {
        if (++this.ticks % INTERVAL_TICKS != 0) return;
        String time = RaceClock.show(RaceClock.millis(progress.ticks()));
        this.bar.color(progress.isWrongWay() ? BossBar.Color.RED : BossBar.Color.BLUE);
        this.bar.progress(progress.share());
        if (progress.isWrongWay()) this.bar.name(this.messages.text("race.hud.wrong-way"));
        else if (drivers > 1)
            this.bar.name(this.messages.text("race.hud.place", progress.lap(), this.laps, place, drivers, time));
        else this.bar.name(this.messages.text("race.hud.alone", progress.lap(), this.laps, time));
    }
}
