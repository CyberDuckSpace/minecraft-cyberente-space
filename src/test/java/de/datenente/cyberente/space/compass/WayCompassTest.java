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
package de.datenente.cyberente.space.compass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** On board and in other worlds, where nobody has the item. */
class WayCompassTest {

    private final World earth = mock(World.class);
    private final World mars = mock(World.class);
    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final Player player = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    private final List<Consumer<TaskHandle>> tasks = new ArrayList<>();
    private final WayCompass compass = new WayCompass(this.scheduler, TestMessages.bundled());
    private boolean isWanted = true;

    @BeforeEach
    void drives() {
        when(this.player.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.player.getInventory()).thenReturn(this.inventory);
        when(this.inventory.getContents()).thenReturn(new ItemStack[0]);
        when(this.player.getEnderChest()).thenReturn(mock(Inventory.class));
        when(this.scheduler.runOnTimer(any(), any(), any(), anyLong(), anyLong()))
                .thenAnswer(call -> {
                    this.tasks.add(call.getArgument(1));
                    return null;
                });
        standAt(this.earth, 0);
        this.compass.board(this.player);
    }

    private void standAt(World world, double x) {
        when(this.player.getWorld()).thenReturn(world);
        when(this.player.getLocation()).thenReturn(new Location(world, x, 70, 0));
    }

    private Destination to(World world) {
        return new Destination(
                Component.text("Base"), new Location(world, 500, 0, 0), 30, "/bases x", () -> this.isWanted);
    }

    private void tick() {
        this.tasks.forEach(task -> task.accept(mock(TaskHandle.class)));
    }

    @Test
    void onBoardThereIsNoItemOnlyADestination() {
        Destination base = to(this.earth);
        assertTrue(this.compass.give(this.player, base));
        for (int i = 0; i < 5; i++) tick();
        assertEquals(Optional.of(base), this.compass.destinationHere(this.player));
        assertEquals("500 m nach Osten", TestMessages.plain(this.compass.way(this.player, base)));
        verify(this.inventory, never()).setItem(anyInt(), any());
    }

    @Test
    void itIsOverOnArrivalAndWhenNobodyWantsItAnyMore() {
        this.compass.give(this.player, to(this.earth));
        standAt(this.earth, 480);
        tick();
        assertTrue(this.compass.destination(this.player).isEmpty());
        standAt(this.earth, 0);
        this.compass.give(this.player, to(this.earth));
        this.isWanted = false;
        tick();
        assertTrue(this.compass.destination(this.player).isEmpty());
    }

    @Test
    void theNewDestinationReplacesTheOldOne() {
        this.compass.give(this.player, to(this.mars));
        Destination base = to(this.earth);
        this.compass.give(this.player, base);
        tick();
        assertEquals(Optional.of(base), this.compass.destination(this.player));
        this.compass.forget(this.player);
        assertTrue(this.compass.destination(this.player).isEmpty());
    }

    @Test
    void inAnotherWorldItWaitsUntilThePlayerIsThere() {
        Destination base = to(this.mars);
        assertFalse(this.compass.give(this.player, base), "nobody can bring the player there");
        this.isWanted = false;
        tick();
        assertTrue(this.compass.destinationHere(this.player).isEmpty());
        assertEquals(Optional.of(base), this.compass.destination(this.player));
        this.isWanted = true;
        standAt(this.mars, 0);
        tick();
        assertEquals(Optional.of(base), this.compass.destinationHere(this.player));
    }

    @Test
    void aShipCanOfferTheTrip() {
        List<Destination> offered = new ArrayList<>();
        this.compass.add((pilot, destination) -> offered.add(destination));
        Destination base = to(this.mars);
        assertTrue(this.compass.give(this.player, base));
        assertEquals(List.of(base), offered);
        this.compass.give(this.player, to(this.earth));
        assertEquals(1, offered.size(), "only for other worlds");
    }

    @Test
    void withoutADestinationTheNeedleShowsTheMainBase() {
        assertTrue(this.compass.needle(this.player).isEmpty());
        Location home = new Location(this.mars, 10, 70, 20);
        this.compass.setHome(world -> world == this.mars ? Optional.of(home) : Optional.empty());
        assertTrue(this.compass.needle(this.player).isEmpty(), "none in this world");
        Destination base = to(this.earth);
        this.compass.give(this.player, base);
        assertEquals(Optional.of(base.place()), this.compass.needle(this.player));
        standAt(this.mars, 0);
        assertEquals(Optional.of(home), this.compass.needle(this.player));
        standAt(this.mars, 300);
        assertEquals(Optional.of(home), this.compass.needle(this.player), "it moves with the vehicle");
    }

    @Test
    void anOrdinaryCompassShowsTheMainBase() {
        Location home = new Location(this.earth, 10, 70, 20);
        this.compass.setHome(world -> world == this.earth ? Optional.of(home) : Optional.empty());
        when(this.scheduler.runOnLater(any(), any(), any(), anyLong())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
        this.compass.onChangedWorld(new PlayerChangedWorldEvent(this.player, this.mars));
        verify(this.player).setCompassTarget(home);
        standAt(this.mars, 0);
        this.compass.onChangedWorld(new PlayerChangedWorldEvent(this.player, this.earth));
        verify(this.player, times(1)).setCompassTarget(any());
    }
}
