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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class DeliverTaskTest {

    private final MissionItem crystal = item("Kristall", Planet.MOON);
    private final MissionItem ore = item("Erz", Planet.MARS);

    private static MissionItem item(String name, Planet planet) {
        MissionItem item = mock();
        when(item.name()).thenReturn(Component.text(name));
        when(item.planet()).thenReturn(Optional.ofNullable(planet));
        return item;
    }

    private static DeliverTask task(MissionStage.Reward... items) {
        return new DeliverTask(TestMessages.bundled(), List.of(items));
    }

    private Assignment assignment(int delivered) {
        MissionTask both = task(new MissionStage.Reward(this.crystal, 1), new MissionStage.Reward(this.ore, 1));
        Mission mission = new Mission(
                "both",
                "both",
                "",
                MissionType.MINING,
                Set.of(Leader.ORION),
                Requirement.NONE,
                both,
                true,
                List.of(TestMissions.stage(1, 16)),
                FieldWork.NONE,
                Failing.NEVER);
        return Assignment.of(new UUID(1, 2), mission, new MissionProgress(0, true, delivered, 0));
    }

    @Test
    void oneKindAfterTheOther() {
        Assignment start = assignment(0);
        assertEquals(Optional.of(this.crystal), start.item());
        assertEquals(8, start.mission().task().wanted(start));
        Assignment some = assignment(5);
        assertEquals(3, some.mission().task().wanted(some));
        Assignment second = assignment(8);
        assertEquals(Optional.of(this.ore), second.item());
        assertEquals(8, second.mission().task().wanted(second));
        assertEquals(
                "8\u00D7 Kristall, 8\u00D7 Erz bringen",
                PlainTextComponentSerializer.plainText()
                        .serialize(start.mission().task().goal(16)));
    }

    @Test
    void theLeaderComesFromTheItem() {
        assertEquals(Set.of(Leader.LUNA), leaders(this.crystal));
        assertEquals(Set.of(Leader.ARES), leaders(this.ore));
        assertEquals(Leader.stationed(), leaders(item("Eisen", null)));
        assertEquals(Leader.stationed(), leaders(this.crystal, this.ore));
    }

    private static Set<Leader> leaders(MissionItem... items) {
        MissionStage.Reward[] all = List.of(items).stream()
                .map(item -> new MissionStage.Reward(item, 1))
                .toArray(MissionStage.Reward[]::new);
        return task(all).defaultLeaders();
    }
}
