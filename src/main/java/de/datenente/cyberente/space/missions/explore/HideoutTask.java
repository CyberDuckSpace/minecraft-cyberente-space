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
package de.datenente.cyberente.space.missions.explore;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.combat.DefeatTask;
import de.datenente.cyberente.space.missions.combat.Squad;
import de.datenente.cyberente.space.missions.combat.SquadTask;
import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Defeat enemies who camp near a base that the player has not found. Who has done it learns where the base is; see
 * {@link HideoutWork}.
 *
 * @param fight the same enemies with their own camp
 */
public record HideoutTask(ExploreGoals goals, MissionPlaces places, DefeatTask fight) implements SquadTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "hideout";

    public static TaskSettings.Factory factory(
            Messages messages, ExploreGoals goals, MissionPlaces places, DefeatTask.Weapons weapons) {
        TaskSettings.Factory fights = DefeatTask.factory(messages, places, weapons);
        return settings -> new HideoutTask(goals, places, (DefeatTask) fights.create(settings));
    }

    @Override
    public Squad squad() {
        return this.fight.squad();
    }

    @Override
    public MissionType defaultType() {
        return this.fight.defaultType();
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return this.fight.defaultLeaders();
    }

    @Override
    public Component goal(int amount) {
        return this.fight.goal(amount);
    }

    private String target() {
        return squad().planet().id();
    }

    Optional<OfficialBase> base(Assignment assignment, World here) {
        return this.goals.find(assignment.player(), target(), assignment.stageSeed(), here);
    }

    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return base(assignment, here)
                .map(base -> this.places.around(base.place(), MissionArea.HIDEOUT, assignment.stageSeed()));
    }

    @Override
    public List<Tool> tools(Assignment assignment) {
        return this.fight.tools(assignment);
    }

    @Override
    public boolean isOpen() {
        return this.fight.isOpen() && this.goals.isOpen(target());
    }

    @Override
    public boolean isPointlessFor(UUID player) {
        return this.goals.areFound(player, target());
    }
}
