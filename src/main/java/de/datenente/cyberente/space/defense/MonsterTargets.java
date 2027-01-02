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

import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.guards.Intruders;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Mob;

/** Monsters that belong to nobody, the same as for the guards: no opponents of missions and none with a name. */
final class MonsterTargets extends CreatureTargets<Mob> {

    MonsterTargets(HitRules rules, LaserBolts bolts) {
        super(Mob.class, rules, bolts);
    }

    @Override
    public String id() {
        return "monsters";
    }

    @Override
    public String nameKey() {
        return "defense.target.monsters";
    }

    @Override
    public String hintKey() {
        return "defense.target.monsters.hint";
    }

    @Override
    public Material icon() {
        return Material.ZOMBIE_HEAD;
    }

    @Override
    public boolean isForStations(World world) {
        return true;
    }

    @Override
    public boolean isUsual() {
        return true;
    }

    /** The zones protect everybody but monsters, and only from those who do not belong there. */
    @Override
    boolean isTarget(LaserPost laser, Mob mob) {
        return Intruders.isIntruder(mob) && (laser.isOfStation() || rules().canHit(laser.body(), mob));
    }
}
