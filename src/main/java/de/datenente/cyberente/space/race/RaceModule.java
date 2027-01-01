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
package de.datenente.cyberente.space.race;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.games.Game;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.race.money.StakeDatabase;
import de.datenente.cyberente.space.race.money.Stakes;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.run.RaceServices;
import de.datenente.cyberente.space.race.run.RaceVisitors;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.race.times.RaceTimes;
import de.datenente.cyberente.space.race.times.SQLRaceTime;
import de.datenente.cyberente.space.race.times.TimesBoard;
import de.datenente.cyberente.space.race.times.TimesCorner;
import de.datenente.cyberente.space.race.track.Course;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.race.world.RaceRules;
import de.datenente.cyberente.space.race.world.RaceWorld;
import de.datenente.cyberente.space.race.world.TrackYard;
import de.datenente.cyberente.space.race.world.WayHome;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.vehicles.LentCars;
import de.datenente.cyberente.travel.TravelFade;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the races together: their world, the waiting room, the money, the best times and {@code /game race}. */
public final class RaceModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES = StakeDatabase.ENTITIES;

    /** Unfinished payments are looked for this often. */
    private static final Duration MONEY_PERIOD = Duration.ofSeconds(30);

    /**
     * What it needs of the plugins.
     *
     * @param isInPack whether the players get a pack with the skin of Turbo
     * @param spawn for players whose way home is lost, asked on the global region
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            GamesModule games,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            BuildMode buildMode,
            TravelFade fade,
            BooleanSupplier isInPack,
            Supplier<Location> spawn) {}

    /** Turbo stands in front of the checkered panel, beside the car. */
    private static final int PLACE = 2;

    private final Services services;
    private final BooleanSupplier enabled;
    private final RaceWorld world;
    private final RaceTimes times;
    private final Races races;
    private final WaitingRoom waiting;
    private final Command command;

    public RaceModule(Services services, StorageModule storage, Cashier cashier, LentCars cars) {
        this.services = services;
        this.enabled = services.features().when(Feature.RACES);
        CyberEnteCore core = services.core();
        Messages messages = services.messages();
        TaskScheduler scheduler = services.scheduler();
        Logger logger = services.plugin().getLogger();
        this.world = new RaceWorld(
                new RaceWorld.Services(
                        logger, scheduler, core.getPlatform(), core.getWorldsConfig(), core.getCriticalWork()),
                new RaceGenerator());
        this.times = new RaceTimes(
                core.getDatabases()
                        .openShared(core.getCoreConfig().getSharedDatabase(), services.plugin(), SQLRaceTime.class),
                core.getCoreConfig().getDataScopes().key(DataKind.SPACE));
        WayHome home = new WayHome(logger, scheduler, services.spawn());
        this.races = new Races(new RaceServices(
                logger,
                scheduler,
                messages,
                cars,
                new TrackYard(logger, scheduler, this.world::world),
                home,
                services.fade(),
                stakes(storage, cashier),
                cashier,
                this.times));
        listen(new RaceRules(services.buildMode()));
        RaceVisitors visitors = new RaceVisitors(
                scheduler,
                services.buildMode(),
                this.races,
                home,
                () -> this.world.world().isPresent());
        listen(visitors);
        visitors.start();
        this.waiting = new WaitingRoom(
                scheduler,
                messages,
                this.races,
                player -> core.getParties().flatMap(parties -> parties.of(player)),
                cashier,
                SpaceMode.of(core),
                Clock.systemUTC());
        listen(this.waiting);
        this.waiting.start();
        TimesBoard board = new TimesBoard(messages, this.times, List.of(Course.values()));
        Menus menus = SpaceMenus.games(core, messages);
        RaceMenu menu = new RaceMenu(messages, menus, this.waiting, this.races, board, cashier);
        corner(cars, board, menu);
        this.command = command(menu);
        services.features().onChange(Feature.RACES, on -> {
            if (on) this.world.open();
            else close(this.world);
        });
        // The worlds are loaded by then
        if (this.enabled.getAsBoolean()) scheduler.runGlobal(this.world::open);
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    /** Also while the races are switched off, so no stake stays where it is. */
    private Stakes stakes(StorageModule storage, Cashier cashier) {
        StakeDatabase book = new StakeDatabase(storage.connection(), cashier.payouts(), Clock.systemUTC());
        Stakes stakes = new Stakes(book, cashier);
        this.services
                .scheduler()
                .runAsyncTimer(
                        timer -> {
                            if (book.isAvailable()) stakes.goOn();
                        },
                        Duration.ofSeconds(1),
                        MONEY_PERIOD);
        return stakes;
    }

    private void corner(LentCars cars, TimesBoard board, RaceMenu menu) {
        new TimesCorner(
                        this.services.scheduler(),
                        this.services.games().corner(),
                        cars,
                        board,
                        this.enabled,
                        player -> {
                            if (player.hasPermission(RaceCommand.PERMISSION)) menu.open(player);
                        })
                .start();
    }

    /** Adds the races to the games; returns their command. */
    private Command command(RaceMenu menu) {
        Messages messages = this.services.messages();
        BooleanSupplier isOpen = () -> this.enabled.getAsBoolean()
                && this.services.core().getPlatform().supportsWorldManagement();
        RaceCommand race = new RaceCommand(menu, this.waiting, this.races, messages);
        Command switched = new SwitchedCommand(race, isOpen);
        NpcPerson turbo = new NpcPerson(
                NpcSkin.TURBO,
                NpcMarker.RACES,
                messages.text("race.npc.name"),
                messages.text("race.npc.description"),
                player -> messages.text("race.npc.greeting", player.getName()),
                this.services.isInPack());
        Game game = new Game(
                switched,
                messages.text("race.name"),
                messages.text("race.hint"),
                Material.MINECART,
                isOpen,
                menu::open,
                race::leave);
        this.services.games().add(game, turbo, PLACE);
        return switched;
    }

    /** The world goes when the last track is gone, unless the races are on again by then. */
    private void close(RaceWorld old) {
        this.waiting.closeAll();
        this.races
                .cancelAll()
                .whenComplete((ignored, error) -> this.services.scheduler().runGlobal(() -> {
                    if (!this.enabled.getAsBoolean()) old.close();
                }));
    }

    /** {@code /race}, as it was before there was {@code /game race}. */
    public Command command() {
        return this.command;
    }

    /** Of these races and of everything else with laps, also while the races are switched off. */
    public RaceTimes times() {
        return this.times;
    }

    /** The server stops: stakes that are still in a pot go back at the next start, and everybody comes home when they join. */
    public void close() {
        this.times.close();
    }
}
