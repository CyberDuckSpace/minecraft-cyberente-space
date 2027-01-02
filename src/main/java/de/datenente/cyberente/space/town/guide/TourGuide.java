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
import de.datenente.cyberente.space.tour.TourMemory;
import de.datenente.cyberente.space.tour.Tours;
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
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** Starts and stops the {@link Tour}s, one for each player. */
final class TourGuide implements Tours<TourStop> {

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
    private final TourMemory<TourStop> memory = new TourMemory<>("town_tour", List.of(TourStop.values()));
    private Consumer<Player> onClick = player -> {};
    private Consumer<Player> onHit = player -> {};

    /** One walk with one player; the next one is another. */
    private static final class Walk {

        /** The stop he does not want to see; from any thread. */
        private volatile @Nullable String skipped;
    }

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

    TourMemory<TourStop> memory() {
        return this.memory;
    }

    /** While the plugin is being enabled: what happens when a guest clicks or hits the Fridolin who guides him. */
    void onClick(Consumer<Player> clicked, Consumer<Player> hit) {
        this.onClick = clicked;
        this.onHit = hit;
    }

    /** Somebody has left the server: his Fridolin goes without a word. */
    void forget(Player player) {
        this.guests.remove(player.getUniqueId());
    }

    @Override
    public boolean isGuiding(Player player) {
        return this.guests.containsKey(player.getUniqueId());
    }

    /** Whether a tour can start where he is. On his thread. */
    boolean isInTown(Player player) {
        return townAt(player.getLocation()).isPresent();
    }

    private Optional<TownPlace> townAt(Location place) {
        return this.towns.apply(place.getWorld()).filter(town -> town.isInside(place));
    }

    @Override
    public void start(Player player, @Nullable TourStop first) {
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
                : from(
                        first,
                        town.layout().spots(Kind.TOUR).stream()
                                .filter(stop -> routes.isReachable(start.id(), stop.id(), Routes.ON_FOOT))
                                .toList());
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

    /** All of them if the first one is not among them. */
    static List<Spot> from(@Nullable TourStop first, List<Spot> stops) {
        for (int i = 0; first != null && i < stops.size(); i++) {
            if (stops.get(i).id().equals(first.id())) return stops.subList(i, stops.size());
        }
        return stops;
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
                this.onClick,
                this.onHit);
        DuckBody body = DuckBody.spawn(
                this.ducks, person, place, viewer -> viewer.getUniqueId().equals(id), true);
        body.appearTo(player);
        DuckWalk way = new DuckWalk(town, routes, start, place, SPEED);
        DuckActor actor = new DuckActor(this.ducks, body, way, place.getYaw());
        BooleanSupplier isWanted = () -> this.enabled.getAsBoolean() && this.guests.get(id) == walk;
        body.live(
                new Tour(this.messages, this.speech, player, stops, actor, isWanted, wishes(player, walk)),
                () -> end(id, walk));
    }

    private Tour.Wishes wishes(Player player, Walk walk) {
        return new Tour.Wishes() {
            @Override
            public boolean skips(Spot stop) {
                return stop.id().equals(walk.skipped);
            }

            @Override
            public void setsOutFor(Spot stop) {
                onHisThread(() -> TourGuide.this.memory.setNext(player, stop.id()));
            }

            @Override
            public void finishes() {
                onHisThread(() -> TourGuide.this.memory.finish(player));
            }

            private void onHisThread(Runnable write) {
                TourGuide.this.ducks.scheduler().runOn(player, write, null);
            }
        };
    }

    private void end(UUID player, Walk walk) {
        this.guests.remove(player, walk);
        // He may already be on the next tour
        if (!this.guests.containsKey(player)) this.residents.bringGuideBack(player);
    }

    @Override
    public void skip(Player player, TourStop stop) {
        Walk walk = this.guests.get(player.getUniqueId());
        if (walk == null || this.memory.next(player).filter(stop::equals).isEmpty()) return;
        walk.skipped = stop.id();
        say(player, "town.guide.skipped");
    }

    /** He disappears a moment later. */
    @Override
    public void stop(Player player) {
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
