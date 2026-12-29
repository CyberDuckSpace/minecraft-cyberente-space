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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.HeavyKind;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Failing;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionProgress;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.Requirement;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.Way;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class HaulTaskTest {

    private final World moon = world(1);
    private final World mars = world(2);
    private final MissionPlaces places =
            new MissionPlaces(planet -> true, world -> List.of(), block -> this.isProtected.test(block));
    private Predicate<Block> isProtected = block -> false;
    private boolean enabled = true;

    private static World world(int id) {
        World world = mock();
        when(world.getUID()).thenReturn(new UUID(0, id));
        when(world.getName()).thenReturn("world" + id);
        WorldBorder border = mock();
        when(border.getCenter()).thenReturn(new Location(world, 0, 0, 0));
        when(border.getSize()).thenReturn(60_000_000d);
        when(world.getWorldBorder()).thenReturn(border);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(call -> {
            Block block = mock();
            when(block.getX()).thenReturn(call.getArgument(0));
            when(block.getY()).thenReturn(call.getArgument(1));
            when(block.getZ()).thenReturn(call.getArgument(2));
            return block;
        });
        return world;
    }

    private HaulTask task(@Nullable String target, @Nullable String from, @Nullable String to) {
        TaskSettings.Factory factory = HaulTask.factory(
                new HaulTask.Services(mock(), this.places, mock(GravityLaser.class), () -> this.enabled));
        return assertInstanceOf(HaulTask.class, factory.create(new TaskSettings(List.of(), target, from, to)));
    }

    private static Assignment assignment(HaulTask task, int delivered) {
        Mission mission = new Mission(
                "haul",
                "haul",
                "",
                MissionType.TRANSPORT,
                Set.of(Leader.ORION),
                new Requirement(1, Map.of()),
                task,
                true,
                List.of(new MissionStage(1, 3, 0, 0, List.of())),
                FieldWork.NONE,
                Failing.NEVER);
        return Assignment.of(
                new UUID(1, 2), mission, new MissionProgress(0, true, delivered, 0, 0, 0, false, 0, false));
    }

    private void stations() {
        this.places.add(Planet.MOON, new Location(this.moon, 0.5, 80, 0.5));
        this.places.add(Planet.MARS, new Location(this.mars, 0.5, 70, 0.5));
    }

    @Test
    void mistakesInTheFileAreTold() {
        assertEquals(HeavyKind.SATELLITE, task("satellite", "moon", "mars").kind());
        assertThrows(IllegalArgumentException.class, () -> task(null, "moon", "mars"));
        assertThrows(IllegalArgumentException.class, () -> task("piano", "moon", "mars"));
        for (String wrong : new String[] {null, "", "venus", "moon 5", "moon 5 x", "moon 1 2 3", "venus 1 2"}) {
            assertThrows(IllegalArgumentException.class, () -> task("engine", wrong, "mars"), "from " + wrong);
            assertThrows(IllegalArgumentException.class, () -> task("engine", "mars", wrong), "to " + wrong);
        }
    }

    @Test
    void eachStepHasItsOwnPlaces() {
        stations();
        HaulTask task = task("container", "moon", "mars");
        Location start = task.place(assignment(task, 0), this.mars).orElseThrow();
        assertEquals(this.moon, start.getWorld());
        assertEquals(start, task.place(assignment(task, 0), this.moon).orElseThrow());
        assertNotEquals(start, task.place(assignment(task, 1), this.moon).orElseThrow());
        Location goal = task.goal(assignment(task, 0), this.moon).orElseThrow();
        assertEquals(this.mars, goal.getWorld());
        assertEquals(
                Way.to(goal, null), task.delivery(assignment(task, 0), this.moon), "the sidebar shows where it goes");
    }

    @Test
    void anAdminCanSayWhere() {
        stations();
        HaulTask task = task("engine", "moon 120 -340", "moon 5 6");
        assertEquals(
                new Location(this.moon, 120.5, 0, -339.5),
                task.place(assignment(task, 0), this.moon).orElseThrow());
        assertEquals(
                new Location(this.moon, 5.5, 0, 6.5),
                task.goal(assignment(task, 1), this.mars).orElseThrow());
    }

    /** Nothing heavy gets into a protected zone, so nothing may start or end there. */
    @Test
    void placesLieOutsideOfTheZones() {
        stations();
        this.isProtected = block -> block.getX() > 0;
        HaulTask task = task("container", "moon", "moon");
        for (int step = 0; step < 50; step++) {
            assertTrue(
                    task.place(assignment(task, step), this.moon).orElseThrow().getX() < 1);
            assertTrue(
                    task.goal(assignment(task, step), this.moon).orElseThrow().getX() < 1);
        }
    }

    @Test
    void itNeedsTheSwitchAndBothStations() {
        this.places.add(Planet.MOON, new Location(this.moon, 0.5, 80, 0.5));
        HaulTask task = task("satellite", "moon", "mars");
        assertFalse(task.isOpen());
        assertTrue(task("container", "moon", "moon").isOpen());
        this.places.add(Planet.MARS, new Location(this.mars, 0.5, 70, 0.5));
        assertTrue(task.isOpen());
        this.enabled = false;
        assertFalse(task.isOpen());
    }

    @Test
    void theGoalIsACircle() {
        Location goal = new Location(this.moon, 10.5, 0, 10.5);
        assertTrue(HaulGoal.isAt(new Location(this.moon, 12.5, 90, 11.5), goal));
        assertFalse(HaulGoal.isAt(new Location(this.moon, 13, 90, 13), goal));
        assertFalse(HaulGoal.isAt(new Location(this.mars, 10.5, 90, 10.5), goal));
    }
}
