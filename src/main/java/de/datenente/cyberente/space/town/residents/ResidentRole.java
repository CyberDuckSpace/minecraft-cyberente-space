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

import java.util.Locale;
import java.util.Optional;

/** What a duck of the town does for players. Those with a role have a marker over their head. */
public enum ResidentRole {
    /** Only lives there. */
    CITIZEN,
    /** Sells at the market. */
    SHOP,
    /** The mayor, who hands out the missions. */
    MISSIONS,
    /** The inventor. */
    WORKSHOP,
    /** Opens the bank. */
    BANK,
    HARBOUR,
    /** Shows the town. */
    GUIDE;

    /** The marker over the head: {@code cyberente:town/marker/<name>} in the resource pack; empty without one. */
    public Optional<String> marker() {
        return this == CITIZEN ? Optional.empty() : Optional.of(name().toLowerCase(Locale.ROOT));
    }
}
