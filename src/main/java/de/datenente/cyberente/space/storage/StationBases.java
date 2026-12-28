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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;

/** The stations with a storage on this server, and which blocks open it. From any thread. */
public final class StationBases {

    private final StationZone zone;
    private final Messages messages;

    public StationBases(StationZone zone, Messages messages) {
        this.zone = zone;
        this.messages = messages;
    }

    /** All finished stations of the loaded worlds. */
    public List<StationBase> all() {
        return Bukkit.getWorlds().stream().flatMap(world -> of(world).stream()).toList();
    }

    /** The station of a world. Other worlds have no protected zone. */
    public Optional<StationBase> of(World world) {
        if (!this.zone.hasBuildings(world)) return Optional.empty();
        return Optional.of(new StationBase(world.getKey().asString(), name(world)));
    }

    /** By its id, also if it is not on this server. */
    public StationBase find(String id) {
        return all().stream().filter(base -> base.id().equals(id)).findFirst().orElseGet(() -> missing(id));
    }

    /** A base that is not on this server, e.g. because its world is not loaded. */
    public static StationBase missing(String id) {
        return new StationBase(id, Component.text(id.substring(id.indexOf(':') + 1)));
    }

    private Component name(World world) {
        boolean moon = MoonRules.isMoon(world);
        Component name = this.messages.text(moon ? "warp.moon-station" : "warp.mars-station");
        boolean several = Bukkit.getWorlds().stream()
                .anyMatch(other ->
                        !other.equals(world) && MoonRules.isMoon(other) == moon && this.zone.hasBuildings(other));
        return several ? this.messages.text("storage.base.of-world", name, world.getName()) : name;
    }

    /** A chest the station was built with; one that a player has put there is just a chest. */
    boolean isStorageChest(Block block) {
        return this.zone.isBuiltOf(block);
    }

    public boolean isInStation(Block block) {
        return this.zone.isProtected(block);
    }
}
