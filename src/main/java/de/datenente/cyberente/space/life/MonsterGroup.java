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

import de.datenente.cyberente.space.missions.Planet;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Who appears together. */
enum MonsterGroup {
    /** Raiders with a leader; the only ones that also come to the moon. */
    SQUAD(5, "life.found.squad") {
        @Override
        MonsterKind member(int index) {
            return index == 0 ? MonsterKind.RAIDER_LEADER : MonsterKind.RAIDER;
        }

        @Override
        Size size(LifeConfig.Monsters settings) {
            return new Size(settings.minSquad(), settings.maxSquad());
        }
    },
    PACK(3, "life.found.pack") {
        @Override
        MonsterKind member(int index) {
            return MonsterKind.DUST_RUNNER;
        }

        @Override
        Size size(LifeConfig.Monsters settings) {
            return new Size(3, 5);
        }
    },
    ROCK(2, "life.found.rock") {
        @Override
        MonsterKind member(int index) {
            return MonsterKind.BOULDER;
        }

        @Override
        Size size(LifeConfig.Monsters settings) {
            return new Size(1, 2);
        }
    };

    /** @param max only at night or far away from the station */
    record Size(int min, int max) {}

    private final int weight;
    private final String messageKey;

    /** @param weight how often it comes compared to the others */
    MonsterGroup(int weight, String messageKey) {
        this.weight = weight;
        this.messageKey = messageKey;
    }

    abstract MonsterKind member(int index);

    abstract Size size(LifeConfig.Monsters settings);

    /** What the player reads when they appear. */
    String messageKey() {
        return this.messageKey;
    }

    static MonsterGroup random(Planet planet, RandomGenerator random) {
        if (planet != Planet.MARS) return SQUAD;
        int all = 0;
        for (MonsterGroup group : values()) all += group.weight;
        int left = random.nextInt(all);
        for (MonsterGroup group : values()) {
            left -= group.weight;
            if (left < 0) return group;
        }
        throw new IllegalStateException("weights");
    }

    /**
     * @param room how many are allowed at most
     * @return empty if there is no room: half a squad would look like a mistake
     */
    List<MonsterKind> members(LifeConfig.Monsters settings, Danger danger, int room, RandomGenerator random) {
        Size size = size(settings);
        int most = Math.min(size.max(), size.min() + danger.extra());
        int count = random.nextInt(size.min(), most + 1);
        List<MonsterKind> members = new ArrayList<>();
        for (int index = 0; index < count && count <= room; index++) members.add(member(index));
        return members;
    }
}
