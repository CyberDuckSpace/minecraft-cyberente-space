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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;

/**
 * Everybody who lives in the towns. A duck is there while its house is loaded and the feature is on; if it is gone, because its
 * chunk was unloaded or somebody removed it, it comes again from its house. There is never a second one.
 */
public final class Residents implements Listener {

    private static final long KEEP_TICKS = 20;
    private static final int CHUNK_BITS = 4;

    /** A duck of a town and where it belongs. */
    private static final class Place {

        private final Townsfolk who;
        private final Spot home;
        private volatile Resident present;

        Place(Townsfolk who, Spot home) {
            this.who = who;
            this.home = home;
        }

        Optional<Resident> present() {
            return Optional.ofNullable(this.present)
                    .filter(resident -> !resident.body().isGone());
        }
    }

    private record Town(TownPlace place, Routes routes, FreeSpots spots, List<Place> places) {}

    private final Ducks ducks;
    private final RoleActions actions;
    private final DuckSpeech speech;
    private final BooleanSupplier enabled;
    private final Map<UUID, Town> towns = new ConcurrentHashMap<>();

    /** Fridolin is not at his place for them: he walks with them. */
    private final Set<UUID> guided = ConcurrentHashMap.newKeySet();

    /** @param enabled whether they are there at the moment; asked again and again */
    public Residents(Ducks ducks, RoleActions actions, DuckSpeech speech, BooleanSupplier enabled) {
        this.ducks = ducks;
        this.actions = actions;
        this.speech = speech;
        this.enabled = enabled;
    }

    /** Once. */
    public void start() {
        scheduler().runGlobalTimer(task -> this.towns.values().forEach(this::keep), KEEP_TICKS, KEEP_TICKS);
    }

    private TaskScheduler scheduler() {
        return this.ducks.scheduler();
    }

    /** They move into a finished town. */
    public void moveInto(TownPlace place) {
        Map<Townsfolk, Spot> homes = Homes.of(place.layout());
        List<Place> places = homes.entrySet().stream()
                .map(home -> new Place(home.getKey(), home.getValue()))
                .toList();
        Town before = this.towns.put(
                place.world(),
                new Town(place, new Routes(place.layout()), new FreeSpots(place.layout(), homes), places));
        if (before != null) leave(before);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.towns.remove(event.getWorld().getUID());
    }

    // region Presence
    private void keep(Town town) {
        if (!this.enabled.getAsBoolean()) {
            leave(town);
            return;
        }
        for (Place place : town.places()) {
            if (place.present().isPresent()) continue;
            town.place()
                    .at(place.home)
                    .filter(Residents::isLoaded)
                    .ifPresent(home -> scheduler().runAt(home, () -> bring(town, place, home)));
        }
    }

    private static void leave(Town town) {
        for (Place place : town.places()) {
            place.present().ifPresent(resident -> resident.body().remove());
        }
    }

    /** On the region of its home. */
    private void bring(Town town, Place place, Location home) {
        // Meanwhile another town may have taken its place
        boolean isCurrent = this.towns.get(home.getWorld().getUID()) == town;
        if (!isCurrent || !this.enabled.getAsBoolean() || place.present().isPresent() || !isOpen(home)) return;
        Townsfolk who = place.who;
        DuckBody.Person person = new DuckBody.Person(
                this.speech.label(who), who.look(), who.role().marker(), player -> click(player, place));
        DuckBody body = DuckBody.spawn(this.ducks, person, home, player -> isThereFor(player, who), false);
        DuckWalk walk = new DuckWalk(town.place(), town.routes(), place.home, home, DuckWalk.STROLL);
        Resident resident = new Resident(
                who,
                place.home,
                town.spots(),
                spot -> town.place().at(spot).filter(Residents::isOpen).isPresent(),
                this.ducks,
                new DuckActor(this.ducks, body, walk, home.getYaw()),
                (x, near, z) -> Footing.at(home.getWorld(), x, near, z));
        place.present = resident;
        body.live(resident, resident::end);
    }

    static boolean isLoaded(Location place) {
        return place.getWorld().isChunkLoaded(place.getBlockX() >> CHUNK_BITS, place.getBlockZ() >> CHUNK_BITS);
    }

    /** Whether something can be there: at the edge of the loaded chunks a new entity would not be valid. */
    static boolean isOpen(Location place) {
        return isLoaded(place)
                && Bukkit.isOwnedByCurrentRegion(place)
                && place.getChunk().getLoadLevel() == Chunk.LoadLevel.ENTITY_TICKING;
    }
    // endregion

    // region Clicks
    private void click(Player player, Place place) {
        Location from = player.getLocation();
        place.present()
                .ifPresent(
                        resident -> scheduler().runOn(resident.body().carrier(), () -> resident.listenTo(from), null));
        if (!this.actions.run(place.who.role(), player)) this.speech.chat(player, place.who);
    }
    // endregion

    // region Fridolin on a tour
    private boolean isThereFor(Player player, Townsfolk who) {
        return who != Townsfolk.FRIDOLIN || !this.guided.contains(player.getUniqueId());
    }

    /** From now on he is not at his place for this player. */
    public void sendGuideWith(UUID player) {
        this.guided.add(player);
    }

    /** He is back at his place. From any thread. */
    public void bringGuideBack(UUID id) {
        this.guided.remove(id);
        Player player = Bukkit.getPlayer(id);
        if (player == null) return;
        where(Townsfolk.FRIDOLIN)
                .forEach(resident -> scheduler()
                        .runOn(resident.body().carrier(), () -> resident.body().appearTo(player), null));
    }

    private Stream<Resident> where(Townsfolk who) {
        return this.towns.values().stream()
                .flatMap(town -> town.places().stream())
                .filter(place -> place.who == who)
                .flatMap(place -> place.present().stream());
    }
    // endregion
}
