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

import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.npc.NpcJob;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.StationNpc;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.planets.PlanetStation;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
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
final class Shopkeeper implements Listener, NpcJob {

    /** Never change them: placed NPCs would lose what they do. */
    static final String SELLS = "shop";

    static final String BUYS = "sell";

    /** The goods of the station she stands in. */
    private static final String NO_TARGET = "";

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
    private final NpcKind kind;
    private final Places places;

    private final ShopStations stations;
    private final OfferMenu offers;
    private final BiConsumer<Player, ShopStation> onClick;

    /**
     * @param kind see {@link #SELLS}
     * @param enabled whether she stands in the stations at the moment
     * @param stations what admins can choose for those they place
     * @param offers where they do it
     * @param onClick opens her window with the goods of a station, or says that she is not there
     */
    Shopkeeper(
            StationNpcs npcs,
            Npcs core,
            String kind,
            NpcPerson person,
            Places places,
            BooleanSupplier enabled,
            ShopStations stations,
            OfferMenu offers,
            BiConsumer<Player, ShopStation> onClick) {
        this.places = places;
        this.stations = stations;
        this.offers = offers;
        this.onClick = onClick;
        this.npc = npcs.add(person, enabled, player -> click(player, NO_TARGET));
        this.kind = npcs.offer(this.npc, core, kind, this);
    }

    /** For those that admins place. */
    NpcKind kind() {
        return this.kind;
    }

    // region Goods
    @Override
    public List<String> targets() {
        return this.stations.targets();
    }

    @Override
    public Optional<String> findTarget(String typed) {
        return this.stations.findTarget(typed);
    }

    @Override
    public void click(Player player, String target) {
        this.onClick.accept(player, this.stations.of(target, player.getLocation()));
    }

    @Override
    public void choose(Player player, String target, BiPredicate<Player, String> change) {
        this.offers.open(player, this.npc.name(), target, change);
    }
    // endregion

    /** Takes her place in every station, as soon as it is finished. */
    void moveIn(MoonStation station, LandingPads pads) {
        station.onReady(world -> this.places.moon().apply(world).ifPresent(this.npc::standAt));
        pads.onReady(world -> this.places.mars().apply(world).ifPresent(this.npc::standAt));
    }

    /** @param place empty until the station is finished */
    void moveIn(PlanetStation station, Function<World, Optional<Location>> place) {
        station.onReady(world -> place.apply(world).ifPresent(this.npc::standAt));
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
