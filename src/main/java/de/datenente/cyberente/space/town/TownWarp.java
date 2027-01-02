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
package de.datenente.cyberente.space.town;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.warps.WarpGroups;
import de.datenente.cyberente.warps.FixedWarp;
import de.datenente.cyberente.warps.Warps;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.Material;

/** The warp into the town, as long as there is one and it is switched on. */
final class TownWarp {

    private final Towns towns;
    private final BooleanSupplier enabled;

    TownWarp(Towns towns, BooleanSupplier enabled) {
        this.towns = towns;
        this.enabled = enabled;
    }

    void addTo(Warps warps, Messages messages, BaseSight sight) {
        warps.add(new FixedWarp(
                        Towns.ID,
                        messages.text("warp.quakenburg"),
                        Material.LILY_PAD,
                        this::arrival,
                        WarpGroups.of(messages, Planet.EARTH))
                .onlyFor(player -> base(messages)
                        .filter(town -> sight.isKnown(player, town))
                        .isPresent()));
    }

    /** The town as a base for {@code /bases}, as long as the warp is there. From any thread. */
    Optional<OfficialBase> base(Messages messages) {
        return arrival()
                .map(place -> new OfficialBase(
                        Towns.ID, messages.text("warp.quakenburg"), OfficialBase.Kind.TOWN, place, true));
    }

    /** From any thread. */
    private Optional<Location> arrival() {
        if (!this.enabled.getAsBoolean()) return Optional.empty();
        return this.towns
                .first()
                .flatMap(town -> town.layout().spot(TownBlueprint.ARRIVAL).flatMap(town::at));
    }
}
