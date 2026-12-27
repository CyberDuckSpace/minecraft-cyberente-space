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
package de.datenente.cyberente.space.missions;

import java.util.List;
import org.bukkit.Material;

/** The stages of the crystal mission; the last one can be repeated. */
public enum MissionStage {
    FIRST(8, 10, 50, List.of(new Reward(Material.IRON_INGOT, 8), new Reward(Material.DIAMOND, 2))),
    SECOND(16, 25, 120, List.of(new Reward(Material.IRON_INGOT, 16), new Reward(Material.DIAMOND, 4))),
    THIRD(32, 60, 300, List.of(new Reward(Material.GOLD_INGOT, 16), new Reward(Material.DIAMOND, 8)));

    /** Items of a reward. */
    record Reward(Material material, int amount) {}

    private final int goal;
    private final int points;
    private final int experience;
    private final List<Reward> rewards;

    MissionStage(int goal, int points, int experience, List<Reward> rewards) {
        this.goal = goal;
        this.points = points;
        this.experience = experience;
        this.rewards = rewards;
    }

    /** The stage after this many finished missions. */
    static MissionStage after(int completed) {
        return values()[Math.min(completed, values().length - 1)];
    }

    int number() {
        return ordinal() + 1;
    }

    /** Crystals to deliver. */
    int goal() {
        return this.goal;
    }

    int points() {
        return this.points;
    }

    int experience() {
        return this.experience;
    }

    List<Reward> rewards() {
        return this.rewards;
    }
}
