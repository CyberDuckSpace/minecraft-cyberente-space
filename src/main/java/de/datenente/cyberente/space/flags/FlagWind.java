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
package de.datenente.cyberente.space.flags;

import java.util.function.BooleanSupplier;
import org.bukkit.World;

/**
 * What the wind of the world ({@link WindDirection}) does to a flag. One on a free-standing mast turns with it. All
 * others keep the direction they were placed in: on a wall or pillar the cloth is fixed to the block, and beside a mast
 * with blocks around it the cloth would turn into them. Those only wave less the more the wind comes from the front.
 *
 * <p>While it is off every flag points where it was placed. Call on the region thread of the flag.
 */
final class FlagWind {

    /** How often the surroundings of a mast are looked at. */
    static final long ROOM_CHECK_TICKS = 40;

    /** Part of the usual wave that is left when the wind blows against the flag. */
    static final double WEAKEST_WAVE = 0.5;

    private static final double TICKS_PER_SECOND = 20.0;

    private final BooleanSupplier enabled;

    FlagWind(BooleanSupplier enabled) {
        this.enabled = enabled;
    }

    /** For a flag that appears now: it already points where the others do. */
    FlagTurn start(World world, FlagData data, FlagDesign design) {
        FlagTurn turn = new FlagTurn(data.baseAngle(), data.offset());
        if (data.mount() == FlagMount.POST && this.enabled.getAsBoolean()) {
            turn.obstacles(FlagRoom.obstacles(world, data, design, turn.maxOffset()));
            turn.jump(turn.target(direction(world)));
        }
        return turn;
    }

    /**
     * Turns the flag as far as it gets in {@code ticks}.
     *
     * @param watched whether somebody could see it jump
     */
    void blow(World world, FlagModel model, int ticks, boolean watched) {
        FlagTurn turn = model.turn;
        if (model.data.mount() != FlagMount.POST) return;
        boolean blowing = this.enabled.getAsBoolean();
        if (!blowing && turn.isHome()) return;

        if (blowing && model.isRoomCheckDue(world.getGameTime(), ROOM_CHECK_TICKS)) {
            turn.obstacles(FlagRoom.obstacles(world, model.data, model.design, turn.maxOffset()));
        }
        double target = blowing ? turn.target(direction(world)) : turn.home();
        if (watched) turn.turn(target, ticks / TICKS_PER_SECOND);
        else turn.jump(target);
    }

    /** The wave of a flag that points in this direction. */
    WaveAnimation.Wind wave(World world, double angle) {
        WaveAnimation.Wind weather = WaveAnimation.wind(world.hasStorm(), world.isThundering());
        return this.enabled.getAsBoolean() ? weather.weakened(strength(direction(world) - angle)) : weather;
    }

    /** 1 along the flag, {@link #WEAKEST_WAVE} against it. */
    static double strength(double angleToWind) {
        return WEAKEST_WAVE + (1 - WEAKEST_WAVE) * (1 + Math.cos(angleToWind)) / 2;
    }

    private static double direction(World world) {
        return WindDirection.at(world.getName(), world.getGameTime());
    }
}
