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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.Rockets;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.laser.LaserBeam;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/** The rockets of fighters and armoured cars. Those of the owner and the party fly on. */
final class RocketTargets implements TargetKind {

    private final Rockets rockets;
    private final TaskScheduler scheduler;
    private final Function<UUID, Optional<Party>> partyOf;

    RocketTargets(Rockets rockets, TaskScheduler scheduler, Function<UUID, Optional<Party>> partyOf) {
        this.rockets = rockets;
        this.scheduler = scheduler;
        this.partyOf = partyOf;
    }

    @Override
    public String id() {
        return "rockets";
    }

    @Override
    public String nameKey() {
        return "defense.target.rockets";
    }

    @Override
    public String hintKey() {
        return "defense.target.rockets.hint";
    }

    @Override
    public Material icon() {
        return Material.FIREWORK_ROCKET;
    }

    @Override
    public boolean isForStations(World world) {
        return MoonRules.isMoon(world);
    }

    @Override
    public boolean isUsual() {
        return true;
    }

    @Override
    public boolean isFast() {
        return true;
    }

    @Override
    public Optional<Target> find(LaserPost laser) {
        UUID owner = laser.owner();
        return this.rockets.flying().stream()
                .filter(rocket -> laser.reaches(rocket.place()))
                .filter(rocket -> owner == null || !PlayerTargets.isFriend(this.partyOf, owner, rocket.shooter()))
                .filter(rocket -> rocket.isInSight(laser.muzzle()))
                .min(Comparator.comparingDouble(rocket -> rocket.place().distanceSquared(laser.muzzle())))
                .map(rocket -> new Target() {
                    @Override
                    public Location place() {
                        return rocket.place();
                    }

                    @Override
                    public void shoot() {
                        Location end = rocket.place();
                        if (!end.getWorld().equals(laser.muzzle().getWorld()) || !rocket.stop()) return;
                        LaserBeam.show(laser.muzzle(), end, LaserBeam.MOON, RocketTargets.this.scheduler);
                    }
                });
    }
}
