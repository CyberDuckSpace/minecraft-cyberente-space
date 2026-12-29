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
package de.datenente.cyberente.space.missions.site;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.World;

/** Bring material to broken things and repair them, one after the other; see {@link RepairAction}. */
public final class RepairTask implements SiteTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "repair";

    /** What can be broken. */
    public enum Target {
        RADIO_MAST(Planet.MOON, Site.RADIO_MAST, "mission.goal.repair-mast", Leader.LUNA),
        ROVER(Planet.MARS, Site.ROVER, "mission.goal.repair-rover", Leader.ARES),
        WEATHER_MAST(Planet.EARTH, Site.RADIO_MAST, "mission.goal.repair-weather", Leader.GAIA),
        /** What a side base needs is put into a box in front of it. */
        MOON_BASE(Planet.MOON, Site.SUPPLY_BOX, "mission.goal.supply-moon", Leader.LUNA),
        MARS_BASE(Planet.MARS, Site.SUPPLY_BOX, "mission.goal.supply-mars", Leader.ARES);

        private final Planet planet;
        private final Site site;
        private final String goalKey;
        private final Leader leader;

        Target(Planet planet, Site site, String goalKey, Leader leader) {
            this.planet = planet;
            this.site = site;
            this.goalKey = goalKey;
            this.leader = leader;
        }

        private boolean isAtSideBase() {
            return this.site == Site.SUPPLY_BOX;
        }
    }

    private final Messages messages;
    private final MissionPlaces places;
    private final Target target;
    private final List<MissionStage.Reward> material;

    /** @param material for each one */
    public RepairTask(Messages messages, MissionPlaces places, Target target, List<MissionStage.Reward> material) {
        this.messages = messages;
        this.places = places;
        this.target = target;
        this.material = List.copyOf(material);
    }

    public static TaskSettings.Factory factory(Messages messages, MissionPlaces places) {
        return settings -> {
            Target target = Arrays.stream(Target.values())
                    .filter(known -> known.name().toLowerCase(Locale.ROOT).equals(settings.target()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "\"target\" is none of " + names() + ": " + settings.target()));
            if (settings.items().isEmpty()) throw new IllegalArgumentException("the task needs \"items\"");
            return new RepairTask(messages, places, target, settings.items());
        };
    }

    private static String names() {
        return Arrays.stream(Target.values())
                .map(target -> target.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
    }

    List<MissionStage.Reward> material() {
        return this.material;
    }

    @Override
    public MissionType defaultType() {
        return MissionType.SALVAGE;
    }

    @Override
    public Set<Leader> defaultLeaders() {
        return Set.of(this.target.leader);
    }

    @Override
    public Site site() {
        return this.target.site;
    }

    @Override
    public Component goal(int amount) {
        List<Component> parts = this.material.stream()
                .map(kind -> this.messages.text(
                        "mission.reward.item", kind.amount(), kind.item().name()))
                .toList();
        return this.messages.text(this.target.goalKey, amount, Component.join(JoinConfiguration.commas(true), parts));
    }

    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        if (this.target.isAtSideBase()) {
            return this.places.besideSideBase(this.target.planet, here, assignment.stepSeed());
        }
        return this.places.find(
                this.target.planet, here, MissionArea.WILDERNESS, assignment.distance(), assignment.stepSeed());
    }

    @Override
    public boolean isOpen() {
        boolean isReachable = this.target.isAtSideBase()
                ? this.places.areSideBasesKnown(this.target.planet)
                : this.places.areKnown(this.target.planet);
        return isReachable
                && this.material.stream().allMatch(kind -> kind.item().isAvailable());
    }
}
