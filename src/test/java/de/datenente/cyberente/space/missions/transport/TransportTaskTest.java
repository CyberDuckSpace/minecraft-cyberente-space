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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;

import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Failing;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionProgress;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Requirement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransportTaskTest {

    private final TransportTask task = new TransportTask(mock(), mock());

    private Assignment assignment(UUID player, int completed, int delivered) {
        Mission mission = new Mission(
                "freight",
                "freight",
                "",
                MissionType.TRANSPORT,
                Set.of(Leader.ORION),
                new Requirement(1, Map.of()),
                this.task,
                true,
                List.of(new MissionStage(1, 3, 0, 0, List.of())),
                FieldWork.NONE,
                Failing.NEVER);
        return Assignment.of(
                player, mission, new MissionProgress(completed, true, delivered, 0, 0, 0, false, 0, false));
    }

    /** The next parcel is fetched where the last one was handed in: nobody flies empty. */
    @Test
    void itGoesThereAndBack() {
        for (int stage = 0; stage < 10; stage++) {
            Assignment first = assignment(new UUID(1, 2), stage, 0);
            Assignment second = assignment(new UUID(1, 2), stage, 1);
            Leader sender = first.sender().orElseThrow();
            Set<Leader> receivers = this.task.receivers(first);
            assertNotEquals(Set.of(sender), receivers);
            assertEquals(receivers, Set.of(second.sender().orElseThrow()));
            assertEquals(Set.of(sender), this.task.receivers(second));
        }
    }

    @Test
    void aParcelIsForOnePlayerAndStep() {
        Object first = this.task.item(assignment(new UUID(1, 2), 0, 0));
        assertEquals(first, this.task.item(assignment(new UUID(1, 2), 0, 0)));
        assertNotEquals(first, this.task.item(assignment(new UUID(1, 2), 0, 1)));
        assertNotEquals(first, this.task.item(assignment(new UUID(1, 2), 1, 0)));
        assertNotEquals(first, this.task.item(assignment(new UUID(3, 4), 0, 0)));
        assertEquals(1, this.task.wanted(assignment(new UUID(1, 2), 0, 0)));
        assertNotEquals(Optional.empty(), first);
    }
}
