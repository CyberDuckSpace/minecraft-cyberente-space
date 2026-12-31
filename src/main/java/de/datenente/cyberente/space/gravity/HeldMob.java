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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.upgrades.GravityPower;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * A monster in the beam of a {@link GravityLaser}: it hangs in front of the holder and does nothing. After a while the laser
 * lets go by itself. Flung away it is on its {@link MobFlight}, and only after that it is itself again.
 *
 * <p>Runs on the scheduler of the monster (Folia: who holds it is in the same region, or it lets go).
 */
final class HeldMob implements Held {

    /** Ten seconds. */
    static final int MAX_TICKS = 200;

    /** Blocks per tick towards the place in front of the holder, with a usual laser. */
    private static final double SPEED = 0.8;

    /** Part of the way in one tick, so it does not swing around the place. */
    private static final double PULL = 0.5;

    private static final int BAR_TICKS = 10;
    private static final int DUST_TICKS = 4;
    private static final int TICKS_PER_SECOND = 20;

    private final HeldMobs mobs;
    private final Mob mob;
    private final LivingEntity holder;
    private final GravityBeam beam;
    private double distance;
    private int ticks;
    private boolean refused;
    private boolean over;
    private @Nullable MobFlight flight;
    private TaskHandle task = TaskHandle.NONE;

    HeldMob(HeldMobs mobs, Mob mob, LivingEntity holder) {
        this.mobs = mobs;
        this.mob = mob;
        this.holder = holder;
        Location eye = holder.getEyeLocation();
        this.distance = limit(eye.distance(middle()));
        this.beam = new GravityBeam(middle(), eye, mobs.services().folia());
    }

    void start() {
        HeldMobs.calm(this.mob);
        this.mobs.services().hands().take(this.holder.getUniqueId(), this);
        sound(Sound.BLOCK_BEACON_ACTIVATE);
        TaskHandle handle =
                this.mobs.services().scheduler().runOnTimer(this.mob, ignored -> tick(), this::gone, 1L, 1L);
        if (handle == null) gone();
        else this.task = handle;
    }

    Mob mob() {
        return this.mob;
    }

    private Location middle() {
        return this.mob.getLocation().add(0, this.mob.getHeight() / 2, 0);
    }

    private GravityPower power() {
        return this.mobs.services().hands().power(this.holder);
    }

    private double limit(double wanted) {
        return Math.clamp(wanted, this.mob.getWidth() / 2 + HeavyObject.MIN_SPACE, power().hold());
    }

    // region Buttons
    @Override
    public boolean isHere() {
        return Bukkit.isOwnedByCurrentRegion(this.mob);
    }

    @Override
    public void release(UUID by) {
        if (this.over || this.flight != null) return;
        sound(Sound.BLOCK_BEACON_DEACTIVATE);
        finish();
    }

    @Override
    public void push(UUID by, double blocks) {
        this.distance = limit(this.distance + blocks);
        tellStatus();
    }

    @Override
    public void fling(UUID by) {
        if (this.over || this.flight != null) return;
        this.beam.remove();
        this.mobs.services().hands().drop(this.holder.getUniqueId(), this);
        Vector way = this.holder.getEyeLocation().getDirection();
        this.flight = new MobFlight(this.mobs, this.mob, this.holder, way);
        sound(Sound.ENTITY_WIND_CHARGE_WIND_BURST);
    }

    /** One button: it flings, and lets go gently while sneaking. */
    @Override
    public void tap(UUID by, boolean isSneaking) {
        if (isSneaking) release(by);
        else fling(by);
    }
    // endregion

    // region Moving
    private void tick() {
        if (this.over) return;
        if (!this.mob.isValid()) {
            gone();
        } else if (this.flight != null) {
            if (!this.flight.tick()) finish();
        } else if (!canHold()) {
            release(this.holder.getUniqueId());
        } else if (++this.ticks > MAX_TICKS) {
            tell("gravity.mob.too-long");
            release(this.holder.getUniqueId());
        } else {
            follow();
            show();
            // A short grip counts as a whole one
            if (this.ticks % HeavyObject.CHECK_TICKS == 1) {
                this.mobs.services().hands().drain(this.holder, HeavyObject.CHECK_TICKS);
            }
        }
    }

    /** Not offline, dead, in another world, too far away or without a laser in the hand that is strong enough. */
    private boolean canHold() {
        // In another region not even its equipment can be read
        if (!this.mobs.isEnabled() || !Bukkit.isOwnedByCurrentRegion(this.holder)) return false;
        double breaking = power().breaking();
        return this.holder.isValid()
                && !this.holder.isDead()
                && this.holder.getWorld().equals(this.mob.getWorld())
                && !this.holder.isInsideVehicle()
                && this.holder.getEyeLocation().distanceSquared(middle()) <= breaking * breaking
                && this.mobs.services().hands().canHold(this.holder)
                && !HeldMobs.isTooBig(this.mob.getWidth(), this.mob.getHeight(), power().size());
    }

    private void follow() {
        Location eye = this.holder.getEyeLocation();
        double speed = SPEED * power().speed();
        Vector way = eye.getDirection()
                .multiply(limit(this.distance))
                .add(eye.toVector())
                .subtract(middle().toVector())
                .multiply(PULL);
        if (way.length() > speed) way.normalize().multiply(speed);
        this.refused = !this.mobs.moves(this.mob, way);
        if (this.mob instanceof Creeper creeper) creeper.setFuseTicks(0);
    }

    private void show() {
        if (this.ticks % HeavyBody.MOVE_TICKS == 0) {
            Location eye = this.holder.getEyeLocation();
            this.beam.show(middle(), eye);
            if (this.ticks % DUST_TICKS == 0) {
                GravityBeam.dust(
                        middle(),
                        eye,
                        this.mob.getTrackedBy().stream()
                                .filter(this.mobs.services().viewers()::isBedrock)
                                .toList());
            }
        }
        if (this.ticks % BAR_TICKS == 0) tellStatus();
    }

    private void tellStatus() {
        if (!(this.holder instanceof Player player)) return;
        Messages messages = this.mobs.services().messages();
        int seconds = (MAX_TICKS - this.ticks) / TICKS_PER_SECOND;
        player.sendActionBar(
                this.refused
                        ? messages.text("gravity.mob.protected")
                        : messages.text("gravity.mob.status", this.mob.name(), Math.round(this.distance), seconds)
                                .append(this.mobs.services().hands().batteryHint(player)));
    }

    private void tell(String message) {
        if (this.holder instanceof Player player)
            this.mobs.services().messages().send(player, message);
    }

    private void sound(Sound sound) {
        this.mob.getWorld().playSound(middle(), sound, SoundCategory.PLAYERS, 0.8f, 1.7f);
    }
    // endregion

    // region Leaving
    private void finish() {
        gone();
        HeldMobs.wake(this.mob);
    }

    /** It is not there any more: dead or unloaded. What is saved with it is put right when it comes back. */
    void gone() {
        if (this.over) return;
        this.over = true;
        this.task.cancel();
        this.beam.remove();
        this.mobs.services().hands().drop(this.holder.getUniqueId(), this);
        this.mobs.forget(this);
    }
    // endregion
}
