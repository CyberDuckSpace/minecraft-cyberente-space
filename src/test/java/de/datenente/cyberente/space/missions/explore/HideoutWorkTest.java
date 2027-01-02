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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.TestMissions;
import de.datenente.cyberente.space.missions.combat.DefeatTask;
import de.datenente.cyberente.space.missions.combat.DefeatWork;
import de.datenente.cyberente.space.missions.combat.Squad;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HideoutWorkTest {

    private static final UUID PLAYER = new UUID(3, 4);

    private final Player player = mock();
    private final ExploreGoals goals = mock();
    private final DefeatWork fight = mock();
    private final HideoutWork work = new HideoutWork(this.fight);
    private final OfficialBase base = new OfficialBase(
            "base_aurora",
            Component.text("Aurora"),
            OfficialBase.Kind.SIDE,
            new Location(mock(World.class), 0, 0, 0),
            false);
    private final Assignment assignment = TestMissions.assignment(
            PLAYER,
            new HideoutTask(
                    this.goals,
                    mock(MissionPlaces.class),
                    new DefeatTask(mock(), mock(), Squad.values()[0], run -> List.of())),
            3,
            0);

    @BeforeEach
    void goal() {
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.goals.find(eq(PLAYER), any(), any(), any())).thenReturn(Optional.of(this.base));
    }

    @Test
    void theBaseIsKnownOnceAfterTheFight() {
        this.work.look(this.player, this.assignment);
        verify(this.fight).look(this.player, this.assignment);
        verify(this.goals, never()).reveal(any(), any());
        this.work.finished(PLAYER, this.assignment.mission(), 1);
        this.work.finished(PLAYER, this.assignment.mission(), 1);
        verify(this.goals, times(1)).reveal(PLAYER, this.base);
    }

    @Test
    void anotherMissionTellsNothing() {
        this.work.look(this.player, this.assignment);
        this.work.finished(PLAYER, mock(), 1);
        this.work.finished(new UUID(5, 6), this.assignment.mission(), 1);
        this.work.onQuit(new PlayerQuitEvent(this.player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        this.work.finished(PLAYER, this.assignment.mission(), 1);
        verify(this.goals, never()).reveal(any(), any());
    }
}
