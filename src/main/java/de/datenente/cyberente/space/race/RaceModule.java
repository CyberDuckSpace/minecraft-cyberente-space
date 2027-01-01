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
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.RaceCorner;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.SpaceMode;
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

/** Puts the races together: their world, the waiting room, the money, the best times and {@code /race}. */
public final class RaceModule {

    /** Tables it needs in the database of the storage. */
    public static final List<Class<?>> ENTITIES = StakeDatabase.ENTITIES;

    /** Unfinished payments are looked for this often. */
    private static final Duration MONEY_PERIOD = Duration.ofSeconds(30);

    /**
     * What it needs of the plugins.
     *
     * @param spawn for players whose way home is lost, asked on the global region
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            BuildMode buildMode,
            TravelFade fade,
            Supplier<Location> spawn) {}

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
        Menus menus = SpaceMenus.races(core, messages);
        RaceMenu menu = new RaceMenu(messages, menus, this.waiting, this.races, board, cashier);
        RaceCorner corner = corner(cars, board, menu);
        this.command = command(menu);
        services.features().onChange(Feature.RACES, on -> {
            if (on) {
                this.world.open();
                corner.buildMissing();
            } else {
                close(this.world);
            }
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

    private RaceCorner corner(LentCars cars, TimesBoard board, RaceMenu menu) {
        RaceCorner corner = new RaceCorner(this.services.plugin().getLogger(), this.services.scheduler(), this.enabled);
        listen(corner.listener());
        corner.buildMissing();
        new TimesCorner(this.services.scheduler(), corner, cars, board, this.enabled, player -> {
                    if (player.hasPermission(RaceCommand.PERMISSION)) menu.open(player);
                })
                .start();
        return corner;
    }

    private Command command(RaceMenu menu) {
        BooleanSupplier isOpen = () -> this.enabled.getAsBoolean()
                && this.services.core().getPlatform().supportsWorldManagement();
        this.services
                .quickMenu()
                .addButton(new MenuButton(
                        this.services.messages().text("menu.races"),
                        RaceCommand.PERMISSION,
                        isOpen,
                        Material.CLOCK,
                        menu::open));
        return new SwitchedCommand(new RaceCommand(menu, this.waiting, this.races, this.services.messages()), isOpen);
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

    /** {@code /race}. */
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
