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
package de.datenente.cyberente.space.vehicles.controls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DriverControlsTest {

    private static final OwnControls OWN = OwnControls.USUAL.with(ControlGroup.CAR, VehicleInput.JUMP, null);

    private final TaskScheduler scheduler = mock(TaskScheduler.class);
    private final Player player = mock(Player.class);
    private final CompletableFuture<OwnControls> loaded = new CompletableFuture<>();
    private final List<CompletableFuture<Void>> saves = new ArrayList<>();
    private final List<OwnControls> saved = new ArrayList<>();
    private final ControlStyle style = mock(ControlStyle.class);

    private final DriverControls controls = new DriverControls(
            this.scheduler,
            TestMessages.bundled(),
            id -> this.loaded,
            (id, own) -> {
                this.saved.add(own);
                this.saves.add(new CompletableFuture<>());
                return this.saves.getLast();
            },
            this.style);

    @BeforeEach
    void join() {
        when(this.player.getUniqueId()).thenReturn(new UUID(0, 1));
        when(this.scheduler.runOn(any(), any(), any())).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
        this.controls.onJoin(new PlayerJoinEvent(this.player, Component.empty()));
    }

    @Test
    void nothingIsReplacedBeforeItIsLoaded() {
        this.controls.change(this.player, OWN);
        assertEquals(List.of(), this.saved);
        assertEquals(OwnControls.USUAL, this.controls.of(this.player));
    }

    @Test
    void whatIsLoadedCountsAtOnce() {
        this.loaded.complete(OWN);
        assertEquals(OWN, this.controls.of(this.player));
        verify(this.style, never()).takeOverOneItem(any());
    }

    /** From before the style was a setting of its own. */
    @Test
    void theSinglePictureIsTakenOverOnce() {
        this.loaded.complete(OwnControls.read("one-item;CAR.JUMP="));
        verify(this.style).takeOverOneItem(this.player);
        assertEquals(List.of(OWN), this.saved);
        assertEquals(OWN, this.controls.of(this.player));
    }

    @Test
    void theLastChangeIsSavedLast() {
        this.loaded.complete(OwnControls.USUAL);
        this.controls.change(this.player, OWN);
        this.controls.change(this.player, OwnControls.USUAL);
        assertEquals(List.of(OWN), this.saved);
        this.saves.getFirst().completeExceptionally(new IllegalStateException());
        assertEquals(List.of(OWN, OwnControls.USUAL), this.saved);
    }
}
