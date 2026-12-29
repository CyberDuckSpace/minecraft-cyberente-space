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
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/** Lead moon cows into the station while meteoroids fall; see {@link CowRescue}. */
public final class RescueTask implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "rescue_cows";

    /** In the shop. */
    private static final String WHEAT = "wheat";

    private final Messages messages;
    private final MissionPlaces places;
    private final BooleanSupplier cows;

    /** @param cows whether there are moon cows at the moment */
    public RescueTask(Messages messages, MissionPlaces places, BooleanSupplier cows) {
        this.messages = messages;
        this.places = places;
        this.cows = cows;
    }

    @Override
    public MissionType defaultType() {
        return MissionType.RESCUE;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(Leader.LUNA);
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("mission.goal.rescue", amount);
    }

    /** All cows of a stage stand at the same place. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.places.find(
                Planet.MOON, here, MissionArea.GARAGE_SIDE, assignment.distance(), assignment.stageSeed());
    }

    /** The gate of the garage is open; every other room will do as well. */
    @Override
    public Way delivery(Assignment assignment, World here) {
        return this.places
                .garage(here)
                .map(garage -> Way.to(garage, Way.Room.GARAGE))
                .orElseGet(Way.OnSite::new);
    }

    /** Cows follow wheat. */
    @Override
    public List<Tool> tools(Assignment assignment) {
        return List.of(new Tool(
                WHEAT,
                Component.translatable(Material.WHEAT.translationKey()),
                item -> item.getType() == Material.WHEAT,
                () -> Gear.create(
                        Material.WHEAT,
                        assignment.stageId(),
                        null,
                        this.messages.lines("mission.gear.wheat.lore"),
                        null)));
    }

    @Override
    public boolean isOpen() {
        return this.cows.getAsBoolean() && this.places.areKnown(Planet.MOON);
    }
}
