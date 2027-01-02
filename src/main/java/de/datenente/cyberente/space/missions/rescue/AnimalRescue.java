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
package de.datenente.cyberente.space.missions.rescue;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.life.VerdaniaAnimal;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.combat.Squad;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.sounds.SoundGroup;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * The rare animals on Verdania that poachers have caught. They are made for the mission: those of players and those that live there
 * have nothing to do with it.
 */
public final class AnimalRescue extends CampRescue {

    private static final int POACHERS = 3;

    private final Messages messages;

    public AnimalRescue(Services services) {
        super(
                services,
                SpaceKeys.of("rescue_animal"),
                new Camp(Planet.VERDANIA, PlanetStation.VERDANIA_RADIUS, Site.POACHER_CAMP, Squad.POACHERS, POACHERS),
                new Texts(
                        "mission.animal.found",
                        "mission.animal.guarded",
                        "mission.animal.free",
                        "mission.animal.foreign"));
        this.messages = services.messages();
    }

    @Override
    Mob spawn(Location place, Assignment assignment) {
        Animals animal = kind(assignment.stageSeed()).spawn(place, this.messages);
        animal.setPersistent(false);
        animal.setAdult();
        animal.setGlowing(true);
        animal.setCustomNameVisible(true);
        calm(animal);
        return animal;
    }

    /** All of a stage are of one kind: the last ones there are. */
    static VerdaniaAnimal kind(String seed) {
        VerdaniaAnimal[] kinds = VerdaniaAnimal.values();
        return kinds[Math.floorMod(seed.hashCode(), kinds.length)];
    }

    @Override
    void thank(Player player) {
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.NEUTRAL, 1f, 1.2f);
    }
}
