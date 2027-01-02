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
package de.datenente.cyberente.space.missions.explore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.bases.BaseExplorer;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ExploreGoalsTest {

    private static final UUID PLAYER = new UUID(3, 4);

    private final World moon = mock();
    private final World earth = mock();
    private final BaseExplorer bases = mock();
    private final Player player = mock();
    private final Set<String> found = new HashSet<>();
    private final ExploreGoals goals = new ExploreGoals(this.bases);
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void bases() {
        MoonGenerator terrain = mock();
        when(this.moon.getGenerator()).thenReturn(terrain);
        when(this.bases.isOn()).thenReturn(true);
        List<OfficialBase> all = List.of(
                base("moon_station", this.moon, OfficialBase.Kind.MAIN),
                base("base_aurora", this.moon, OfficialBase.Kind.SIDE),
                base("base_selene", this.moon, OfficialBase.Kind.SIDE),
                base("quakenburg", this.earth, OfficialBase.Kind.TOWN));
        when(this.bases.all()).thenReturn(all);
        when(this.bases.isCalled(any(), anyString()))
                .thenAnswer(call -> call.<OfficialBase>getArgument(0).id().equals(call.getArgument(1)));
        when(this.bases.hasFound(any(), any()))
                .thenAnswer(call ->
                        this.found.contains(call.<OfficialBase>getArgument(1).id()));
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(() -> Bukkit.getPlayer(PLAYER)).thenReturn(this.player);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
    }

    private static OfficialBase base(String id, World world, OfficialBase.Kind kind) {
        return new OfficialBase(id, Component.text(id), kind, new Location(world, 0, 0, 0), true);
    }

    private String goal(String target, String seed) {
        return this.goals
                .find(PLAYER, target, seed, this.moon)
                .map(OfficialBase::id)
                .orElse("none");
    }

    /** He finds it by being there, and the step still has to count. */
    @Test
    void theGoalOfAStepStaysWhenItIsFound() {
        String first = goal("moon", "a");
        this.found.add(first);
        assertEquals(first, goal("moon", "a"));
        for (String seed : List.of("b", "c", "d")) {
            assertFalse(goal("moon", seed).equals(first), "he knows it already");
        }
    }

    @Test
    void nobodyIsSentToWhatHeKnows() {
        assertFalse(this.goals.areFound(PLAYER, "moon"));
        this.found.addAll(List.of("base_aurora", "base_selene"));
        assertTrue(this.goals.areFound(PLAYER, "moon"));
        assertFalse(goal("moon", "a").equals("none"), "somebody who works on it can finish it");
        assertFalse(this.goals.areFound(PLAYER, "quakenburg"));
    }

    @Test
    void aTownIsNamed() {
        assertEquals("quakenburg", goal("quakenburg", "a"));
        assertTrue(this.goals.single("quakenburg").isPresent());
        assertTrue(this.goals.single("moon").isEmpty());
    }

    @Test
    void itWaitsForTheBaseAndTheSwitch() {
        assertTrue(this.goals.isOpen("moon"));
        assertFalse(this.goals.isOpen("mars"));
        assertFalse(this.goals.isOpen("cyber_city"));
        when(this.bases.isOn()).thenReturn(false);
        assertFalse(this.goals.isOpen("moon"));
    }
}
