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

/** Free somebody from a guarded camp and lead them to the station of the planet; see {@link CampRescue}. */
public final class CampTask implements MissionTask {

    /** In {@code missions.json}: prisoners on Mars. */
    public static final String PEOPLE = "rescue_people";

    /** In {@code missions.json}: rare animals on Verdania. */
    public static final String ANIMALS = "rescue_animals";

    private final Messages messages;
    private final MissionPlaces places;
    private final Planet planet;
    private final Leader leader;
    private final Way.Room home;
    private final String goalKey;

    private CampTask(
            Messages messages, MissionPlaces places, Planet planet, Leader leader, Way.Room home, String goalKey) {
        this.messages = messages;
        this.places = places;
        this.planet = planet;
        this.leader = leader;
        this.home = home;
        this.goalKey = goalKey;
    }

    public static CampTask people(Messages messages, MissionPlaces places) {
        return new CampTask(
                messages, places, Planet.MARS, Leader.ARES, Way.Room.MARS_STATION, "mission.goal.prisoners");
    }

    public static CampTask animals(Messages messages, MissionPlaces places) {
        return new CampTask(
                messages,
                places,
                Planet.VERDANIA,
                Leader.SILVA,
                Way.Room.VERDANIA_STATION,
                "mission.goal.rare-animals");
    }

    @Override
    public MissionType defaultType() {
        return MissionType.RESCUE;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(this.leader);
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text(this.goalKey, amount);
    }

    /** All of a stage are in the same camp. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.places.find(
                this.planet, here, MissionArea.OUTSKIRTS, assignment.distance(), assignment.stageSeed());
    }

    @Override
    public Way delivery(Assignment assignment, World here) {
        return this.places
                .station(this.planet, here)
                .map(station -> Way.to(station, this.home))
                .orElseGet(Way.OnSite::new);
    }

    @Override
    public boolean isOpen() {
        return this.places.areKnown(this.planet);
    }
}
