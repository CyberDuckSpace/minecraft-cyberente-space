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
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.Way;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Free prisoners from a guarded camp on Mars and lead them to the station; see {@link PrisonerRescue}. */
public final class PrisonerTask implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "rescue_people";

    private final Messages messages;
    private final MissionPlaces places;

    public PrisonerTask(Messages messages, MissionPlaces places) {
        this.messages = messages;
        this.places = places;
    }

    @Override
    public MissionType defaultType() {
        return MissionType.RESCUE;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(Leader.ARES);
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("mission.goal.prisoners", amount);
    }

    /** All prisoners of a stage are in the same camp. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.places.find(
                Planet.MARS, here, MissionArea.OUTSKIRTS, assignment.distance(), assignment.stageSeed());
    }

    @Override
    public Way delivery(Assignment assignment, World here) {
        return this.places
                .station(Planet.MARS, here)
                .map(station -> Way.to(station, Way.Room.MARS_STATION))
                .orElseGet(Way.OnSite::new);
    }

    @Override
    public boolean isOpen() {
        return this.places.areKnown(Planet.MARS);
    }
}
