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
package de.datenente.cyberente.space.moon;

import de.datenente.cyberente.messages.Messages;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

/**
 * The bar on the moon: its sky is always dark, so it shows the side instead of the time. The sides take turns from west
 * to east; the station at the middle is on the day side.
 */
public final class MoonSides {

    /** Blocks from one side to the next. */
    static final int SIDE_WIDTH = 1000;

    private final BossBar day;
    private final BossBar night;
    private final BooleanSupplier enabled;

    public MoonSides(Messages messages, BooleanSupplier enabled) {
        this.day = BossBar.bossBar(messages.text("moon.side.day"), 1f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        this.night =
                BossBar.bossBar(messages.text("moon.side.night"), 1f, BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS);
        this.enabled = enabled;
    }

    /** The bar for a place, null if it is not on the moon. */
    public @Nullable BossBar bar(Location location) {
        if (!this.enabled.getAsBoolean() || !MoonRules.isMoon(location.getWorld())) return null;
        return isDaySide(location.getBlockX()) ? this.day : this.night;
    }

    static boolean isDaySide(int x) {
        return Math.floorMod(x + SIDE_WIDTH / 2, 2 * SIDE_WIDTH) < SIDE_WIDTH;
    }
}
