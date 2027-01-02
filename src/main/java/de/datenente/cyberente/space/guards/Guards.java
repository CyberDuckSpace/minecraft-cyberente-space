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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.guards.GuardRoster.Duty;
import de.datenente.cyberente.space.guns.GunStyle;
import de.datenente.cyberente.space.guns.LaserShot;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.StationZone.Station;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Mob;
import org.jspecify.annotations.Nullable;

/** All guards that are out at the moment. */
public final class Guards {

    /**
     * What they need.
     *
     * @param stations the station a block belongs to, empty outside of all zones; from any thread
     * @param isWatched whether a player is close enough to a place; asked on its region
     * @param look gives one the model of the resource pack
     */
    public record Services(
            TaskScheduler scheduler,
            Messages messages,
            HitRules rules,
            LaserBolts bolts,
            Function<Block, Optional<Station>> stations,
            Predicate<Location> isWatched,
            BooleanSupplier enabled,
            Consumer<IronGolem> look) {}

    private final Services services;
    private final GuardFigure look;
    private final GuardPosts posts;
    private final LaserShot shot;
    private final GuardRoster roster = new GuardRoster();

    /** By figure. */
    private final Map<UUID, Guard> guards = new ConcurrentHashMap<>();

    public Guards(Services services) {
        this.services = services;
        this.look = new GuardFigure(services.messages());
        this.posts = new GuardPosts(this::isProtected);
        this.shot = new LaserShot(
                services.rules(), (guard, entity) -> isThreat(entity), services.bolts(), GunStyle.LASER_GUN);
    }

    boolean isEnabled() {
        return this.services.enabled().getAsBoolean();
    }

    boolean isWatched(Location place) {
        return this.services.isWatched().test(place);
    }

    /** From any thread. */
    boolean isProtected(Block block) {
        return this.services.stations().apply(block).isPresent();
    }

    /** From any thread. */
    boolean isGuard(@Nullable Entity entity) {
        return entity != null && this.guards.containsKey(entity.getUniqueId());
    }

    /** A monster in a zone; what belongs to another region is out of reach. */
    boolean isThreat(Entity entity) {
        return Bukkit.isOwnedByCurrentRegion(entity)
                && entity.isValid()
                && Intruders.isIntruder(entity)
                && isProtected(entity.getLocation().getBlock());
    }

    // region Coming and going
    /**
     * Lets a guard come for a monster, if one is needed and finds a place. On its region.
     *
     * @return whether one comes
     */
    public boolean send(Mob monster) {
        if (!isEnabled() || !isThreat(monster)) return false;
        Station station =
                this.services.stations().apply(monster.getLocation().getBlock()).orElse(null);
        if (station == null || !this.roster.isNeeded(station, monster.getUniqueId())) return false;
        Location post = this.posts.near(monster);
        if (post == null) return false;
        Duty duty = this.roster.send(station, monster.getUniqueId()).orElse(null);
        return duty != null && start(post, duty, monster);
    }

    private boolean start(Location post, Duty duty, Mob monster) {
        IronGolem figure = this.look.spawn(
                Guard.start(post),
                fresh -> this.guards.put(fresh.getUniqueId(), new Guard(this, fresh, post, duty, monster)));
        Guard guard = this.guards.get(figure.getUniqueId());
        // Another plugin does not want it
        if (guard == null || !figure.isValid()) {
            forget(figure);
            this.roster.dismiss(duty);
            return false;
        }
        this.services.look().accept(figure);
        guard.sound(Sound.ENTITY_WARDEN_EMERGE);
        this.services.scheduler().runOnTimer(figure, task -> guard.step(), null, Guard.STEP_TICKS, Guard.STEP_TICKS);
        return true;
    }

    /** Its figure is no longer in the world. */
    void forget(Entity figure) {
        Guard guard = this.guards.remove(figure.getUniqueId());
        if (guard != null) this.roster.dismiss(guard.duty());
    }

    /** One that nobody knows: its chunk was gone for a while. */
    void removeStray(Entity entity) {
        if (!GuardFigure.isMarked(entity) || isGuard(entity)) return;
        // Not while it is being added
        this.services.scheduler().runOn(entity, entity::remove, null);
    }

    /** The switch is off. */
    void removeAll() {
        for (Guard guard : this.guards.values()) {
            this.services.scheduler().runOn(guard.figure(), guard.figure()::remove, null);
        }
    }

    /** The server stops. On Folia they are gone with it, as they are never saved. */
    void close() {
        for (Guard guard : this.guards.values()) {
            if (Bukkit.isOwnedByCurrentRegion(guard.figure())) guard.figure().remove();
        }
        this.guards.clear();
    }
    // endregion

    // region Working
    /** The closest monster it sees and nobody else has; from now on it is its own. */
    @Nullable Mob nextFor(Guard guard) {
        Location eye = guard.figure().getEyeLocation();
        return guard.figure().getNearbyEntities(LaserShot.RANGE, LaserShot.RANGE, LaserShot.RANGE).stream()
                .filter(this::isThreat)
                .map(Mob.class::cast)
                .sorted(Comparator.comparingDouble(mob -> mob.getLocation().distanceSquared(eye)))
                .filter(mob -> LaserShot.isClear(eye, mob))
                .filter(mob -> this.roster.take(guard.duty(), mob.getUniqueId()))
                .findFirst()
                .orElse(null);
    }

    void rest(Duty duty) {
        this.roster.rest(duty);
    }

    void shoot(IronGolem figure, Location aim) {
        this.shot.fire(figure, aim);
    }
    // endregion
}
