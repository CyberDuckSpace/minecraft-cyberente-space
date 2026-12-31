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
package de.datenente.cyberente.space.missions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Missions for the tests. */
public final class TestMissions {

    private TestMissions() {}

    /** Can be done, and is counted where it is done. */
    public static MissionTask task() {
        MissionTask task = mock();
        when(task.isOpen()).thenReturn(true);
        when(task.item(any())).thenReturn(Optional.empty());
        when(task.wanted(any()))
                .thenAnswer(call -> call.getArgument(0, Assignment.class).missing());
        when(task.sender(any())).thenReturn(Optional.empty());
        when(task.receivers(any())).thenReturn(Set.of());
        when(task.place(any(), any())).thenReturn(Optional.empty());
        when(task.delivery(any(), any())).thenReturn(new Way.OnSite());
        return task;
    }

    public static MissionStage stage(int number, int goal) {
        return new MissionStage(number, goal, 10 * number, 0, List.of());
    }

    /** Of Luna, with one stage of two that repeats. */
    public static Mission mission(String id, MissionType type, Requirement requirement) {
        return new Mission(
                id,
                id,
                "",
                type,
                Set.of(Leader.LUNA),
                requirement,
                task(),
                true,
                List.of(stage(1, 2)),
                FieldWork.NONE,
                Failing.NEVER);
    }

    /** An accepted stage with this many to do. */
    public static Assignment assignment(UUID player, MissionTask task, int goal, int delivered) {
        Mission mission = new Mission(
                "test",
                "test",
                "",
                MissionType.TRANSPORT,
                Set.of(Leader.LUNA),
                Requirement.NONE,
                task,
                true,
                List.of(stage(1, goal)),
                FieldWork.NONE,
                Failing.NEVER);
        return Assignment.of(player, mission, new MissionProgress(0, true, delivered, 0));
    }

    public static Requirement needs(int level, Map<String, Integer> missions) {
        return new Requirement(level, missions);
    }

    /** This many finished stages and nothing accepted. */
    public static MissionProgress finished(int times) {
        return new MissionProgress(times, false, 0, 0);
    }
}
