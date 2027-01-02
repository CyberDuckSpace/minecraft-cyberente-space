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
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.BaseSight;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.bases.own.OwnBase;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.StationZone;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** The stations with a storage on this server, and which blocks open it. From any thread. */
public final class StationBases {

    /** Between the key of the world and the id of a side base. */
    private static final char SIDE_BASE = '/';

    private final StationZone zone;
    private final Messages messages;
    private final BaseDirectory directory;
    private final PlacedThings things;
    private final BaseSight sight;

    public StationBases(
            StationZone zone, Messages messages, BaseDirectory directory, PlacedThings things, BaseSight sight) {
        this.zone = zone;
        this.messages = messages;
        this.directory = directory;
        this.things = things;
        this.sight = sight;
    }

    /** All finished stations of the loaded worlds, the side bases that players have found and the own bases of admins. */
    public List<StationBase> all() {
        return Bukkit.getWorlds().stream()
                .flatMap(world -> Stream.concat(
                        of(world).stream(),
                        Stream.concat(this.directory.sideBases(world).stream(), this.directory.ownBases(world).stream())
                                .filter(OfficialBase::isFound)
                                .map(StationBases::sideBase)))
                .toList();
    }

    /** The same without those the player has to find first. */
    public List<StationBase> all(Player player) {
        List<String> known = this.directory.all().stream()
                .filter(base -> this.sight.isKnown(player, base))
                .map(StationBases::idOf)
                .toList();
        return all().stream().filter(base -> known.contains(base.id())).toList();
    }

    /** The base this block is in: a side base or one of an admin, otherwise the main station of the world. */
    public Optional<StationBase> at(Block block) {
        return this.directory.baseAt(block).map(StationBases::sideBase).or(() -> of(block.getWorld()));
    }

    /** The same, but only in the buildings and the ground around them: empty out in the world and in the town. */
    Optional<StationBase> around(Block block) {
        return this.directory
                .baseAt(block)
                .map(StationBases::sideBase)
                .or(() -> this.zone
                        .stationAt(block)
                        .filter(station -> station.site() == null)
                        .flatMap(station -> of(block.getWorld())));
    }

    /** Their storage belongs to the world and the name. */
    private static StationBase sideBase(OfficialBase base) {
        return new StationBase(idOf(base), base.name());
    }

    private static String idOf(OfficialBase base) {
        String world = base.place().getWorld().getKey().asString();
        return base.kind() == OfficialBase.Kind.MAIN ? world : world + SIDE_BASE + base.id();
    }

    /** The main station of a world. Other worlds have none. */
    public Optional<StationBase> of(World world) {
        if (!this.zone.hasMainStation(world)) return Optional.empty();
        return Optional.of(new StationBase(world.getKey().asString(), name(world)));
    }

    /** Where somebody arrives at it; empty if it is not on this server. */
    public Optional<Location> place(StationBase base) {
        return this.directory.all().stream()
                .filter(official -> idOf(official).equals(base.id()))
                .map(OfficialBase::place)
                .findFirst();
    }

    /** By its id, also if it is not on this server. */
    public StationBase find(String id) {
        return all().stream().filter(base -> base.id().equals(id)).findFirst().orElseGet(() -> missing(id));
    }

    /** The one an admin means with this name, also a side base nobody has found yet: first one in this world. */
    Optional<StationBase> named(String name, World here) {
        return this.directory
                .find(name, here)
                .flatMap(base -> base.kind() == OfficialBase.Kind.MAIN
                        ? of(base.place().getWorld())
                        : Optional.of(sideBase(base)));
    }

    /** What can be typed for {@link #named}. */
    List<String> names() {
        return this.directory.names();
    }

    /** A base that is not on this server, e.g. because its world is not loaded. */
    StationBase missing(String id) {
        String place = id.substring(id.indexOf(SIDE_BASE) + 1);
        if (BaseDirectory.isSideBase(place) || OwnBase.isOne(place))
            return new StationBase(id, this.directory.nameOf(place));
        return new StationBase(id, Component.text(id.substring(id.indexOf(':') + 1)));
    }

    private Component name(World world) {
        Planet planet = Planet.of(world).orElse(Planet.MARS);
        Component name = this.messages.text(planet.stationKey());
        boolean several = Bukkit.getWorlds().stream()
                .anyMatch(other -> !other.equals(world)
                        && Planet.of(other).filter(planet::equals).isPresent()
                        && this.zone.hasMainStation(other));
        return several ? this.messages.text("storage.base.of-world", name, world.getName()) : name;
    }

    /**
     * A chest of any kind the station was built with, or the one for all that an admin has added to a base. One that a player
     * has put there is just a chest.
     */
    public boolean isStorageChest(Block block) {
        return this.zone.isBuiltOf(block)
                || this.things.has(PlacedThings.Kind.STATION_CHEST, block)
                        && around(block).isPresent();
    }

    /** Whether the base may be gone one day although its chests stay. */
    boolean canBeDeleted(StationBase base) {
        return OwnBase.isOne(base.id().substring(base.id().indexOf(SIDE_BASE) + 1));
    }

    /** Where a station was built with a chest, whatever stands there now. */
    public List<Block> chestPlaces(World world) {
        return this.zone.chestPlaces(world);
    }

    /** The same for the chests of all players. */
    public List<Block> stationChestPlaces(World world) {
        return Stream.concat(
                        chestPlaces(world).stream(),
                        this.things.in(world, PlacedThings.Kind.STATION_CHEST).stream()
                                .filter(chest -> around(chest).isPresent()))
                .toList();
    }

    public boolean isInStation(Block block) {
        return this.zone.isProtected(block);
    }

    /** See {@link StationZone#mayBuild}. */
    boolean mayBuild(Player player) {
        return this.zone.mayBuild(player);
    }
}
