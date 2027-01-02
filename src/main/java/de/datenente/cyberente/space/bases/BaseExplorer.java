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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.bases.discovery.Discoveries;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** All bases that can be found, whoever knows them, and who has come to which one. From any thread. */
public final class BaseExplorer {

    private final BaseDirectory directory;
    private final KnownBases bases;
    private final List<TownBase> towns;
    private final Discoveries discoveries;

    BaseExplorer(BaseDirectory directory, KnownBases bases, List<TownBase> towns, Discoveries discoveries) {
        this.directory = directory;
        this.bases = bases;
        this.towns = List.copyOf(towns);
        this.discoveries = discoveries;
    }

    /** Whether bases have to be found at all. */
    public boolean isOn() {
        return this.discoveries.isOn();
    }

    /** All that are there and switched on. */
    public List<OfficialBase> all() {
        return this.bases.existing().toList();
    }

    /** Whether this is what players type for the base. */
    public boolean isCalled(OfficialBase base, String word) {
        return KnownBases.names(base).contains(word);
    }

    /** The one somebody at this place is in, except for main stations. On the region of the place. */
    public Optional<OfficialBase> at(Location place) {
        return this.towns.stream()
                .flatMap(town -> town.at(place).stream())
                .findFirst()
                .or(() -> this.directory.visitedAt(place))
                .filter(this.bases::isOpen);
    }

    /** Whether the player has really been there or knows it from before. */
    public boolean hasFound(Player player, OfficialBase base) {
        return this.discoveries.hasFound(player, base);
    }

    /** From now on the player knows it. */
    public void reveal(UUID player, OfficialBase base) {
        this.discoveries.find(player, base);
    }
}
