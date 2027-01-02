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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * Shoots on while a button is held. The game only repeats the click every few ticks and never says that the button is up, so it
 * ends a moment after the last click. A single tap is a short burst.
 *
 * <p>On the player's thread.
 */
final class AutoFire {

    /** Java repeats a held right click every four ticks; one may come late. */
    static final int HOLD_TICKS = 5;

    /** One shot. */
    interface Shot {

        /** Of a gun that cannot shoot now. */
        int NONE = 0;

        /**
         * @param isFirst whether the button was up before; otherwise the pause is over for sure
         * @return ticks until the next one, or {@link #NONE}
         */
        int fire(Player player, boolean isFirst);
    }

    private final TaskScheduler scheduler;
    private final Shot shot;

    /** When somebody who shoots has clicked last, in ticks of their life. */
    private final Map<UUID, Integer> clicks = new ConcurrentHashMap<>();

    AutoFire(TaskScheduler scheduler, Shot shot) {
        this.scheduler = scheduler;
        this.shot = shot;
    }

    void click(Player player) {
        boolean isShooting = this.clicks.put(player.getUniqueId(), player.getTicksLived()) != null;
        if (!isShooting) next(player, true);
    }

    private void next(Player player, boolean isFirst) {
        UUID id = player.getUniqueId();
        int pause = isHeld(this.clicks.getOrDefault(id, Integer.MIN_VALUE), player.getTicksLived())
                ? this.shot.fire(player, isFirst)
                : Shot.NONE;
        boolean isOver = pause == Shot.NONE
                || this.scheduler.runOnLater(player, () -> next(player, false), () -> this.clicks.remove(id), pause)
                        == null;
        if (isOver) this.clicks.remove(id);
    }

    /** A new life starts to count again. */
    static boolean isHeld(int click, int now) {
        return click <= now && now - (long) click <= HOLD_TICKS;
    }
}
