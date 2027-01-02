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

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.combat.Squad;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.sounds.SoundGroup;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/** The prisoners on Mars, held by the guards. */
public final class PrisonerRescue extends CampRescue {

    private static final int GUARDS = 3;

    private final PrisonerFigure figure;

    public PrisonerRescue(Services services) {
        super(
                services,
                SpaceKeys.of("rescue_prisoner"),
                new Camp(Planet.MARS, LandingPads.MARS_STATION_RADIUS, Site.PRISON, Squad.GUARDS, GUARDS),
                new Texts(
                        "mission.prisoner.found",
                        "mission.prisoner.guarded",
                        "mission.prisoner.free",
                        "mission.prisoner.foreign"));
        this.figure = new PrisonerFigure(services.messages());
    }

    @Override
    Mob spawn(Location place, Assignment assignment) {
        return this.figure.spawn(place);
    }

    @Override
    void thank(Player player) {
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.ENTITY_VILLAGER_CELEBRATE, SoundCategory.NEUTRAL, 1f, 1f);
    }
}
