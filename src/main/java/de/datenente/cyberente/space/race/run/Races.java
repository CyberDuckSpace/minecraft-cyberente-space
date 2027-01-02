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
import de.datenente.cyberente.space.race.track.Track;
import de.datenente.cyberente.space.rooms.Room.Member;
import de.datenente.cyberente.space.rooms.StakeSettings;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * All races of one kind that have been started on this server: takes the stakes, makes the course ready, lets them drive and clears it
 * again. From any thread.
 *
 * @param <S> what whoever opens a race can choose
 */
public final class Races<S extends StakeSettings<S>> {

    private final RaceServices services;
    private final RaceGrounds<S> grounds;
    private final Drivers drivers;

    /** Every race with the end of its clearing up. */
    private final Map<Race, CompletableFuture<Void>> races = new ConcurrentHashMap<>();

    /** @param grounds where they take place */
    public Races(RaceServices services, RaceGrounds<S> grounds) {
        this.services = services;
        this.grounds = grounds;
        this.drivers = services.drivers();
    }

    /** In a race of any kind. */
    public boolean isRacing(UUID player) {
        return this.drivers.raceOf(player).isPresent();
    }

    // region Start
    /**
     * Starts a race; with one member it is a drive against the clock.
     *
     * @return false if there is no room for it now; then nothing has happened
     */
    public boolean start(List<Member> members, S settings) {
        Optional<RaceGround> ground = this.grounds.take(settings);
        if (ground.isEmpty()) return false;
        List<Member> free =
                members.stream().filter(member -> !isRacing(member.id())).toList();
        if (free.isEmpty()) {
            ground.get().clear();
            return true;
        }
        Race race = new Race(free, settings.stake(), ground.get(), this.services);
        CompletableFuture<Void> cleared = new CompletableFuture<>();
        this.races.put(race, cleared);
        free.forEach(member -> this.drivers.put(member.id(), race));
        tell(race, race.ground().buildingKey());
        prepare(race).whenComplete((ignored, error) -> {
            if (error == null) return;
            this.services.logger().log(Level.WARNING, "A race could not start", error);
            race.cancel("race.cancelled.error");
        });
        return true;
    }

    private CompletableFuture<Void> prepare(Race race) {
        CompletableFuture<Track> built =
                collect(race).thenCompose(ignored -> race.ground().build());
        // Not before it is finished: otherwise the rest would be built after it is taken away
        race.whenOver()
                .thenCombine(built.handle((ignored, error) -> null), (one, two) -> null)
                .whenComplete((ignored, error) -> clear(race));
        return built.thenAccept(track -> this.services.scheduler().runGlobal(() -> race.begin(track)));
    }

    /** Whoever cannot pay does not drive. */
    private CompletableFuture<Void> collect(Race race) {
        long stake = race.stake();
        if (stake <= 0) return CompletableFuture.completedFuture(null);
        return this.services
                .stakes()
                .collect(race.id(), race.members(), stake)
                .thenAccept(outcomes -> outcomes.forEach((player, outcome) -> {
                    if (outcome == Outcome.PAID) return;
                    race.exclude(player);
                    this.drivers.remove(player, race);
                    tell(player, outcome == Outcome.NOT_ENOUGH ? "race.stake.too-little" : "race.stake.failed");
                }));
    }

    private void clear(Race race) {
        CompletableFuture<Void> removed = race.ground().clear();
        race.members().forEach(player -> this.drivers.remove(player, race));
        removed.whenComplete((ignored, error) -> {
            CompletableFuture<Void> cleared = this.races.remove(race);
            if (cleared != null) cleared.complete(null);
        });
    }
    // endregion

    // region Players
    private @Nullable Race raceOf(Player player) {
        return this.drivers.raceOf(player.getUniqueId()).orElse(null);
    }

    /** @return false if they are in no race */
    public boolean leave(Player player) {
        Race race = raceOf(player);
        if (race == null) return false;
        race.leave(player.getUniqueId(), Exit.LEFT);
        if (race.racer(player.getUniqueId()) == null) {
            this.drivers.remove(player.getUniqueId(), race);
            this.services.messages().send(player, "race.out.left");
        }
        return true;
    }

    /** Back to the last gate. On the player's thread. False if they are in no race. */
    public boolean reset(Player player) {
        Race race = raceOf(player);
        if (race == null) return false;
        Racer racer = race.racer(player.getUniqueId());
        if (racer != null) racer.resetByCommand();
        return true;
    }

    /** On the player's thread, before they are saved. */
    void quit(Player player) {
        Race race = this.drivers.remove(player.getUniqueId()).orElse(null);
        if (race == null) return;
        Racer racer = race.racer(player.getUniqueId());
        if (racer != null) racer.onQuit();
        else race.leave(player.getUniqueId(), Exit.QUIT);
    }

    /** On the player's thread. */
    void died(Player player) {
        Race race = raceOf(player);
        Racer racer = race == null ? null : race.racer(player.getUniqueId());
        if (racer != null) racer.leave(Exit.DIED);
    }
    // endregion

    /** Those of this kind. Ends when all their courses are cleared. */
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
