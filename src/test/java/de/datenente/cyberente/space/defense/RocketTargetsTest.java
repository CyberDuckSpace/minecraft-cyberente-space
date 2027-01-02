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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.FlyingRocket;
import de.datenente.cyberente.space.combat.Rockets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class RocketTargetsTest {

    private final World world = mock(World.class);
    private final Rockets rockets = mock(Rockets.class);
    private final UUID owner = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();
    private final Party party = mock(Party.class);
    private final RocketTargets targets = new RocketTargets(
            this.rockets,
            mock(TaskScheduler.class),
            player -> player.equals(this.owner) ? Optional.of(this.party) : Optional.empty());

    private FlyingRocket rocket(double x, UUID shooter, boolean isInSight) {
        FlyingRocket rocket = mock(FlyingRocket.class);
        when(rocket.place()).thenReturn(new Location(this.world, x, 70, 0));
        when(rocket.shooter()).thenReturn(shooter);
        when(rocket.isInSight(any())).thenReturn(isInSight);
        return rocket;
    }

    private LaserPost laser(@Nullable UUID of) {
        return new LaserPost(new Location(this.world, 0, 70, 0), mock(LivingEntity.class), of, 32, place -> true);
    }

    private Optional<Double> found(LaserPost laser) {
        return this.targets.find(laser).map(target -> target.place().getX());
    }

    @Test
    void theClosestInSightAndInRange() {
        List<FlyingRocket> all = List.of(
                rocket(5, UUID.randomUUID(), false),
                rocket(20, UUID.randomUUID(), true),
                rocket(10, UUID.randomUUID(), true),
                rocket(40, UUID.randomUUID(), true));
        when(this.rockets.flying()).thenReturn(all);
        assertEquals(Optional.of(10.0), found(laser(null)));
        this.targets.find(laser(null)).orElseThrow().shoot();
        verify(all.get(2)).stop();
        verify(all.get(1), never()).stop();
    }

    @Test
    void thoseOfTheOwnerAndTheirPartyFlyOn() {
        when(this.party.contains(this.friend)).thenReturn(true);
        List<FlyingRocket> own = List.of(rocket(5, this.owner, true), rocket(10, this.friend, true));
        when(this.rockets.flying()).thenReturn(own);
        assertEquals(Optional.empty(), found(laser(this.owner)));
        assertEquals(Optional.of(5.0), found(laser(null)), "a station stops all of them");
    }
}
