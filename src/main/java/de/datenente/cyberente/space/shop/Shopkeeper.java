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

import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.StationNpc;
import de.datenente.cyberente.space.npc.StationNpcs;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * Somebody of the shop: one in every lobby and every finished station, and those admins place with
 * {@code /npc create <kind>}. Nova sells, Vega buys.
 */
final class Shopkeeper implements Listener {

    /** Never change them: placed NPCs would lose what they do. */
    static final String SELLS = "shop";

    static final String BUYS = "sell";

    /**
     * Where somebody stands in each kind of station.
     *
     * @param moon empty until it is finished; the same for {@code mars}
     */
    record Places(
            Function<World, Location> lobby,
            Function<World, Optional<Location>> moon,
            Function<World, Optional<Location>> mars) {}

    private final StationNpc npc;
    private final Places places;

    /**
     * @param kind see {@link #SELLS}
     * @param enabled whether she stands in the stations at the moment
     * @param onClick opens her window, or says that she is not there
     */
    Shopkeeper(
            StationNpcs npcs,
            Npcs core,
            String kind,
            NpcPerson person,
            Places places,
            BooleanSupplier enabled,
            Consumer<Player> onClick) {
        this.npc = npcs.add(person, enabled, onClick);
        this.places = places;
        npcs.offer(this.npc, core, kind);
    }

    /** Takes her place in every station, as soon as it is finished. */
    void moveIn(MoonStation station, LandingPads pads) {
        station.onReady(world -> this.places.moon().apply(world).ifPresent(this.npc::standAt));
        pads.onReady(world -> this.places.mars().apply(world).ifPresent(this.npc::standAt));
    }

    /** A lobby comes as a whole, so her place is there at once. */
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (LobbyGenerator.isLobby(world)) this.npc.standAt(this.places.lobby().apply(world));
    }

    /** Whether the player is with the one of a station. On his thread. */
    boolean isNear(Player player) {
        return this.npc.isNear(player);
    }

    /** The stations on this server she has a place in. From any thread. */
    Stream<ShopStation> stations() {
        return this.npc.worlds().stream().map(ShopStation::of).distinct();
    }
}
