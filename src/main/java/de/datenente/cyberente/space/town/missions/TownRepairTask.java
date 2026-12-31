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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.town.TownLayout;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Repair what is broken in the town, one thing after the other; see {@link TownRepairWork}.
 *
 * @param material for each one
 */
record TownRepairTask(Messages messages, TownSpots spots, List<MissionStage.Reward> material) implements TownTask {

    /** In {@code missions.json}. */
    static final String TYPE = "town_repair";

    static TaskSettings.Factory factory(Messages messages, TownSpots spots) {
        return settings -> {
            if (settings.items().isEmpty()) throw new IllegalArgumentException("the task needs \"items\"");
            return new TownRepairTask(messages, spots, settings.items());
        };
    }

    @Override
    public MissionType defaultType() {
        return MissionType.SALVAGE;
    }

    @Override
    public Component goal(int amount) {
        List<Component> parts = this.material.stream()
                .map(kind -> this.messages.text(
                        "mission.reward.item", kind.amount(), kind.item().name()))
                .toList();
        return this.messages.text(
                "town.mission.repair.goal", amount, Component.join(JoinConfiguration.commas(true), parts));
    }

    /** In front of what is broken. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.spots
                .town(here)
                .flatMap(town -> TownSpots.next(
                                town,
                                TownLayout.Kind.REPAIR,
                                assignment.stageSeed(),
                                assignment.progress().delivered())
                        .flatMap(town::at));
    }

    @Override
    public boolean isOpen() {
        return this.spots.has(TownLayout.Kind.REPAIR, 1)
                && this.material.stream().allMatch(kind -> kind.item().isAvailable());
    }
}
