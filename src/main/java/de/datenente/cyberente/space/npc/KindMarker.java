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

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.npc.Npcs;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Lets an {@link NpcMarker} float over all NPCs of {@code /npc} that are of one kind, also one of Core. For those without a {@link
 * StationNpc}; {@link StationNpcs#offer} does it for the others. Register it before the first world is loaded.
 */
public final class KindMarker implements Listener {

    private final Npcs npcs;
    private final NpcMarkers markers;
    private final String kind;
    private final NpcMarker marker;
    private final BooleanSupplier isOpen;
    private final Set<Entity> lookedAfter = StationNpcs.figures();

    /** @param isOpen whether the kind does something for players at the moment; asked again and again, from any thread */
    public KindMarker(Npcs npcs, NpcMarkers markers, String kind, NpcMarker marker, BooleanSupplier isOpen) {
        this.npcs = npcs;
        this.markers = markers;
        this.kind = kind;
        this.marker = marker;
        this.isOpen = isOpen;
    }

    /** What an NPC does can change later, so all of them are looked after. */
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mannequin npc)) return;
        if (!this.npcs.isNpc(npc) || !this.lookedAfter.add(npc)) return;
        this.markers.above(npc, this.marker, () -> isShown(npc));
    }

    private boolean isShown(Mannequin npc) {
        return this.isOpen.getAsBoolean()
                && this.npcs.kindOf(npc).filter(this.kind::equals).isPresent();
    }
}
