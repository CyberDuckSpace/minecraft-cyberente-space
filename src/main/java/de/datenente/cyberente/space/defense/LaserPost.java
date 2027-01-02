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

import java.util.Collection;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A laser while it looks for a target. Only on its region.
 *
 * @param muzzle where the shots begin
 * @param body who shoots: a figure of the laser that nobody can hurt, so no player gets anything for it
 * @param owner null at the stations
 * @param range blocks
 * @param covers whether it may shoot at something at this place, besides the range
 */
public record LaserPost(
        Location muzzle, LivingEntity body, @Nullable UUID owner, double range, Predicate<Location> covers) {

    private static final int CHUNK = 16;

    public boolean isOfStation() {
        return this.owner == null;
    }

    public boolean reaches(Location place) {
        return place.getWorld().equals(this.muzzle.getWorld())
                && place.distanceSquared(this.muzzle) <= this.range * this.range
                && this.covers.test(place);
    }

    /** Everything around it. On Folia only as far as the region surely goes. */
    public <T extends Entity> Collection<T> around(Class<T> type) {
        double here = this.range;
        while (here > CHUNK && !Bukkit.isOwnedByCurrentRegion(this.muzzle, Math.ceilDiv((int) here, CHUNK) + 1)) {
            here -= CHUNK;
        }
        return this.muzzle.getNearbyEntitiesByType(type, here, entity -> reaches(entity.getLocation()));
    }
}
