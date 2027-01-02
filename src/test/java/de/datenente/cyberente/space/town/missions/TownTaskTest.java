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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.Way;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.pond.PondCourse;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class TownTaskTest {

    private final TestTown town = new TestTown();
    private final MissionItem gear = mock();
    private final ErrandTask errand = new ErrandTask(TestMessages.bundled(), this.town.spots);
    private final LetterTask letters = new LetterTask(TestMessages.bundled(), this.town.spots);
    private final SearchTask search = new SearchTask(TestMessages.bundled(), this.town.spots);
    private final RaceTask race = new RaceTask(TestMessages.bundled(), this.town.spots);
    private final TownRepairTask repair =
            new TownRepairTask(TestMessages.bundled(), this.town.spots, List.of(new MissionStage.Reward(this.gear, 2)));
    private final MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);

    @BeforeEach
    void world() {
        this.bukkit.when(() -> Bukkit.getWorld(this.town.world.getUID())).thenReturn(this.town.world);
        when(this.gear.isAvailable()).thenReturn(true);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
    }

    private static Assignment step(MissionTask task, int number) {
        return TestTown.assignment(task, number);
    }

    @Test
    void theyAreOnlyThereWithTheTownAndItsSwitch() {
        List<MissionTask> all = List.of(this.errand, this.letters, this.search, this.race, this.repair);
        all.forEach(task -> assertTrue(task.isOpen(), task.toString()));
        this.town.isOn = false;
        all.forEach(task -> assertFalse(task.isOpen(), task.toString()));
        all.forEach(
                task -> assertTrue(task.place(step(task, 0), this.town.world).isEmpty()));

        this.town.isOn = true;
        when(this.gear.isAvailable()).thenReturn(false);
        assertFalse(this.repair.isOpen(), "nobody sells the parts");

        when(this.town.towns.first()).thenReturn(Optional.empty());
        all.forEach(task -> assertFalse(task.isOpen(), "no town for " + task));
    }

    @Test
    void aParcelGoesToSomebodyElse() {
        Set<ErrandPost> senders = new HashSet<>();
        for (int number = 0; number < 60; number++) {
            Assignment assignment = step(this.errand, number);
            assertNotEquals(ErrandTask.from(assignment), ErrandTask.to(assignment));
            senders.add(ErrandTask.from(assignment));
            Location from = this.errand.place(assignment, this.town.world).orElseThrow();
            Way.At to = assertInstanceOf(Way.At.class, this.errand.delivery(assignment, this.town.world));
            assertFalse(from.getBlockX() == to.x() && from.getBlockZ() == to.z());
        }
        assertEquals(Set.of(ErrandPost.values()), senders);
    }

    @Test
    void allPlacesHaveTheirTurnBeforeOneComesAgain() {
        for (int round = 0; round < 2; round++) {
            Set<Location> hidden = new HashSet<>();
            Set<Location> broken = new HashSet<>();
            Set<Location> boxes = new HashSet<>();
            for (int number = 0; number < 3; number++) {
                hidden.add(this.search
                        .hidden(step(this.search, round * 3 + number), this.town.world)
                        .orElseThrow());
                boxes.add(this.letters
                        .place(step(this.letters, round * 3 + number), this.town.world)
                        .orElseThrow());
                broken.add(this.repair
                        .place(step(this.repair, round * 3 + number), this.town.world)
                        .orElseThrow());
            }
            assertEquals(3, hidden.size());
            assertEquals(3, broken.size());
            assertEquals(3, boxes.size());
        }
    }

    @Test
    void aRaceStartsInTheWaterAtTheJetty() {
        RaceTask.Start start = this.race.start(this.town.world).orElseThrow();
        assertEquals(new Location(this.town.world, 100.5, 71, 205.5), start.jetty());
        assertEquals(new Location(this.town.world, 100.5, 71, 203.5), start.water());
        assertEquals(4, start.pond().course().track().gates().size());
    }

    /** What the missions need of the town that is really built. */
    @Test
    void theBuiltTownHasEverything() {
        TownLayout layout = TownBlueprint.create().layout();
        this.town.use(layout);
        for (MissionTask task : List.of(this.errand, this.letters, this.search, this.race, this.repair)) {
            assertTrue(task.isOpen(), task.toString());
            assertTrue(task.place(step(task, 0), this.town.world).isPresent(), task.toString());
        }
        assertTrue(layout.spots(TownLayout.Kind.HIDE).size() >= 8, "a feather twice in one stage");
        assertEquals(3, layout.spots(TownLayout.Kind.REPAIR).size());
        assertTrue(layout.spots(TownLayout.Kind.LETTER_BOX).size() >= 10, "a letter box twice in one stage");

        RaceTask.Start start = this.race.start(this.town.world).orElseThrow();
        PondCourse course = start.pond().course();
        assertEquals(6, course.track().gates().size());
        for (Spot place : course.track().grid()) {
            BlockPos block = new BlockPos((int) Math.floor(place.at().x()), 0, (int)
                    Math.floor(place.at().z()));
            assertEquals("water", TownBlueprint.create().blocks().get(block), "a boat on land: " + place);
        }
        double seconds = course.limitMillis(0) / 1000.0;
        assertTrue(seconds > 20 && seconds < 40, seconds + " s");
    }

    @Test
    void repairsNeedMaterial() {
        TaskSettings nothing = new TaskSettings(List.of(), null, null, null);
        TaskSettings.Factory factory = TownRepairTask.factory(TestMessages.bundled(), this.town.spots);
        assertThrows(IllegalArgumentException.class, () -> factory.create(nothing));
    }

    @Test
    void theHintFollowsTheDistance() {
        assertEquals(SearchWork.Heat.HOT, SearchWork.Heat.at(3));
        assertEquals(SearchWork.Heat.WARM, SearchWork.Heat.at(10));
        assertEquals(SearchWork.Heat.COLD, SearchWork.Heat.at(37));
        assertEquals(SearchWork.Heat.FREEZING, SearchWork.Heat.at(500));
    }
}
