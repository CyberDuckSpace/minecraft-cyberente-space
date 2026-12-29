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
package de.datenente.cyberente.space.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.missions.Planet;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MonsterGroupTest {

    private static final LifeConfig.Monsters SETTINGS = new LifeConfig.Monsters(25, 48, 400, 8, 40, 3, 5, 100);
    private static final Danger WORST = new Danger(true, true);
    private static final Danger BEST = new Danger(false, false);

    @Test
    void aSquadHasOneLeader() {
        Random random = new Random(1);
        for (int round = 0; round < 50; round++) {
            List<MonsterKind> squad = MonsterGroup.SQUAD.members(SETTINGS, WORST, 8, random);
            assertTrue(squad.size() >= 3 && squad.size() <= 5, squad.toString());
            assertEquals(
                    1,
                    squad.stream()
                            .filter(kind -> kind == MonsterKind.RAIDER_LEADER)
                            .count());
            assertEquals(
                    3, MonsterGroup.SQUAD.members(SETTINGS, BEST, 8, random).size(), "by day near the station");
        }
    }

    @Test
    void withoutRoomNobodyComes() {
        assertEquals(List.of(), MonsterGroup.SQUAD.members(SETTINGS, BEST, 2, new Random(1)));
        assertEquals(List.of(), MonsterGroup.ROCK.members(SETTINGS, BEST, -3, new Random(1)));
    }

    @Test
    void onlyRaidersComeToTheMoon() {
        Set<MonsterGroup> mars = EnumSet.noneOf(MonsterGroup.class);
        Random random = new Random(1);
        for (int round = 0; round < 200; round++) {
            assertEquals(MonsterGroup.SQUAD, MonsterGroup.random(Planet.MOON, random));
            mars.add(MonsterGroup.random(Planet.MARS, random));
        }
        assertEquals(EnumSet.allOf(MonsterGroup.class), mars);
    }

    @Test
    void nightAndDistanceMakeItWorse() {
        assertEquals(20, BEST.chance(20), 1e-9);
        assertEquals(30, new Danger(true, false).chance(20), 1e-9);
        assertEquals(40, WORST.chance(20), 1e-9);
        assertEquals(100, WORST.chance(90), 1e-9);
        assertTrue(Danger.isNight(18_000));
        assertTrue(!Danger.isNight(6_000) && !Danger.isNight(23_500));
    }
}
