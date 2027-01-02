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
package de.datenente.cyberente.space.bases.own;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.warps.WarpGroups;
import de.datenente.cyberente.warps.FixedWarp;
import de.datenente.cyberente.warps.WarpGroup;
import de.datenente.cyberente.warps.Warps;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The warps of the own bases. One that is not wanted any more stays there and leads nowhere, so nobody sees it. */
public final class OwnBaseWarps {

    private final Messages messages;
    private final Warps warps;
    private final OwnBases bases;
    private final BaseSight sight;
    private final Predicate<Planet> enabled;

    /** The ids of those that are there already. */
    private final Set<String> added = ConcurrentHashMap.newKeySet();

    /** @param enabled whether the warps of a planet are open */
    public OwnBaseWarps(Messages messages, Warps warps, OwnBases bases, BaseSight sight, Predicate<Planet> enabled) {
        this.messages = messages;
        this.warps = warps;
        this.bases = bases;
        this.sight = sight;
        this.enabled = enabled;
    }

    /** Adds what is missing. From any thread. */
    public void refresh() {
        this.bases
                .all()
                .filter(found ->
                        found.base().hasWarp() && this.added.add(found.base().id()))
                .forEach(this::add);
    }

    private void add(OwnBases.Found found) {
        OwnBase base = found.base();
        WarpGroup group = Planet.of(found.world())
                .map(planet -> WarpGroups.of(this.messages, planet))
                .orElse(null);
        this.warps.add(
                new FixedWarp(base.id(), Component.text(base.name()), Material.LODESTONE, () -> place(base.id()), group)
                        .onlyFor(player -> isKnown(player, base.id())));
    }

    /** From any thread. */
    private boolean isKnown(Player player, String id) {
        return places(id)
                .anyMatch(found -> this.sight.isKnown(player, BaseDirectory.official(found.world(), found.base())));
    }

    /** In the first world with this base. */
    private Optional<Location> place(String id) {
        return places(id).map(found -> found.base().place(found.world())).findFirst();
    }

    private Stream<OwnBases.Found> places(String id) {
        return this.bases
                .all()
                .filter(found -> found.base().id().equals(id) && found.base().hasWarp())
                .filter(found -> Planet.of(found.world()).filter(this.enabled).isPresent());
    }
}
