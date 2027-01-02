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
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Find a base or a town, and bring something along if the mission says so; see {@link ExploreWork}.
 *
 * @param target see {@link ExploreGoals}
 * @param items for each of them
 */
public record ExploreTask(Messages messages, ExploreGoals goals, String target, List<MissionStage.Reward> items)
        implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "explore";

    public static TaskSettings.Factory factory(Messages messages, ExploreGoals goals) {
        return settings -> {
            if (settings.target() == null) throw new IllegalArgumentException("the task needs a \"target\"");
            return new ExploreTask(messages, goals, settings.target(), settings.items());
        };
    }

    @Override
    public MissionType defaultType() {
        return MissionType.TRANSPORT;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(Leader.ORION);
    }

    @Override
    public Component goal(int amount) {
        Component goal = ExploreGoals.planet(this.target)
                .map(Planet::nameKey)
                .map(name -> this.messages.text("mission.goal.explore-planet", amount, this.messages.text(name)))
                .orElseGet(() -> this.messages.text(
                        "mission.goal.explore",
                        this.goals.single(this.target).map(OfficialBase::name).orElse(Component.text(this.target))));
        if (this.items.isEmpty()) return goal;
        List<Component> parts = this.items.stream()
                .map(kind -> this.messages.text(
                        "mission.reward.item", kind.amount(), kind.item().name()))
                .toList();
        return this.messages.text(
                "mission.goal.explore-with", goal, Component.join(JoinConfiguration.commas(true), parts));
    }

    Optional<OfficialBase> base(Assignment assignment, World here) {
        return this.goals.find(assignment.player(), this.target, assignment.stepSeed(), here);
    }

    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return base(assignment, here).map(OfficialBase::place);
    }

    @Override
    public boolean isOpen() {
        return this.goals.isOpen(this.target)
                && this.items.stream().allMatch(kind -> kind.item().isAvailable());
    }

    @Override
    public boolean isPointlessFor(UUID player) {
        return this.goals.areFound(player, this.target);
    }
}
