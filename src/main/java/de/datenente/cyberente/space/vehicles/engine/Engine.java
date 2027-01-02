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
package de.datenente.cyberente.space.vehicles.engine;

import de.datenente.cyberente.space.vehicles.Vehicle;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The engine of one vehicle. It is only heard while somebody drives, and not for long while the vehicle stands. On its region. */
public final class Engine {

    /** This long without moving, and it is quiet. */
    static final int QUIET_AFTER_TICKS = 100;

    /** Slower than this part of the top speed is standing. */
    static final double STANDSTILL = 0.01;

    /** One tone, again and again. */
    private static final class Loop {

        private final EngineTone tone;
        private final boolean isPack;
        /** Ticks until the next one. Goes on without a driver, so getting in and out does not pile up sounds. */
        private int wait;

        private Loop(EngineTone tone, boolean isPack) {
            this.tone = tone;
            this.isPack = isPack;
        }
    }

    private final EngineSpeaker speaker;
    private final Loop pack;
    private final @Nullable Loop plain;
    private int standing;

    public Engine(EngineKind kind, EngineSpeaker speaker) {
        this.speaker = speaker;
        this.pack = new Loop(kind.pack(), true);
        EngineTone tone = kind.plain();
        this.plain = tone == null ? null : new Loop(tone, false);
    }

    /**
     * Every tick of the vehicle.
     *
     * @param speed 0 = standing, 1 = top speed; backwards and faster are fine
     */
    public void tick(Vehicle vehicle, @Nullable Player driver, double speed) {
        float part = (float) Math.min(1, Math.abs(speed));
        this.standing = driver == null || part >= STANDSTILL ? 0 : this.standing + 1;
        boolean isOn = driver != null && this.standing <= QUIET_AFTER_TICKS;
        tick(this.pack, vehicle, isOn ? driver : null, part);
        if (this.plain != null) tick(this.plain, vehicle, isOn ? driver : null, part);
    }

    private void tick(Loop loop, Vehicle vehicle, @Nullable Player driver, float speed) {
        if (loop.wait > 0) loop.wait--;
        if (loop.wait > 0 || driver == null) return;
        loop.wait = loop.tone.interval(speed);
        this.speaker.play(vehicle, driver, loop.tone, loop.isPack, speed);
    }
}
