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
package de.datenente.cyberente.space.missions.transport;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;

/** Fetch a parcel at the leader of one planet and bring it to the one of the other. The next one goes back. */
public final class TransportTask implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "transport";

    private final Messages messages;
    private final MissionPlaces places;

    public TransportTask(Messages messages, MissionPlaces places) {
        this.messages = messages;
        this.places = places;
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
        return this.messages.text("mission.goal.transport", amount);
    }

    /** The stage decides where the first one starts. */
    private static boolean startsOnMoon(Assignment assignment) {
        int start = assignment.stageSeed().hashCode() & 1;
        return (start + assignment.progress().delivered()) % 2 == 0;
    }

    @Override
    public Optional<Leader> sender(Assignment assignment) {
        return Optional.of(startsOnMoon(assignment) ? Leader.LUNA : Leader.ARES);
    }

    private static Leader receiver(Assignment assignment) {
        return startsOnMoon(assignment) ? Leader.ARES : Leader.LUNA;
    }

    @Override
    public Set<Leader> receivers(Assignment assignment) {
        return Set.of(receiver(assignment));
    }

    /** Only the parcel of the step. */
    @Override
    public Optional<MissionItem> item(Assignment assignment) {
        return Optional.of(new Parcel(this.messages, receiver(assignment), assignment.stepId()));
    }

    /** One parcel after the other. */
    @Override
    public int wanted(Assignment assignment) {
        return 1;
    }

    /** Both stations have to be there. */
    @Override
    public boolean isOpen() {
        return this.places.areKnown(Planet.MOON) && this.places.areKnown(Planet.MARS);
    }
}
