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
package de.datenente.cyberente.space.race.run;

import de.datenente.cyberente.space.payments.Cashier.Outcome;
import de.datenente.cyberente.space.race.room.RaceRoom.Member;
import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.race.track.TrackBlueprint;
import de.datenente.cyberente.space.race.track.TrackPlan;
import de.datenente.cyberente.space.race.world.TrackSite;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * All races that have been started on this server: takes the stakes, builds the track, lets them drive and takes the track
 * away. From any thread.
 */
public final class Races {

    private final RaceServices services;

    /** By everybody who is or was to be in it, until its track is gone. */
    private final Map<UUID, Race> byPlayer = new ConcurrentHashMap<>();

    /** Every race with the end of its clearing up. */
    private final Map<Race, CompletableFuture<Void>> races = new ConcurrentHashMap<>();

    public Races(RaceServices services) {
        this.services = services;
    }

    public boolean isRacing(UUID player) {
        return this.byPlayer.containsKey(player);
    }

    // region Start
    /**
     * Starts a race; with one member it is a drive against the clock.
     *
     * @return false if there is no room for a track now; then nothing has happened
     */
    public boolean start(List<Member> members, RaceSettings settings) {
        Optional<TrackSite> site = this.services.yard().take();
        if (site.isEmpty()) return false;
        List<Member> free = members.stream()
                .filter(member -> !this.byPlayer.containsKey(member.id()))
                .toList();
        if (free.isEmpty()) {
            this.services.yard().giveBack(site.get());
            return true;
        }
        Race race = new Race(free, settings, site.get(), this.services);
        CompletableFuture<Void> cleared = new CompletableFuture<>();
        this.races.put(race, cleared);
        free.forEach(member -> this.byPlayer.put(member.id(), race));
        tell(race, "race.building");
        prepare(race).whenComplete((ignored, error) -> {
            if (error == null) return;
            this.services.logger().log(Level.WARNING, "A race could not start", error);
            race.cancel("race.cancelled.error");
        });
        return true;
    }

    private CompletableFuture<Void> prepare(Race race) {
        TrackPlan plan = race.settings().plan().shuffled(ThreadLocalRandom.current());
        CompletableFuture<Track> drawn = collect(race)
                .thenApplyAsync(ignored -> TrackBlueprint.create(plan), this.services.scheduler()::runAsync);
        CompletableFuture<Void> built =
                drawn.thenCompose(track -> this.services.yard().build(race.site(), track));
        // Not before it is finished: otherwise the rest would be built after it is taken away
        race.whenOver()
                .thenCombine(built.handle((ignored, error) -> null), (one, two) -> null)
                .whenComplete((ignored, error) -> clear(race, drawn));
        return built.thenRun(() -> this.services.scheduler().runGlobal(() -> race.begin(drawn.join())));
    }

    /** Whoever cannot pay does not drive. */
    private CompletableFuture<Void> collect(Race race) {
        long stake = race.settings().stake();
        if (stake <= 0) return CompletableFuture.completedFuture(null);
        return this.services
                .stakes()
                .collect(race.id(), race.members(), stake)
                .thenAccept(outcomes -> outcomes.forEach((player, outcome) -> {
                    if (outcome == Outcome.PAID) return;
                    race.exclude(player);
                    this.byPlayer.remove(player, race);
                    tell(player, outcome == Outcome.NOT_ENOUGH ? "race.stake.too-little" : "race.stake.failed");
                }));
    }

    private void clear(Race race, CompletableFuture<Track> drawn) {
        CompletableFuture<Void> removed;
        if (drawn.isCompletedExceptionally()) {
            this.services.yard().giveBack(race.site());
            removed = CompletableFuture.completedFuture(null);
        } else {
            removed = this.services.yard().remove(race.site(), drawn.join());
        }
        race.members().forEach(player -> this.byPlayer.remove(player, race));
        removed.whenComplete((ignored, error) -> {
            CompletableFuture<Void> cleared = this.races.remove(race);
            if (cleared != null) cleared.complete(null);
        });
    }
    // endregion

    // region Players
    /** @return false if they are in no race */
    public boolean leave(Player player) {
        Race race = this.byPlayer.get(player.getUniqueId());
        if (race == null) return false;
        race.leave(player.getUniqueId(), Exit.LEFT);
        if (race.racer(player.getUniqueId()) == null) {
            this.byPlayer.remove(player.getUniqueId(), race);
            this.services.messages().send(player, "race.out.left");
        }
        return true;
    }

    /** Back to the last gate. On the player's thread. False if they are in no race. */
    public boolean reset(Player player) {
        Race race = this.byPlayer.get(player.getUniqueId());
        if (race == null) return false;
        Racer racer = race.racer(player.getUniqueId());
        if (racer != null) racer.resetByCommand();
        return true;
    }

    /** On the player's thread, before they are saved. */
    void quit(Player player) {
        Race race = this.byPlayer.remove(player.getUniqueId());
        if (race == null) return;
        Racer racer = race.racer(player.getUniqueId());
        if (racer != null) racer.onQuit();
        else race.leave(player.getUniqueId(), Exit.QUIT);
    }

    /** On the player's thread. */
    void died(Player player) {
        Race race = this.byPlayer.get(player.getUniqueId());
        Racer racer = race == null ? null : race.racer(player.getUniqueId());
        if (racer != null) racer.leave(Exit.DIED);
    }
    // endregion

    /** Ends when all tracks are gone. */
    public CompletableFuture<Void> cancelAll() {
        CompletableFuture<?>[] cleared = this.races.values().toArray(CompletableFuture<?>[]::new);
        this.races.keySet().forEach(race -> race.cancel("race.cancelled.off"));
        return CompletableFuture.allOf(cleared);
    }

    private void tell(Race race, String key) {
        race.members().forEach(player -> tell(player, key));
    }

    private void tell(UUID id, String key) {
        this.services.scheduler().runGlobal(() -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) this.services.messages().send(player, key);
        });
    }
}
