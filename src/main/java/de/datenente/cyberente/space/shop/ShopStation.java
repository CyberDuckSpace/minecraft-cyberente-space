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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.World;

/**
 * Where goods can be sold and bought, as in {@code shop.json}: the main station, the station of a planet or one side base.
 * A new {@link Planet} is here by itself.
 *
 * @param id in the file and in {@code /npc create}; that of a side base is its name, see {@link BaseDirectory#baseId}
 */
record ShopStation(String id) {

    /** For a group: at every station. For somebody of the shop: everything there is. */
    static final ShopStation EVERYWHERE = new ShopStation("all");

    /**
     * The Space Station. Its id stays as it was: it is in every {@code shop.json} and on the NPCs that admins have placed. People
     * read and type {@link #word}.
     */
    static final ShopStation LOBBY = new ShopStation("lobby");

    private static final String LOBBY_WORD = "space_station";

    /** Only for groups: files up to 1.3 had it for shopkeepers in other worlds. Those have everything now. */
    static final ShopStation OTHER = new ShopStation("other");

    /** The market of the ducks. */
    static final ShopStation TOWN = new ShopStation("quakenburg");

    /** The places with somebody who sells, in the order of the menus. */
    static final List<ShopStation> MAIN = Stream.of(
                    Stream.of(LOBBY), Arrays.stream(Planet.values()).map(ShopStation::of), Stream.of(TOWN))
            .flatMap(stations -> stations)
            .toList();

    static ShopStation of(Planet planet) {
        return new ShopStation(planet.id());
    }

    /** The main station of the world; {@link #EVERYWHERE} in a world without one. */
    static ShopStation of(World world) {
        if (LobbyGenerator.isLobby(world)) return LOBBY;
        return Planet.of(world).map(ShopStation::of).orElse(EVERYWHERE);
    }

    /** The one with this id or word, also a side base that is not built, by the names there are. */
    static Optional<ShopStation> byId(String id) {
        return Stream.concat(MAIN.stream(), Stream.of(EVERYWHERE, OTHER))
                .filter(station -> station.isCalled(id))
                .findFirst()
                .or(() -> BaseDirectory.planetOf(id).map(planet -> new ShopStation(id)));
    }

    /** What admins read and type, in commands and in the file. */
    String word() {
        return equals(LOBBY) ? LOBBY_WORD : this.id;
    }

    /** Whether somebody means this one: by its word, or by its id as before. */
    boolean isCalled(String name) {
        return this.id.equals(name) || word().equals(name);
    }

    /** The planet of a side base. */
    Optional<ShopStation> planet() {
        return BaseDirectory.planetOf(this.id).map(ShopStation::of);
    }

    String nameKey() {
        if (equals(EVERYWHERE)) return "shop.station.all";
        if (equals(OTHER)) return "shop.station.other";
        if (equals(TOWN)) return "town.goods.place";
        return equals(LOBBY) ? "warp.space-station" : "warp." + this.id + "-station";
    }
}
