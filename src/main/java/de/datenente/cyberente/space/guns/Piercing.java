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

import de.datenente.cyberente.space.combat.RegionRay;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

/**
 * The way of a shot from target to target. It ends at a block, at whoever is not hurt, for example behind a shield, and at the
 * target behind the last one it can go through.
 *
 * @param end where the beam stops
 * @param hits how many were hurt
 */
record Piercing(Location end, int hits) {

    /**
     * @param more through how many targets it goes
     * @param cast looks for the first block or target that is none of these
     * @param hurts hits somebody and tells whether it hurt
     */
    static Piercing shoot(int more, Function<Set<Entity>, RegionRay> cast, Predicate<LivingEntity> hurts) {
        Set<Entity> passed = new HashSet<>();
        RegionRay ray = cast.apply(passed);
        while (ray.target() != null && hurts.test(ray.target())) {
            passed.add(ray.target());
            if (passed.size() > more) break;
            ray = cast.apply(passed);
        }
        return new Piercing(ray.end(), passed.size());
    }
}
