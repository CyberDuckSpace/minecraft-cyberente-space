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
package de.datenente.cyberente.space.town.pond;

import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.run.RaceServices;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.rooms.Room;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.town.times.PondTimes;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/**
 * Races with duck boats on the pond of a town, alone or against each other. Waiting room, start, stakes, result and the way home are
 * those of the car races; only the {@link PondGround} is another one.
 */
public final class PondRaces {

    private static final String JOIN = "join";
    private static final String LEAVE = "leave";
    private static final String RESET = "reset";

    /** The word behind the name of the town. */
    private static final String WORD = "race";

    static final String COMMAND = "/bases " + Towns.ID + " " + WORD;

    /**
     * @param races of the car races: whoever drives a car cannot race on the pond as well
     * @param enabled whether there are towns at the moment
     */
    public record Services(
            RaceServices races,
            Menus menus,
            SpaceMode mode,
            Function<UUID, Optional<Party>> partyOf,
            Towns towns,
            PondTimes times,
            PondViews views,
            BooleanSupplier enabled) {}

    private final Services services;
    private final Messages messages;
    private final Races<PondSettings> races;
    private final WaitingRoom<PondSettings> waiting;
    private final PondMenu menu;

    public PondRaces(Services services) {
        this.services = services;
        this.messages = services.races().messages();
        this.races = new Races<>(
                services.races(),
                settings -> Optional.ofNullable(
                                Bukkit.getWorld(settings.pond().town().world()))
                        .map(world -> new PondGround(world, settings.pond(), settings.laps(), services.views())));
        this.waiting = new WaitingRoom<>(
                services.races().scheduler(),
                this.messages,
                this.races,
                services.partyOf(),
                services.races().cashier(),
                services.mode(),
                Clock.systemUTC(),
                COMMAND);
        this.menu = new PondMenu(this.messages, services.menus(), this.waiting, this.races, services, this::pond);
    }

    public void start() {
        this.waiting.start();
    }

    /** Whoever leaves the server does not wait any more. */
    public Listener listener() {
        return this.waiting;
    }

    /** Towns are switched off: nobody races any more. */
    public void close() {
        this.waiting.closeAll();
        this.races.cancelAll();
    }

    /** The pond of this world, else of the first town there is. */
    private Optional<PondPlace> pond(World here) {
        if (!this.services.enabled().getAsBoolean()) return Optional.empty();
        Towns towns = this.services.towns();
        Optional<TownPlace> town = towns.in(here).or(towns::first);
        return town.flatMap(PondPlace::of);
    }

    /** On the player's thread. */
    public void open(Player player) {
        if (pond(player.getWorld()).isPresent()) this.menu.open(player);
        else this.messages.send(player, "town.race.no-pond");
    }

    /** What can stand behind {@code /bases quakenburg}. */
    public Stream<String> words() {
        Stream<String> hosts = Bukkit.getOnlinePlayers().stream()
                .filter(player -> this.waiting
                        .rooms()
                        .of(player.getUniqueId())
                        .filter(room -> room.isHost(player.getUniqueId()))
                        .isPresent())
                .map(host -> WORD + " " + JOIN + " " + host.getName());
        return Stream.concat(Stream.of(WORD, WORD + " " + LEAVE, WORD + " " + RESET), hosts);
    }

    /** What these words do; empty if they have nothing to do with the races. */
    public Optional<Runnable> action(Player player, List<String> words) {
        if (words.isEmpty() || !words.getFirst().equals(WORD)) return Optional.empty();
        List<String> rest = words.subList(1, words.size());
        if (rest.isEmpty()) return Optional.of(() -> open(player));
        if (rest.equals(List.of(LEAVE))) {
            return Optional.of(() -> {
                if (!this.races.leave(player) && !this.waiting.leave(player)) none(player);
            });
        }
        if (rest.equals(List.of(RESET))) {
            return Optional.of(() -> {
                if (!this.races.reset(player)) none(player);
            });
        }
        if (rest.size() == 2 && rest.getFirst().equals(JOIN)) return Optional.of(() -> join(player, rest.getLast()));
        return Optional.empty();
    }

    private void none(Player player) {
        this.messages.send(player, "race.none");
    }

    private void join(Player player, String host) {
        Optional<Room<PondSettings>> room = Optional.ofNullable(Bukkit.getPlayerExact(host))
                .flatMap(found -> this.waiting.rooms().of(found.getUniqueId()));
        if (room.isEmpty()) this.messages.send(player, "race.room.gone");
        else if (this.waiting.join(player, room.get().id())) this.menu.open(player);
    }
}
