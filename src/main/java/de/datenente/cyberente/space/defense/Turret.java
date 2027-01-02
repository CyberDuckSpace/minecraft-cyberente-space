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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.space.defense.TargetKind.Target;
import de.datenente.cyberente.space.moon.laser.LaserHead;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.jspecify.annotations.Nullable;

/** One laser on watch: looks around, turns its head and shoots. Only on its region, a step each {@link LaserHead#TURN_TICKS}. */
final class Turret implements Runnable {

    static final int PAUSE_TICKS = 20;
    private static final int PAUSE_STEPS = PAUSE_TICKS / LaserHead.TURN_TICKS;

    /** Slow targets are looked for once per second. */
    private static final int SLOW_STEPS = 4;

    private final LaserHead head;
    private final Supplier<Optional<Orders>> orders;

    /**
     * What a laser has to do right now.
     *
     * @param onShot what a shot costs
     */
    record Orders(LaserPost post, List<TargetKind> targets, Runnable onShot) {}

    private int steps;
    private int pause;
    private @Nullable Target aimed;

    /** @param orders empty while it does not work */
    Turret(LaserHead head, Supplier<Optional<Orders>> orders) {
        this.head = head;
        this.orders = orders;
    }

    @Override
    public void run() {
        this.steps++;
        Target target = this.aimed;
        this.aimed = null;
        if (target != null) {
            this.orders.get().ifPresent(now -> shoot(target, now));
            return;
        }
        if (this.pause > 0) {
            this.pause--;
            return;
        }
        boolean isSlowTurn = this.steps % SLOW_STEPS == 0;
        this.orders.get().ifPresent(now -> look(now, kind -> isSlowTurn || kind.isFast()));
    }

    private void look(Orders now, Predicate<TargetKind> isDue) {
        for (TargetKind kind : now.targets()) {
            if (!isDue.test(kind)) continue;
            Target target = kind.find(now.post()).orElse(null);
            if (target == null) continue;
            this.head.aim(target.place());
            // No time to aim first
            if (kind.isFast()) shoot(target, now);
            else this.aimed = target;
            return;
        }
    }

    private void shoot(Target target, Orders now) {
        this.pause = PAUSE_STEPS - 1;
        target.shoot();
        now.onShot().run();
        now.post()
                .muzzle()
                .getWorld()
                .playSound(now.post().muzzle(), Sound.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.BLOCKS, 1.5f, 1.9f);
    }
}
