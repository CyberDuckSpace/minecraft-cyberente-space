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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.npc.NpcMarker;
import java.util.Optional;

/** What a duck of the town does for players. Those with a role have a marker over their head. */
public enum ResidentRole {
    /** Only lives there. */
    CITIZEN,
    /** Sells at the market. */
    SHOP(NpcMarker.SHOP),
    /** The mayor, who hands out the missions. */
    MISSIONS(NpcMarker.MISSIONS),
    /** The inventor. */
    WORKSHOP(NpcMarker.WORKSHOP),
    /** Opens the bank. */
    BANK(NpcMarker.BANK),
    HARBOUR(NpcMarker.HARBOUR),
    /** Shows the town. */
    GUIDE(NpcMarker.GUIDE);

    private final Optional<NpcMarker> marker;

    ResidentRole() {
        this.marker = Optional.empty();
    }

    ResidentRole(NpcMarker marker) {
        this.marker = Optional.of(marker);
    }

    /** What floats over the head; empty without anything. */
    public Optional<NpcMarker> marker() {
        return this.marker;
    }
}
