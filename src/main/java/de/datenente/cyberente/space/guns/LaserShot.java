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

import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.RegionRay;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.tools.HandTool;
import de.datenente.cyberente.space.upgrades.GunPower;
import java.util.function.BiPredicate;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.util.Vector;

/**
 * One shot of a {@link Gun}: it goes at once to the first block or target, or through some of them. Anybody can shoot, with or without
 * the item; whoever lets them has to wait in between, usually {@link #COOLDOWN_TICKS}. Blocks stay as they are.
 */
public final class LaserShot {

    public static final int COOLDOWN_TICKS = GunPower.USUAL.pause();

    /** Blocks from the eyes. */
    public static final double RANGE = GunPower.USUAL.range();

    /** It hits this far beside the line. */
    private static final double SIZE = 0.15;

    /** Who may be hit by whom; asked on the region of the shooter. */
    private final BiPredicate<LivingEntity, Entity> canHit;

    private final HitRules rules;

    private final LaserBolts bolts;

    private final GunStyle style;

    public LaserShot(HitRules rules, LaserBolts bolts, GunStyle style) {
        this(rules, rules::canHit, bolts, style);
    }

    /** @param canHit instead of what the rules say about it; everybody else is in nobody's way */
    public LaserShot(HitRules rules, BiPredicate<LivingEntity, Entity> canHit, LaserBolts bolts, GunStyle style) {
        this.rules = rules;
        this.canHit = canHit;
        this.bolts = bolts;
        this.style = style;
    }

    /** From the eyes to the middle of somebody. */
    public static Location aim(Location eye, LivingEntity target) {
        Location middle = target.getLocation().add(0, target.getHeight() / 2, 0);
        return eye.clone().setDirection(middle.subtract(eye).toVector());
    }

    /** Whether nothing solid is between these eyes and somebody in range. On the region of both. */
    public static boolean isClear(Location eye, LivingEntity target) {
        return isClear(eye, target, RANGE);
    }

    /** The same for what shoots further. */
    public static boolean isClear(Location eye, LivingEntity target, double range) {
        Vector way = aim(eye, target).getDirection();
        return target.equals(
                RegionRay.cast(eye, way, range, SIZE, target::equals).target());
    }

    /** Monsters, players and wild animals. Villagers, figures and tamed animals are in nobody's way. */
    static boolean isTarget(Entity entity) {
        if (entity instanceof Tameable pet && pet.isTamed()) return false;
        return entity instanceof Player || entity instanceof Mob && !(entity instanceof AbstractVillager);
    }

    /** Another plugin or the world can be against it. */
    private boolean hurts(LivingEntity shooter, LivingEntity target, GunPower power) {
        double before = target.getHealth() + target.getAbsorptionAmount();
        if (power.isRapid()) hurtsAgain(shooter, target, power.damage());
        else this.rules.hurtByLaser(shooter, target, power.damage());
        return target.isDead() || target.getHealth() + target.getAbsorptionAmount() < before;
    }

    /**
     * Also who was just hit, but for other attacks nothing changes: they neither hit more often nor are they kept away. And it
     * pushes nobody, or many shots would carry a target away.
     */
    private void hurtsAgain(LivingEntity shooter, LivingEntity target, double damage) {
        int safeTicks = target.getNoDamageTicks();
        double lastDamage = target.getLastDamage();
        Vector motion = target.getVelocity();
        target.setNoDamageTicks(0);
        this.rules.hurtByLaser(shooter, target, damage);
        target.setNoDamageTicks(safeTicks);
        target.setLastDamage(lastDamage);
        if (!target.isDead()) target.setVelocity(motion);
    }

    /** The same with the usual strength. */
    public boolean fire(LivingEntity shooter, Location aim) {
        return fire(shooter, aim, GunPower.USUAL);
    }

    /**
     * On the region of the shooter.
     *
     * @param aim from the eyes to where they shoot
     * @param power how strong it is; the pause is up to the caller
     * @return whether somebody was hurt
     */
    public boolean fire(LivingEntity shooter, Location aim, GunPower power) {
        Piercing way = Piercing.shoot(
                power.pierce(),
                passed -> RegionRay.cast(
                        aim,
                        aim.getDirection(),
                        power.range(),
                        SIZE,
                        entity -> isTarget(entity) && !passed.contains(entity) && this.canHit.test(shooter, entity)),
                target -> hurts(shooter, target, power));
        this.style.show(HandTool.muzzle(aim).toLocation(aim.getWorld()), way.end(), this.bolts);
        aim.getWorld().spawnParticle(Particle.CRIT, way.end(), 6, 0.1, 0.1, 0.1, 0.15);
        if (way.hits() == 0) return false;
        if (shooter instanceof Player player) {
            SoundGroup.WEAPONS.play(
                    player, player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, SoundCategory.PLAYERS, 0.4f, 1.6f);
        }
        return true;
    }
}
