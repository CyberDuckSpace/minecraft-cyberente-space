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

import de.datenente.cyberente.space.moon.station.PadBuilder;
import de.datenente.cyberente.space.moon.station.StationMarker;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.World;

/** Puts a charging pad in front of the workshop, where {@link TownBlueprint#padFloors} says: once in each finished town. */
public final class TownPad {

    private final PadBuilder builder;
    private final Towns towns;
    private final Supplier<TownBlueprint> blueprint;
    private final BooleanSupplier enabled;
    private final StationMarker marker = new StationMarker("quakenburg_charging_pad");

    /** Worlds in which it is being built. */
    private final Set<UUID> working = new HashSet<>();

    /** @param enabled while it is off nothing is built */
    public TownPad(PadBuilder builder, Towns towns, Supplier<TownBlueprint> blueprint, BooleanSupplier enabled) {
        this.builder = builder;
        this.towns = towns;
        this.blueprint = blueprint;
        this.enabled = enabled;
        towns.onReady(this::start);
    }

    /** It was switched on. On the global region. */
    public void buildMissing() {
        Bukkit.getWorlds().stream()
                .flatMap(world -> this.towns.in(world).stream())
                .forEach(this::start);
    }

    private void start(TownPlace town) {
        World world = Bukkit.getWorld(town.world());
        if (world == null
                || !this.enabled.getAsBoolean()
                || this.marker.read(world).isPresent()) return;
        if (!this.working.add(town.world())) return;
        TownBlueprint drawn = this.blueprint.get();
        PadBuilder.Building building =
                new PadBuilder.Building("the town", town.middle(), drawn.blocks(), drawn.padFloors());
        StationSite site = new StationSite(town.middle().x(), town.middle().z(), false);
        Entry entry = new Entry(site, town.middle().y(), true);
        this.builder
                .build(world, building, () -> this.marker.write(world, entry))
                .thenRun(() -> this.working.remove(town.world()));
    }
}
