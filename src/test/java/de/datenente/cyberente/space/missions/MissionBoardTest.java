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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MissionBoardTest {

    private static Mission mission(String id, int goal) {
        return new Mission(id, id, "", mock(), true, List.of(new MissionStage(1, goal, 0, 0, List.of())));
    }

    @Test
    void showsTheFirstAcceptedMission() {
        List<Mission> missions = List.of(mission("crystals", 8), mission("redstone", 70));

        assertEquals(Optional.empty(), MissionBoard.first(missions, Map.of()));
        assertEquals(
                Optional.empty(),
                MissionBoard.first(missions, Map.of("crystals", new MissionProgress(2, false, 0, 0))));
        assertEquals(
                Optional.of(new MissionBoard.Active("redstone", 12, 70)),
                MissionBoard.first(missions, Map.of("redstone", new MissionProgress(0, true, 12, 0))));
    }
}
