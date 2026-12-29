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
package de.datenente.cyberente.space.moon.meteor;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.moon.laser.LaserPos;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * One falling meteoroid. Its display stays at the impact and only its transformation moves: no teleports, and all of
 * it runs on the region of the impact. The trail of particles is what Bedrock players see.
 */
final class MeteoroidFall implements Consumer<TaskHandle> {

    /** The laser starts to aim now, a bit after half of the way. */
    static final int SHOT_TICK = 45;

    /** The laser aims this long (see {@link MoonLasers#shoot}): it targets the place after that. */
    static final int AIM_TICKS = 6;

    /** The shadow on the ground, seen from above. */
    private static final Particle.DustOptions SHADOW = new Particle.DustOptions(Color.fromRGB(0x15101C), 2.5f);

    private static final int SHADOW_POINTS = 28;

    /** The shadow starts this much wider than the place where it hurts and closes in. */
    private static final double SHADOW_SPREAD = 0.8;

    private static final float VIEW_RANGE = 4f;
    private static final float LOUD = 5f;
    private static final float WARNING_VOLUME = 3f;

    /** The rock turns this far on its way down. */
    private static final float SPIN_DEGREES = 170f;

    // region Pitches: thunder when it appears, a rising hiss while it falls, a deep or a bright bang at the end
    private static final float APPEAR_PITCH = 1.6f;
    private static final float WARNING_PITCH = 0.5f;
    private static final float IMPACT_PITCH = 0.6f;
    private static final float BURST_PITCH = 1.3f;
    // endregion

    /** Clients need the display before they can move it. */
    private static final int START_TICK = 2;

    private static final int WARNING_PERIOD = 8;

    private final ImpactSite site;
    private final Impact kind;
    private final MeteorPower power;
    private final Location impact;
    private final FallPath path;
    private final BlockDisplay rock;
    private final TaskScheduler scheduler;
    private final MoonLasers lasers;
    private final @Nullable LaserPos laser;
    private int tick;

    /** @param laser the laser that will shoot it down, null if there is none */
    MeteoroidFall(
            ImpactSite site,
            Impact kind,
            MeteorPower power,
            FallPath path,
            TaskScheduler scheduler,
            MoonLasers lasers,
            @Nullable LaserPos laser) {
        this.site = site;
        this.kind = kind;
        this.power = power;
        this.impact = site.center();
        this.path = path;
        this.scheduler = scheduler;
        this.lasers = lasers;
        this.laser = laser;
        this.rock = this.impact.getWorld().spawn(this.impact, BlockDisplay.class, display -> {
            display.setBlock(Material.MAGMA_BLOCK.createBlockData());
            display.setTransformation(transformation(path.start(), 0f, power.size()));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(VIEW_RANGE);
            display.setPersistent(false);
        });
    }

    void start() {
        sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, LOUD, APPEAR_PITCH);
        this.scheduler.runOnTimer(this.rock, this, null, 1L, 1L);
    }

    @Override
    public void accept(TaskHandle task) {
        this.tick++;
        if (this.tick == START_TICK) fall();
        if (this.tick >= FallPath.TICKS + START_TICK) {
            task.cancel();
            this.rock.remove();
            hitGround();
            return;
        }
        trail();
        if (this.tick % WARNING_PERIOD == 0) warn();
        if (this.tick == SHOT_TICK && this.laser != null) defend(this.laser);
    }

    // region Falling
    private void fall() {
        this.rock.setInterpolationDelay(0);
        this.rock.setInterpolationDuration(FallPath.TICKS);
        this.rock.setTransformation(transformation(new Vector3f(), SPIN_DEGREES, this.power.size()));
    }

    /** The rock with its middle at this place. */
    private static Transformation transformation(Vector3f middle, float degrees, float size) {
        Quaternionf rotation = new Quaternionf().rotationXYZ(0, (float) Math.toRadians(degrees), 0);
        Vector3f corner = rotation.transform(new Vector3f(-size / 2)).add(middle);
        return new Transformation(corner, rotation, new Vector3f(size), new Quaternionf());
    }

    private Location place(int atTick) {
        Vector3f offset = this.path.at(atTick - START_TICK);
        return this.impact.clone().add(offset.x, offset.y, offset.z);
    }

    private void trail() {
        World world = this.impact.getWorld();
        Location place = place(this.tick);
        world.spawnParticle(Particle.FLAME, place, 8, 0.5, 0.5, 0.5, 0.02, null, true);
        world.spawnParticle(Particle.LARGE_SMOKE, place, 4, 0.4, 0.4, 0.4, 0.01, null, true);
    }

    /** Smoke and a shadow on the ground and a sound that rises: something will hit here. */
    private void warn() {
        this.impact.getWorld().spawnParticle(Particle.SMOKE, this.impact, 20, 1.5, 0.1, 1.5, 0.01, null, true);
        shadow();
        sound(Sound.ENTITY_BLAZE_SHOOT, WARNING_VOLUME, WARNING_PITCH + (float) this.tick / FallPath.TICKS);
    }

    /** A ring that closes in on the place where it hurts. */
    private void shadow() {
        double left = 1 - (double) this.tick / FallPath.TICKS;
        double radius = this.power.radius() * (1 + SHADOW_SPREAD * left);
        for (int point = 0; point < SHADOW_POINTS; point++) {
            double angle = 2 * Math.PI * point / SHADOW_POINTS;
            Location place = this.impact.clone().add(Math.cos(angle) * radius, 0.3, Math.sin(angle) * radius);
            this.impact.getWorld().spawnParticle(Particle.DUST, place, 1, 0, 0.1, 0, 0, SHADOW, true);
        }
    }

    private void sound(Sound sound, float volume, float pitch) {
        this.impact.getWorld().playSound(this.impact, sound, SoundCategory.WEATHER, volume, pitch);
    }
    // endregion

    // region End
    private void defend(LaserPos defender) {
        Location target = place(this.tick + AIM_TICKS);
        this.lasers.shoot(defender, target, () -> this.scheduler.runAt(this.impact, () -> burst(target)));
    }

    /** Shot down: it bursts in the air and nothing reaches the ground. Removing the rock ends the timer. */
    private void burst(Location place) {
        if (!this.rock.isValid()) return;
        this.rock.remove();
        World world = place.getWorld();
        world.spawnParticle(Particle.EXPLOSION, place, 12, 2, 2, 2, 0, null, true);
        world.spawnParticle(Particle.FIREWORK, place, 60, 0.5, 0.5, 0.5, 0.3, null, true);
        world.playSound(place, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.WEATHER, LOUD, BURST_PITCH);
    }

    private void hitGround() {
        World world = this.impact.getWorld();
        world.spawnParticle(Particle.EXPLOSION_EMITTER, this.impact, 2, 1, 0.5, 1, 0, null, true);
        world.spawnParticle(Particle.LAVA, this.impact, 40, 1.5, 0.5, 1.5, 0, null, true);
        sound(Sound.ENTITY_GENERIC_EXPLODE, LOUD, IMPACT_PITCH);
        hurt();
        if (this.kind == Impact.BLAST) return;
        // Checked again: something may have been built since it appeared, or the laser failed over a building
        if (this.site.isLoaded() && this.site.isNatural() && !this.site.isOccupied()) {
            this.site.impact(ThreadLocalRandom.current(), this.power.maxCrater());
        }
    }

    private void hurt() {
        DamageSource source = DamageSource.builder(DamageType.EXPLOSION)
                .withDamageLocation(this.impact)
                .build();
        for (LivingEntity entity : this.impact.getNearbyLivingEntities(this.power.radius())) {
            if (entity instanceof ArmorStand || isUnderRoof(entity)) continue;
            double distance = entity.getLocation().distance(this.impact);
            boolean isFighter = entity instanceof Player || entity instanceof Enemy;
            double damage = isFighter ? this.power.damage(distance) : this.power.damageToAnimals(distance);
            if (damage > 0) entity.damage(damage, source);
        }
    }

    /** Something solid above the head keeps everybody safe, also in a cave. */
    private static boolean isUnderRoof(LivingEntity entity) {
        Location feet = entity.getLocation();
        return feet.getWorld().getHighestBlockYAt(feet) >= feet.getY() + entity.getHeight();
    }
    // endregion
}
