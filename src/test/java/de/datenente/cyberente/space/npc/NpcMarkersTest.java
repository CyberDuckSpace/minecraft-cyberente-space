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
package de.datenente.cyberente.space.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.updater.Version;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

class NpcMarkersTest {

    private final Plugin plugin = mock();
    private final TaskScheduler scheduler = mock();
    private final World world = mock();
    private final Entity figure = mock();
    private final Player withPack = mock();
    private final Player without = mock();
    private final Player onBedrock = mock();
    private final AtomicReference<Version> pack = new AtomicReference<>(Version.of(7, 1, 0));
    private final Set<NpcMarker> bedrockMarkers = new HashSet<>();
    private boolean isShown = true;

    private final NpcMarkers markers = new NpcMarkers(
            this.plugin,
            this.scheduler,
            new NpcViewers(player -> player == this.onBedrock, player -> player != this.without, player -> false),
            since -> this.pack.get().compareTo(since) >= 0,
            (player, marker) -> this.bedrockMarkers.contains(marker));
    private final MarkerPost post =
            new MarkerPost(this.markers, this.figure, NpcMarker.RACES, MarkerEntities.OVER_PEOPLE, () -> this.isShown);

    @BeforeEach
    void stand() {
        when(this.figure.isValid()).thenReturn(true);
        when(this.figure.getWorld()).thenReturn(this.world);
        when(this.figure.getLocation()).thenAnswer(call -> new Location(this.world, 1, 2, 3));
        when(this.world.getPlayers()).thenReturn(List.of(this.withPack, this.without));
        when(this.world.spawn(
                        any(),
                        ArgumentMatchers.<Class<ItemDisplay>>any(),
                        ArgumentMatchers.<Consumer<ItemDisplay>>any()))
                .thenAnswer(call -> {
                    ItemDisplay display = mock();
                    when(display.isValid()).thenReturn(true);
                    return display;
                });
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return mock(TaskHandle.class);
        });
    }

    private void look() {
        this.post.accept(mock());
    }

    private void hasSpawned(int count) {
        verify(this.world, times(count))
                .spawn(
                        any(),
                        ArgumentMatchers.<Class<ItemDisplay>>any(),
                        ArgumentMatchers.<Consumer<ItemDisplay>>any());
    }

    private ItemDisplay shown() {
        ArgumentCaptor<Entity> shown = ArgumentCaptor.forClass(Entity.class);
        verify(this.withPack).showEntity(any(), shown.capture());
        return (ItemDisplay) shown.getValue();
    }

    /** The files are in the resource pack: other names there would show a missing model. */
    @Test
    void theyAreCalledAsInThePack() {
        assertEquals(
                List.of(
                        "shop",
                        "missions",
                        "workshop",
                        "bank",
                        "harbour",
                        "guide",
                        "sell",
                        "flags",
                        "lucky",
                        "recipes",
                        "races",
                        "auction",
                        "storage",
                        "station_chest",
                        "crate",
                        "bench"),
                Arrays.stream(NpcMarker.values())
                        .map(marker -> marker.model().substring("town/marker/".length()))
                        .toList());
    }

    @Test
    void anOldPackHasOnlyThoseOfTheTown() {
        Version old = Version.of(7, 0, 0);
        assertTrue(NpcMarker.SHOP.isIn(old) && NpcMarker.MISSIONS.isIn(old));
        assertFalse(NpcMarker.SELL.isIn(old) || NpcMarker.RACES.isIn(old));
        assertTrue(NpcMarker.SELL.isIn(Version.of(7, 1, 0)) && !NpcMarker.STORAGE.isIn(Version.of(7, 1, 0)));
        assertTrue(Arrays.stream(NpcMarker.values()).allMatch(marker -> marker.isIn(Version.of(7, 2, 0))));
    }

    @Test
    void eachGameNeedsAPackWithTheMarker() {
        assertTrue(this.markers.seesDisplay(this.withPack, NpcMarker.RACES));
        assertFalse(this.markers.seesDisplay(this.without, NpcMarker.RACES));
        assertFalse(this.markers.seesDisplay(this.onBedrock, NpcMarker.RACES));
        assertFalse(this.markers.seesStand(this.withPack, NpcMarker.RACES));
        assertFalse(this.markers.seesStand(this.onBedrock, NpcMarker.RACES));
        this.bedrockMarkers.add(NpcMarker.RACES);
        assertTrue(this.markers.seesStand(this.onBedrock, NpcMarker.RACES));
        this.pack.set(Version.of(7, 0, 0));
        assertFalse(this.markers.seesDisplay(this.withPack, NpcMarker.RACES));
        assertTrue(this.markers.seesDisplay(this.withPack, NpcMarker.MISSIONS));
    }

    @Test
    void thereIsOneAndOnlyForThoseWithThePack() {
        look();
        when(this.withPack.canSee(any(Entity.class))).thenReturn(true);
        look();
        hasSpawned(1);
        shown();
        verify(this.without, never()).showEntity(any(), any());
    }

    @Test
    void oneThatWasRemovedComesBack() {
        look();
        when(shown().isValid()).thenReturn(false);
        look();
        hasSpawned(2);
    }

    @Test
    void itGoesWithWhatTheFigureDoes() {
        look();
        ItemDisplay display = shown();
        this.isShown = false;
        look();
        verify(display).remove();
        look();
        hasSpawned(1);
    }

    @Test
    void itGoesWithTheLastWhoSeesIt() {
        look();
        ItemDisplay display = shown();
        when(this.world.getPlayers()).thenReturn(List.of(this.without));
        look();
        verify(display).remove();
    }

    @Test
    void itGoesWithTheFigure() {
        look();
        ItemDisplay display = shown();
        this.post.clear();
        this.post.clear();
        verify(display, times(1)).remove();
    }

    @Test
    void itMovesWithTheFigure() {
        look();
        ItemDisplay display = shown();
        when(this.figure.getLocation()).thenAnswer(call -> new Location(this.world, 5, 2, 3));
        look();
        verify(display).remove();
        hasSpawned(2);
    }

    /** At the edge of the loaded chunks nothing new would be valid. */
    @Test
    void nothingAppearsWithoutAValidFigure() {
        when(this.figure.isValid()).thenReturn(false);
        look();
        hasSpawned(0);
    }
}
