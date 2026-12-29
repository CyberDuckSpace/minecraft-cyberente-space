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
package de.datenente.cyberente.space.missions.probe;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.missions.site.SiteTask;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Bring back the data of a crashed probe; see {@link ProbeAction}. */
public final class ProbeTask implements SiteTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "recover_probe";

    private final Messages messages;
    private final MissionPlaces places;

    private final Planet planet;

    ProbeTask(Messages messages, MissionPlaces places, Planet planet) {
        this.messages = messages;
        this.places = places;
        this.planet = planet;
    }

    /** {@code "target"} is the planet it has crashed on, without one the moon. */
    public static TaskSettings.Factory factory(Messages messages, MissionPlaces places) {
        return settings -> {
            String target = settings.target() == null ? Planet.MOON.id() : settings.target();
            Planet planet = Arrays.stream(Planet.values())
                    .filter(known -> known.id().equals(target))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("\"target\" is no planet: " + target));
            return new ProbeTask(messages, places, planet);
        };
    }

    @Override
    public MissionType defaultType() {
        return MissionType.SALVAGE;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(this.planet == Planet.EARTH ? Leader.GAIA : Leader.LUNA);
    }

    @Override
    public Site site() {
        return Site.PROBE;
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("mission.goal.probe", amount);
    }

    /** Only the data of the probe the player looks for right now. */
    @Override
    public Optional<MissionItem> item(Assignment assignment) {
        return Optional.of(new ProbeData(this.messages, assignment.stepId()));
    }

    /** One probe after the other, each somewhere else. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.places.find(
                this.planet, here, MissionArea.WILDERNESS, assignment.distance(), assignment.stepSeed());
    }

    @Override
    public boolean isOpen() {
        return this.places.areKnown(this.planet);
    }
}
