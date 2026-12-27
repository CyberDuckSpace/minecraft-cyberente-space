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
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionTask;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;

/** Bring back the data of a crashed probe; see {@link ProbeSearch}. */
public final class ProbeTask implements MissionTask {

    /** In {@code missions.json}. */
    public static final String TYPE = "recover_probe";

    private final Messages messages;
    private final MissionPlaces places;

    public ProbeTask(Messages messages, MissionPlaces places) {
        this.messages = messages;
        this.places = places;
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
        return this.places.find(here, MissionArea.WILDERNESS, assignment.stepId());
    }

    @Override
    public boolean isOpen() {
        return this.places.areKnown();
    }
}
