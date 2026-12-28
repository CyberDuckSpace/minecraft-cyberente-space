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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MissionBoardTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final World moon = mock();
    private final MissionTask search = TestMissions.task();
    private final Mission crystals = mission("crystals", 8, TestMissions.task());
    private final Mission probe = mission("probe", 2, this.search);
    private final MissionDatabase database = mock();
    private final AtomicBoolean enabled = new AtomicBoolean(true);
    private final MissionRules rules = new MissionRules(List.of(this.crystals, this.probe));
    private final MissionBoard board = new MissionBoard(
            this.database, this.rules, new PartyRuns(mock(), this.rules, Optional::empty), this.enabled::get);
    private final Player player = mock();

    private static Mission mission(String id, int goal, MissionTask task) {
        return new Mission(
                id,
                id,
                "",
                MissionType.MINING,
                Set.of(Leader.LUNA),
                Requirement.NONE,
                task,
                true,
                List.of(new MissionStage(1, goal, 0, 0, List.of())),
                FieldWork.NONE,
                Failing.NEVER);
    }

    @BeforeEach
    void online() {
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.player.getWorld()).thenReturn(this.moon);
        when(this.player.getInventory()).thenReturn(mock());
    }

    private void saved(Map<String, MissionProgress> all) {
        when(this.database.load(PLAYER)).thenReturn(CompletableFuture.completedFuture(all));
    }

    @Test
    void showsTheTrackedMissionAndItsTarget() {
        when(this.moon.getName()).thenReturn("moon");
        Location place = new Location(this.moon, 120.5, 0, -40.5);
        when(this.search.place(any(), any())).thenReturn(Optional.of(place));
        saved(Map.of("crystals", new MissionProgress(2, false, 0, 0), "probe", new MissionProgress(0, true, 1, 0)));
        this.board.arrive(this.player);

        Way target = new Way.At(120, -41, "moon", null, null);
        assertEquals(
                List.of(new MissionBoard.Active("probe", 1, 2, target, new Way.OnSite(), null)),
                this.board.shown(this.player));
        this.enabled.set(false);
        assertTrue(this.board.shown(this.player).isEmpty());
    }

    /** Resting missions are neither shown nor worked on, but what they handed out still belongs to them. */
    @Test
    void onlyOneMissionIsTracked() {
        MissionProgress accepted = new MissionProgress(0, true, 1, 0);
        saved(Map.of("crystals", accepted, "probe", accepted.withTracked(true)));
        this.board.arrive(this.player);
        assertEquals(2, this.board.accepted(PLAYER).size());
        assertEquals(this.probe, this.board.tracked(PLAYER).orElseThrow().mission());
        assertTrue(this.board.tracked(PLAYER, this.crystals).isEmpty());
        assertEquals("probe", this.board.shown(this.player).getFirst().name());
        assertEquals(1, this.board.shown(this.player).size());
        assertTrue(this.board.runs(PLAYER).orElseThrow().contains(PLAYER + "/crystals/0/1"));

        // Finished: the other one goes on
        this.board.update(PLAYER, this.probe, new MissionProgress(1, false, 0, 1));
        assertEquals(this.crystals, this.board.tracked(PLAYER).orElseThrow().mission());
    }

    @Test
    void anOldAnswerDoesNotUndoAChange() {
        CompletableFuture<Map<String, MissionProgress>> slow = new CompletableFuture<>();
        when(this.database.load(PLAYER)).thenReturn(slow);
        this.board.arrive(this.player);
        MissionProgress accepted = new MissionProgress(0, true, 0, 0);
        this.board.update(PLAYER, this.crystals, accepted);

        slow.complete(Map.of());

        assertEquals(
                Optional.of(Assignment.of(PLAYER, this.crystals, accepted)), this.board.tracked(PLAYER, this.crystals));
    }

    @Test
    void whoLeavesIsForgotten() {
        saved(Map.of("crystals", new MissionProgress(0, true, 0, 0)));
        this.board.arrive(this.player);
        PlayerQuitEvent quit = mock();
        when(quit.getPlayer()).thenReturn(this.player);
        this.board.onQuit(quit);
        this.board.update(PLAYER, this.crystals, new MissionProgress(0, true, 1, 0));
        assertTrue(this.board.accepted(PLAYER).isEmpty());
    }

    @Test
    void askingForStrangersReadsNothing() {
        this.board.refresh(List.of(PLAYER));
        verify(this.database, never()).load(PLAYER);
    }

    /** Nothing may be taken from a player while it is not known what they work on. */
    @Test
    void runsAreOnlyToldOnceTheyAreKnown() {
        CompletableFuture<Map<String, MissionProgress>> slow = new CompletableFuture<>();
        when(this.database.load(PLAYER)).thenReturn(slow);
        this.board.arrive(this.player);
        assertTrue(this.board.runs(PLAYER).isEmpty());
        slow.complete(Map.of("crystals", new MissionProgress(3, true, 2, 0)));

        String stage = PLAYER + "/crystals/3";
        assertEquals(Optional.of(Set.of(stage, stage + "/2")), this.board.runs(PLAYER));
        this.enabled.set(false);
        assertTrue(this.board.runs(PLAYER).isEmpty());
        assertTrue(this.board.runs(new UUID(3, 4)).isEmpty());
    }

    @Test
    void aRunEndsWithItsStepAndWithTheStage() {
        List<UUID> changed = new ArrayList<>();
        this.board.onChange(changed::add);
        saved(Map.of("crystals", new MissionProgress(0, true, 0, 0)));
        this.board.arrive(this.player);
        assertEquals(1, changed.size());
        this.board.read(PLAYER);
        assertEquals(1, changed.size(), "nothing is new");

        String stage = PLAYER + "/crystals/0";
        this.board.update(PLAYER, this.crystals, new MissionProgress(0, true, 1, 0));
        assertEquals(Optional.of(Set.of(stage, stage + "/1")), this.board.runs(PLAYER));
        this.board.update(PLAYER, this.crystals, new MissionProgress(1, false, 0, 1));
        assertEquals(Optional.of(Set.of()), this.board.runs(PLAYER));
        assertEquals(List.of(PLAYER, PLAYER, PLAYER), changed);
    }
}
