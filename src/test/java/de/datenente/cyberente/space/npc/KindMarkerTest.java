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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.npc.Npcs;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class KindMarkerTest {

    private final Npcs npcs = mock();
    private final NpcMarkers markers = mock();
    private final Mannequin npc = mock();
    private boolean isOpen = true;

    private final KindMarker listener =
            new KindMarker(this.npcs, this.markers, Npcs.BANK_KIND, NpcMarker.BANK, () -> this.isOpen);

    private void add(Entity entity) {
        EntityAddToWorldEvent event = mock();
        when(event.getEntity()).thenReturn(entity);
        this.listener.onAdd(event);
    }

    /** Whether the marker is there at the moment. */
    private BooleanSupplier added() {
        add(this.npc);
        ArgumentCaptor<BooleanSupplier> isShown = ArgumentCaptor.forClass(BooleanSupplier.class);
        verify(this.markers).above(eq(this.npc), eq(NpcMarker.BANK), isShown.capture());
        return isShown.getValue();
    }

    @Test
    void itGoesWithWhatTheNpcDoes() {
        when(this.npcs.isNpc(this.npc)).thenReturn(true);
        BooleanSupplier isShown = added();
        assertFalse(isShown.getAsBoolean());
        when(this.npcs.kindOf(this.npc)).thenReturn(Optional.of(Npcs.BANK_KIND));
        assertTrue(isShown.getAsBoolean());
        this.isOpen = false;
        assertFalse(isShown.getAsBoolean());
        this.isOpen = true;
        when(this.npcs.kindOf(this.npc)).thenReturn(Optional.of(Npcs.SERVER_KIND));
        assertFalse(isShown.getAsBoolean());
    }

    /** Its chunk was loaded again before the server has forgotten it. */
    @Test
    void oneThatComesTwiceHasOneMarker() {
        when(this.npcs.isNpc(this.npc)).thenReturn(true);
        add(this.npc);
        add(this.npc);
        verify(this.markers, times(1)).above(any(), any(), any());
    }

    @Test
    void othersHaveNone() {
        add(this.npc);
        add(mock(Pig.class));
        verifyNoInteractions(this.markers);
    }
}
