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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.space.compass.Arrow;
import de.datenente.cyberente.space.race.run.RaceProgress;
import de.datenente.cyberente.space.race.run.RaceView;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.vehicles.car.LentCar;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** See {@link PondViews}. The speed is in the action bar, so the rest is in the bar on top. On the thread of the driver. */
final class PondView implements RaceView {

    /** What the bar says behind the arrow. */
    @FunctionalInterface
    interface Status {
        Component text(RaceProgress progress, int place, int drivers);
    }

    private static final int SHOW_TICKS = 5;

    /** Over the ground of the town: the sparks on a buoy, and the sign above the gate. */
    private static final double SPARKS = 2.5;

    private static final double SIGN = 4;

    private final PondViews views;
    private final Player driver;
    private final PondPlace pond;
    private final Status status;
    private final BossBar bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
    private final @Nullable PointingArrow arrow;
    private final GateSign sign;
    private int ticks;

    PondView(PondViews views, Player driver, PondPlace pond, Status status) {
        this.views = views;
        this.driver = driver;
        this.pond = pond;
        this.status = status;
        this.arrow = views.isBedrock().test(driver) ? null : new PointingArrow(views.plugin(), driver);
        this.sign = new GateSign(views.plugin(), views.scheduler(), driver);
    }

    @Override
    public void show() {
        this.bar.name(this.views.messages().text("race.hud.wait"));
        this.driver.showBossBar(this.bar);
    }

    @Override
    public void update(RaceProgress progress, @Nullable LentCar boat, int place, int drivers) {
        Gate gate = progress.nextGate();
        Location here = this.driver.getLocation();
        Location next = this.pond.above(here.getWorld(), gate.spot().at(), SIGN);
        if (this.arrow != null) this.arrow.point(boat, next);
        if (this.ticks++ % SHOW_TICKS != 0) return;
        Component name = this.views.gate(progress);
        this.sign.show(next, name);
        this.bar.progress(progress.share());
        this.bar.name(Component.text(Arrow.to(here, next.getX() - here.getX(), next.getZ() - here.getZ()) + "  ")
                .append(this.status.text(progress, place, drivers)));
        for (Point buoy : PondPlace.buoys(gate)) {
            Location top = this.pond.above(here.getWorld(), buoy, SPARKS);
            this.driver.spawnParticle(Particle.HAPPY_VILLAGER, top, 6, 0.2, 0.8, 0.2, 0, null, true);
        }
    }

    @Override
    public void hide() {
        this.driver.hideBossBar(this.bar);
        if (this.arrow != null) this.arrow.remove();
        this.sign.remove();
    }
}
