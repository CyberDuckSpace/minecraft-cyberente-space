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
package de.datenente.cyberente.space.town.guide;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.residents.DuckActor;
import de.datenente.cyberente.space.town.residents.DuckBody;
import de.datenente.cyberente.space.town.residents.DuckSpeech;
import de.datenente.cyberente.space.town.residents.DuckWalk;
import de.datenente.cyberente.space.town.residents.Ducks;
import de.datenente.cyberente.space.town.residents.Residents;
import de.datenente.cyberente.space.town.residents.Routes;
import de.datenente.cyberente.space.town.residents.Townsfolk;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Starts and stops the {@link Tour}s, one for each player. */
final class TourGuide {

    /** At the same time on the server. */
    private static final int MOST = 8;

    /** Faster than a stroll, slower than a player. */
    private static final double SPEED = 0.15;

    private final Ducks ducks;
    private final Residents residents;
    private final Messages messages;
    private final DuckSpeech speech;
    private final Function<World, Optional<TownPlace>> towns;
    private final BooleanSupplier enabled;

    /** One walk with one player; the next one is another. */
    private static final class Walk {}

    /** Who is on a tour; whoever is taken out has had enough. */
    private final Map<UUID, Walk> guests = new ConcurrentHashMap<>();

    TourGuide(
            Ducks ducks,
            Residents residents,
            Messages messages,
            DuckSpeech speech,
            Function<World, Optional<TownPlace>> towns,
            BooleanSupplier enabled) {
        this.ducks = ducks;
        this.residents = residents;
        this.messages = messages;
        this.speech = speech;
        this.towns = towns;
        this.enabled = enabled;
    }

    /** Somebody has left the server: his Fridolin goes without a word. */
    void forget(Player player) {
        this.guests.remove(player.getUniqueId());
    }

    boolean isGuiding(Player player) {
        return this.guests.containsKey(player.getUniqueId());
    }

    /** Whether a tour can start where he is. On his thread. */
    boolean isInTown(Player player) {
        return townAt(player.getLocation()).isPresent();
    }

    private Optional<TownPlace> townAt(Location place) {
        return this.towns.apply(place.getWorld()).filter(town -> town.isInside(place));
    }

    /** On the thread of the player. */
    void start(Player player) {
        Location from = player.getLocation();
        TownPlace town = townAt(from).orElse(null);
        if (town == null) {
            this.messages.send(player, "town.guide.away");
            return;
        }
        if (isGuiding(player)) return;
        Routes routes = new Routes(town.layout());
        Spot start = nearest(town, from);
        List<Spot> stops = start == null
                ? List.of()
                : town.layout().spots(Kind.TOUR).stream()
                        .filter(stop -> routes.isReachable(start.id(), stop.id(), Routes.ON_FOOT))
                        .toList();
        if (stops.isEmpty() || this.guests.size() >= MOST) {
            say(player, "town.guide.busy");
            return;
        }
        Walk walk = new Walk();
        this.guests.put(player.getUniqueId(), walk);
        say(player, "town.guide.started");
        Location place = town.at(start).orElse(from);
        this.ducks.scheduler().runAt(place, () -> begin(player, walk, town, routes, start, stops, place));
    }

    /** On the region of the first spot. */
    private void begin(
            Player player, Walk walk, TownPlace town, Routes routes, Spot start, List<Spot> stops, Location place) {
        UUID id = player.getUniqueId();
        // Before anybody can see two of them
        this.residents.sendGuideWith(id);
        DuckBody.Person person = new DuckBody.Person(
                this.speech.name(Townsfolk.FRIDOLIN),
                Townsfolk.FRIDOLIN.look(),
                Townsfolk.FRIDOLIN.role().marker(),
                this::stop);
        DuckBody body = DuckBody.spawn(
                this.ducks, person, place, viewer -> viewer.getUniqueId().equals(id), true);
        body.appearTo(player);
        DuckWalk way = new DuckWalk(town, routes, start, place, SPEED);
        DuckActor actor = new DuckActor(this.ducks, body, way, place.getYaw());
        BooleanSupplier isWanted = () -> this.enabled.getAsBoolean() && this.guests.get(id) == walk;
        body.live(new Tour(this.messages, this.speech, player, stops, actor, isWanted), () -> end(id, walk));
    }

    private void end(UUID player, Walk walk) {
        this.guests.remove(player, walk);
        // He may already be on the next tour
        if (!this.guests.containsKey(player)) this.residents.bringGuideBack(player);
    }

    /** On the thread of the player; he disappears a moment later. */
    void stop(Player player) {
        if (this.guests.remove(player.getUniqueId()) != null) this.messages.send(player, "town.guide.stopped");
    }

    private void say(Player player, String key) {
        this.speech.say(player, Townsfolk.FRIDOLIN, this.messages.text(key));
    }

    /** Of those one can walk to. */
    private static Spot nearest(TownPlace town, Location from) {
        return town.layout().spots().stream()
                .filter(spot -> spot.kind().isOnWays() && spot.kind() != Kind.HOME && spot.kind() != Kind.SWIM)
                .min(Comparator.comparingDouble(
                        spot -> town.at(spot).map(from::distanceSquared).orElse(Double.MAX_VALUE)))
                .orElse(null);
    }
}
