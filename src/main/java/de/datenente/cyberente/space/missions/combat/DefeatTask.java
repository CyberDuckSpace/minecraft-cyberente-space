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
package de.datenente.cyberente.space.missions.combat;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Defeat the enemies in their camp; see {@link DefeatWork}. */
public record DefeatTask(Messages messages, MissionPlaces places, Squad squad, Weapons weapons) implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "defeat";

    /** What it takes. */
    @FunctionalInterface
    public interface Weapons {

        /**
         * @param run see {@link de.datenente.cyberente.space.missions.gear.Gear}
         * @return nothing while there are none
         */
        List<Tool> lend(String run);
    }

    public static TaskSettings.Factory factory(Messages messages, MissionPlaces places, Weapons weapons) {
        return settings -> Arrays.stream(Squad.values())
                .filter(squad -> squad.name().toLowerCase(Locale.ROOT).equals(settings.target()))
                .findFirst()
                .map(squad -> new DefeatTask(messages, places, squad, weapons))
                .orElseThrow(() -> new IllegalArgumentException(
                        "\"target\" is neither pirates, bandits, guards nor poachers: " + settings.target()));
    }

    @Override
    public MissionType defaultType() {
        return MissionType.COMBAT;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(this.squad.leader());
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text(this.squad.goalKey(), amount);
    }

    /** All enemies of a stage are at the same place. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.places.find(
                this.squad.planet(), here, MissionArea.OUTSKIRTS, assignment.distance(), assignment.stageSeed());
    }

    @Override
    public List<Tool> tools(Assignment assignment) {
        return this.weapons.lend(assignment.stageId());
    }

    @Override
    public boolean isOpen() {
        return this.places.areDangerous(this.squad.planet());
    }
}
