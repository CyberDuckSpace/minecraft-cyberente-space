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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Plays a duck: walks, turns, quacks and sits, whatever it has to do in the town. One step every {@link DuckWalk#STEP_TICKS}, on
 * the region of the duck; it is only animated while somebody sees it.
 */
public final class DuckActor {

    /** Degrees in one step. */
    private static final float TURN = 22;

    /** Ticks between two quacks (12 to 40 s). */
    private static final int MIN_SILENCE = 240;

    private static final int MAX_SILENCE = 800;

    private static final double HEARD = 20;
    private static final String VOICE = "cyberente:duck.quack";
    private static final double MOVES = 1e-4;

    /** How often it looks who is there. */
    private static final int LOOK_AROUND_TICKS = 10;

    private final Ducks ducks;
    private final DuckBody body;
    private final DuckWalk walk;

    private Activity activity = Activity.STAND;
    private int ticks;
    private int since;
    private int nextQuack;
    private int quackUntil;
    private float yaw;
    private float wantedYaw;

    public DuckActor(Ducks ducks, DuckBody body, DuckWalk walk, float yaw) {
        this.ducks = ducks;
        this.body = body;
        this.walk = walk;
        this.yaw = yaw;
        this.wantedYaw = yaw;
        this.nextQuack = silence();
    }

    private static int silence() {
        return ThreadLocalRandom.current().nextInt(MIN_SILENCE, MAX_SILENCE);
    }

    public DuckBody body() {
        return this.body;
    }

    public DuckWalk walk() {
        return this.walk;
    }

    /** One step; it stands where it does not walk. */
    public void play(boolean mayWalk) {
        play(mayWalk, Activity.STAND);
    }

    /**
     * One step.
     *
     * @param mayWalk whether it goes on if it is on its way
     * @param rest what it does otherwise: stand or sit
     */
    void play(boolean mayWalk, Activity rest) {
        this.ticks += DuckWalk.STEP_TICKS;
        Location here = this.body.place();
        boolean walks = mayWalk && this.walk.isOnTheWay() && !isQuacking();
        if (walks) {
            Vector before = this.walk.position();
            this.walk.step();
            lookAlong(this.walk.position().subtract(before));
        }
        this.walk.settle(here);
        this.yaw = turn(this.yaw, this.wantedYaw);
        this.body.follow(this.walk.position(), this.walk.swims(), this.yaw);
        if (this.ticks % LOOK_AROUND_TICKS == 0) this.body.updateViewers();
        if (!this.body.isSeen()) return;
        begin(now(walks, rest));
        this.body.show(this.activity, DuckAnimation.at(this.activity, this.ticks - this.since), this.yaw);
        if (this.ticks >= this.nextQuack) quack();
    }

    private Activity now(boolean walks, Activity rest) {
        if (this.walk.swims()) return Activity.SWIM;
        if (isQuacking()) return Activity.QUACK;
        return walks ? Activity.WALK : rest;
    }

    private void begin(Activity now) {
        if (now == this.activity) return;
        this.activity = now;
        this.since = this.ticks;
    }

    // region Turning
    private void lookAlong(Vector way) {
        if (way.lengthSquared() > MOVES) this.wantedYaw = yawOf(way);
    }

    /** Turns to a place, in the next steps. */
    public void face(Location place) {
        Vector way = place.toVector().subtract(this.body.place().toVector());
        if (way.lengthSquared() > MOVES) face(yawOf(way));
    }

    public void face(float yaw) {
        this.wantedYaw = yaw;
    }

    private static float yawOf(Vector way) {
        return (float) Math.toDegrees(Math.atan2(-way.getX(), way.getZ()));
    }

    /** On the shorter side. */
    static float turn(float from, float to) {
        float way = Location.normalizeYaw(to - from);
        return Location.normalizeYaw(from + Math.clamp(way, -TURN, TURN));
    }
    // endregion

    // region Quacking
    private boolean isQuacking() {
        return this.ticks < this.quackUntil;
    }

    /** Stops for it, and everybody near hears it. */
    public void quack() {
        this.nextQuack = this.ticks + silence();
        // A second one right after it would only stutter
        if (isQuacking()) return;
        this.quackUntil = this.ticks + DuckAnimation.QUACK_TICKS;
        Location place = this.body.place();
        NpcViewers viewers = this.ducks.viewers();
        for (Player player : this.body.watchers()) {
            if (player.getLocation().distanceSquared(place) > HEARD * HEARD) continue;
            if (viewers.pack().test(player)) player.playSound(place, VOICE, SoundCategory.NEUTRAL, 0.7f, pitch());
            else player.playSound(place, Sound.ENTITY_CHICKEN_AMBIENT, SoundCategory.NEUTRAL, 0.7f, pitch());
        }
    }

    private static float pitch() {
        return ThreadLocalRandom.current().nextFloat(0.9f, 1.15f);
    }
    // endregion
}
