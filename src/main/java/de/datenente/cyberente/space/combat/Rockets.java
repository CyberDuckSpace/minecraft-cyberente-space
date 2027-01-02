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
package de.datenente.cyberente.space.combat;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.vehicles.CarViewers;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** Lets players shoot rockets, with a {@link RocketItem} each. */
public final class Rockets {
    /** Why a rocket stays where it is, or {@link #STARTED}. */
    public enum Launch {
        STARTED,
        NO_AMMUNITION,
        /** No room, or another plugin forbids it. */
        BLOCKED
    }

    /** How far a rocket flies (blocks). */
    public static final double RANGE = Rocket.RANGE;

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final CarViewers viewers;
    private final boolean folia;
    private final HitRules hits;
    private final BooleanSupplier enabled;
    private final Set<Rocket> flying = ConcurrentHashMap.newKeySet();

    /** @param enabled asked again for every rocket in the air */
    public Rockets(
            Plugin plugin,
            TaskScheduler scheduler,
            CarViewers viewers,
            boolean folia,
            HitRules hits,
            BooleanSupplier enabled) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.viewers = viewers;
        this.folia = folia;
        this.hits = hits;
        this.enabled = enabled;
    }

    /** All rockets in the air. From any thread. */
    public Collection<FlyingRocket> flying() {
        return List.copyOf(this.flying);
    }

    public boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    /**
     * Only a rocket that really starts costs one from the inventory; in creative mode none. On the region of the shooter.
     *
     * @param muzzle where it leaves the ship; behind a wall it starts at the eyes of the shooter
     * @param target the place it flies to, and on from there
     * @param crew who sits with the shooter
     */
    public Launch launch(Player shooter, Location muzzle, Vector target, Collection<? extends Entity> crew) {
        boolean free = shooter.getGameMode() == GameMode.CREATIVE;
        if (!free && RocketItem.count(shooter) == 0) return Launch.NO_AMMUNITION;
        Location eye = shooter.getEyeLocation();
        if (!Rocket.canBeAt(eye) || !Rocket.canBeAt(muzzle)) return Launch.BLOCKED;
        Location start = Rocket.isFree(eye, muzzle.toVector()) ? muzzle.clone() : eye;
        Vector way = target.clone().subtract(start.toVector());
        if (way.lengthSquared() > 0) start.setDirection(way);
        if (!start(shooter, start, crew)) return Launch.BLOCKED;
        if (!free) RocketItem.takeOne(shooter);
        SoundGroup.WEAPONS.around(start, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 2f, 0.7f);
        return Launch.STARTED;
    }

    private boolean start(Player shooter, Location start, Collection<? extends Entity> crew) {
        RocketBody body = new RocketBody(this.plugin, this.viewers, this.folia, start);
        if (!body.isComplete()) {
            body.remove();
            return false;
        }
        Set<UUID> safe = crew.stream().map(Entity::getUniqueId).collect(Collectors.toUnmodifiableSet());
        Rocket rocket = new Rocket(this.hits, this.enabled, body, start, shooter.getUniqueId(), safe);
        this.flying.add(rocket);
        TaskHandle task = this.scheduler.runOnTimer(
                body.anchor(),
                step -> {
                    rocket.accept(step);
                    if (rocket.isOver()) this.flying.remove(rocket);
                },
                () -> {
                    this.flying.remove(rocket);
                    body.remove();
                },
                1L,
                1L);
        if (task != null) return true;
        this.flying.remove(rocket);
        body.remove();
        return false;
    }
}
