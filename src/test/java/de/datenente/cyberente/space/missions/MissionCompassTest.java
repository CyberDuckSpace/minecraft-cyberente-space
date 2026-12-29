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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.mars.MarsGenerator;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MissionCompassTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final Server server = mock();
    private final World moon = world("moon");
    private final World mars = world("mars");
    private final Player player = mock();
    private final WayCompass compass = mock();
    private final MissionBoard board = mock();
    private final LeaderPlaces leaders = new LeaderPlaces();
    private final MissionCompass missions = new MissionCompass(
            this.compass,
            TestMessages.bundled(),
            new ShipHint(TestMessages.bundled(), () -> true),
            this.board,
            this.leaders);
    private final Mission mission = TestMissions.mission("cows", MissionType.values()[0], Requirement.NONE);
    private final Assignment assignment = Assignment.of(PLAYER, this.mission, new MissionProgress(0, true, 0, 0));

    private World world(String name) {
        World world = mock();
        when(world.getName()).thenReturn(name);
        when(world.getUID()).thenReturn(UUID.nameUUIDFromBytes(name.getBytes()));
        when(this.server.getWorld(name)).thenReturn(world);
        return world;
    }

    @BeforeEach
    void onTheMoon() {
        when(this.player.getUniqueId()).thenReturn(PLAYER);
        when(this.player.getServer()).thenReturn(this.server);
        when(this.player.getWorld()).thenReturn(this.moon);
        when(this.player.getLocation()).thenReturn(new Location(this.moon, 0, 80, 0));
        PlayerInventory inventory = mock();
        when(inventory.getContents()).thenReturn(new ItemStack[0]);
        when(this.player.getInventory()).thenReturn(inventory);
        when(this.board.tracked(PLAYER)).thenReturn(Optional.of(this.assignment));
        targetAt(new Location(this.moon, 210, 70, -95));
    }

    private void targetAt(Location place) {
        when(this.mission.task().place(any(), any())).thenReturn(Optional.of(place));
    }

    private Location givenPlace(MissionCompass.End end) {
        return given(end).place();
    }

    private Destination given(MissionCompass.End end) {
        this.missions.give(this.player, this.assignment, end);
        ArgumentCaptor<Destination> given = ArgumentCaptor.captor();
        verify(this.compass).give(eq(this.player), given.capture());
        return given.getValue();
    }

    @Test
    void itLeadsToTheTargetAsLongAsTheMissionDoes() {
        assertEquals(List.of(MissionCompass.End.TARGET), this.missions.ends(this.player, this.assignment));
        Destination target = given(MissionCompass.End.TARGET);
        assertEquals(210, target.place().getBlockX());
        assertEquals(-95, target.place().getBlockZ());
        assertTrue(target.isWanted().getAsBoolean());
        targetAt(new Location(this.moon, 5, 70, 5));
        assertTrue(target.isWanted().getAsBoolean(), "it is turned to the new place");
        Assignment next = Assignment.of(PLAYER, this.mission, new MissionProgress(0, true, 1, 0));
        when(this.board.tracked(PLAYER)).thenReturn(Optional.of(next));
        assertFalse(target.isWanted().getAsBoolean());
    }

    @Test
    void whenThePlaceMovesOnlyACompassThatLedThereTurns() {
        Way.At before = new Way.At(210, -95, "moon", null, null);
        Way.At after = new Way.At(260, -95, "moon", null, null);
        targetAt(new Location(this.moon, 260, 70, -95));
        this.missions.moved(this.player, this.assignment, MissionCompass.End.TARGET, before, after);
        verify(this.compass, never()).give(any(), any());

        Destination led = mock();
        when(led.place()).thenReturn(new Location(this.moon, 210.5, 70, -94.5));
        when(this.compass.destination(this.player)).thenReturn(Optional.of(led));
        this.missions.moved(this.player, this.assignment, MissionCompass.End.TARGET, before, after);
        ArgumentCaptor<Destination> given = ArgumentCaptor.captor();
        verify(this.compass).give(eq(this.player), given.capture());
        assertEquals(260, given.getValue().place().getBlockX());
    }

    @Test
    void itIsOverWithTheMission() {
        Destination target = given(MissionCompass.End.TARGET);
        when(this.board.tracked(PLAYER)).thenReturn(Optional.empty());
        assertFalse(target.isWanted().getAsBoolean());
    }

    /** Freight is picked up once, then there is only one way left. */
    @Test
    void whatIsCarriedOnlyLeadsToTheDelivery() {
        Destination target = given(MissionCompass.End.TARGET);
        ItemStack parcel = mock();
        PersistentDataContainerView data = mock();
        when(data.get(any(), eq(PersistentDataType.STRING))).thenReturn("run");
        when(parcel.getPersistentDataContainer()).thenReturn(data);
        MissionItem item = mock();
        when(item.matches(parcel)).thenReturn(true);
        when(this.mission.task().item(any())).thenReturn(Optional.of(item));
        when(this.player.getInventory().getContents()).thenReturn(new ItemStack[] {null, parcel});
        assertFalse(target.isWanted().getAsBoolean());
        assertEquals(List.of(), this.missions.ends(this.player, this.assignment));
    }

    @Test
    void theDeliveryIsTheNearestLeaderOrOneOnAnotherPlanet() {
        when(this.mission.task().delivery(any(), any())).thenReturn(new Way.By(Set.of(Leader.LUNA, Leader.ARES)));
        assertEquals(List.of(MissionCompass.End.TARGET), this.missions.ends(this.player, this.assignment));
        this.leaders.put(Leader.ARES, new Location(this.mars, 1, 70, 1));
        assertEquals(List.of(MissionCompass.End.values()), this.missions.ends(this.player, this.assignment));
        assertEquals(this.mars, givenPlace(MissionCompass.End.DELIVERY).getWorld());
        clearInvocations(this.compass);
        this.leaders.put(Leader.LUNA, new Location(this.moon, 40, 70, 8));
        assertEquals(40, given(MissionCompass.End.DELIVERY).place().getBlockX());
    }

    @Test
    void onAnotherPlanetItWaits() {
        ChunkGenerator terrain = mock(MarsGenerator.class);
        when(this.mars.getGenerator()).thenReturn(terrain);
        targetAt(new Location(this.mars, 210, 70, -95));
        assertEquals(List.of(MissionCompass.End.TARGET), this.missions.ends(this.player, this.assignment));
        List<String> told = new ArrayList<>();
        doAnswer(call -> told.add(TestMessages.plain(call.getArgument(0))))
                .when(this.player)
                .sendMessage(any(Component.class));
        assertEquals(this.mars, given(MissionCompass.End.TARGET).place().getWorld());
        assertTrue(told.getFirst().contains("anderen Planeten"), told.toString());
        assertTrue(told.getLast().contains("/vehicle fly mars"), told.toString());
        // A spaceship asks the pilot, so nothing else has to be said
        told.clear();
        when(this.compass.give(any(), any())).thenReturn(true);
        this.missions.give(this.player, this.assignment, MissionCompass.End.TARGET);
        assertEquals(List.of(), told);
    }

    @Test
    void thereIsNoneToAMissingWorldOrFromAnOldButton() {
        targetAt(new Location(this.mars, 210, 70, -95));
        when(this.server.getWorld("mars")).thenReturn(null);
        assertEquals(List.of(), this.missions.ends(this.player, this.assignment));
        this.missions.give(this.player, this.assignment, MissionCompass.End.TARGET);
        targetAt(new Location(this.moon, 210, 70, -95));
        when(this.board.tracked(PLAYER)).thenReturn(Optional.empty());
        this.missions.give(this.player, this.assignment, MissionCompass.End.TARGET);
        verify(this.compass, never()).give(any(), any());
    }
}
