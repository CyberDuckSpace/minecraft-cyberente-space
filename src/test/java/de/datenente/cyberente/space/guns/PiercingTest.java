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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.combat.RegionRay;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.Test;

class PiercingTest {

    private static final int WALL = 99;

    private final List<LivingEntity> row =
            List.of(mock(Zombie.class), mock(Zombie.class), mock(Zombie.class), mock(Zombie.class));
    private final List<LivingEntity> hurt = new ArrayList<>();

    private static Location at(int x) {
        return new Location(null, x, 0, 0);
    }

    /** Behind the row is a wall. */
    private RegionRay cast(Set<Entity> passed) {
        for (int place = 0; place < this.row.size(); place++) {
            if (!passed.contains(this.row.get(place))) return new RegionRay(at(place), this.row.get(place));
        }
        return new RegionRay(at(WALL), null);
    }

    private Piercing shoot(int more) {
        return Piercing.shoot(more, this::cast, this.hurt::add);
    }

    @Test
    void withoutALevelItEndsAtTheFirst() {
        assertEquals(new Piercing(at(0), 1), shoot(0));
        assertEquals(this.row.subList(0, 1), this.hurt);
    }

    @Test
    void itGoesThroughAsManyAsItCan() {
        assertEquals(new Piercing(at(2), 3), shoot(2));
        assertEquals(this.row.subList(0, 3), this.hurt, "from the front to the back, each once");
    }

    @Test
    void behindTheLastOneTheWallStopsIt() {
        assertEquals(new Piercing(at(WALL), 4), shoot(9));
    }

    @Test
    void whoIsNotHurtStopsIt() {
        LivingEntity shield = this.row.get(1);
        assertEquals(
                new Piercing(at(1), 1),
                Piercing.shoot(2, this::cast, target -> !target.equals(shield) && this.hurt.add(target)));
        assertEquals(this.row.subList(0, 1), this.hurt);
    }

    @Test
    void nobodyIsThere() {
        assertEquals(
                new Piercing(at(WALL), 0), Piercing.shoot(2, passed -> new RegionRay(at(WALL), null), this.hurt::add));
    }
}
