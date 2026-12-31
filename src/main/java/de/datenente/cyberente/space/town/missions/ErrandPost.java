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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.residents.ResidentRole;

/** Ducks who send each other parcels. They are always at their post. */
enum ErrandPost {
    MARKET(ResidentRole.SHOP, TownLayout.Kind.STALL, "town.mission.errand.market"),
    HARBOUR(ResidentRole.HARBOUR, TownLayout.Kind.HARBOUR, "town.mission.errand.harbour"),
    WORKSHOP(ResidentRole.WORKSHOP, TownLayout.Kind.WORKSHOP, "town.mission.errand.workshop"),
    HALL(ResidentRole.MISSIONS, TownLayout.Kind.HALL, "town.mission.errand.hall");

    private final ResidentRole role;
    private final TownLayout.Kind spot;
    private final String nameKey;

    ErrandPost(ResidentRole role, TownLayout.Kind spot, String nameKey) {
        this.role = role;
        this.spot = spot;
        this.nameKey = nameKey;
    }

    /** Who takes it there. */
    ResidentRole role() {
        return this.role;
    }

    /** Where compasses lead to. */
    TownLayout.Kind spot() {
        return this.spot;
    }

    String nameKey() {
        return this.nameKey;
    }
}
