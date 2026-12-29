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
package de.datenente.cyberente.space.missions.haul;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.HeavyKind;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.Way;
import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Fetch something too heavy to carry with the gravity laser and put it down somewhere else; see {@link HaulWork}. */
public final class HaulTask implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "haul";

    /**
     * What all of them need.
     *
     * @param enabled the switch of the laser
     */
    public record Services(Messages messages, MissionPlaces places, GravityLaser laser, BooleanSupplier enabled) {}

    private final Services services;
    private final HeavyKind kind;
    private final HaulPlace from;
    private final HaulPlace to;

    HaulTask(Services services, HeavyKind kind, HaulPlace from, HaulPlace to) {
        this.services = services;
        this.kind = kind;
        this.from = from;
        this.to = to;
    }

    public static TaskSettings.Factory factory(Services services) {
        return settings -> {
            HeavyKind kind = Optional.ofNullable(settings.target())
                    .flatMap(HeavyKind::byId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "\"target\" is neither container, engine nor satellite: " + settings.target()));
            return new HaulTask(
                    services, kind, HaulPlace.parse("from", settings.from()), HaulPlace.parse("to", settings.to()));
        };
    }

    HeavyKind kind() {
        return this.kind;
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
        Messages messages = this.services.messages();
        return messages.text(
                "mission.goal.haul-to",
                amount,
                messages.text(this.kind.nameKey()),
                messages.text(this.from.planet().nameKey()),
                messages.text(this.to.planet().nameKey()));
    }

    /** One after the other, each somewhere else. */
    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.from.find(
                this.services.places(), here, MissionArea.WILDERNESS, assignment.distance(), assignment.stepSeed());
    }

    /** Where it has to lie in the end, without a height: always near the station. */
    Optional<Location> goal(Assignment assignment, World here) {
        return this.to.find(this.services.places(), here, MissionArea.OUTSKIRTS, null, assignment.stepSeed() + "/goal");
    }

    /** Whether it can start there, see {@link MissionPlaces#mayUse}. On the region of the place. */
    boolean mayStart(Assignment assignment, Location start) {
        return this.services.places().mayUse(start, () -> place(assignment, start.getWorld()));
    }

    /** The same for where it ends. */
    boolean mayEnd(Assignment assignment, Location goal) {
        return this.services.places().mayUse(goal, () -> goal(assignment, goal.getWorld()));
    }

    @Override
    public Way delivery(Assignment assignment, World here) {
        return goal(assignment, here).map(place -> Way.to(place, null)).orElseGet(Way.OnSite::new);
    }

    @Override
    public List<Tool> tools(Assignment assignment) {
        return List.of(this.services.laser().asTool(assignment.stageId()));
    }

    @Override
    public boolean isOpen() {
        return this.services.enabled().getAsBoolean() && areThere(this.from.planet(), this.to.planet());
    }

    private boolean areThere(Planet... planets) {
        for (Planet planet : planets) {
            if (!this.services.places().areKnown(planet)) return false;
        }
        return true;
    }
}
