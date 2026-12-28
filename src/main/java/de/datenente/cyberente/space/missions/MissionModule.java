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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.missions.combat.DefeatTask;
import de.datenente.cyberente.space.missions.combat.DefeatWork;
import de.datenente.cyberente.space.missions.combat.Enemies;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.missions.gear.GearListener;
import de.datenente.cyberente.space.missions.haul.HaulTask;
import de.datenente.cyberente.space.missions.haul.HaulWork;
import de.datenente.cyberente.space.missions.probe.ProbeAction;
import de.datenente.cyberente.space.missions.probe.ProbeTask;
import de.datenente.cyberente.space.missions.rescue.CowRescue;
import de.datenente.cyberente.space.missions.rescue.PrisonerRescue;
import de.datenente.cyberente.space.missions.rescue.PrisonerTask;
import de.datenente.cyberente.space.missions.rescue.RescueTask;
import de.datenente.cyberente.space.missions.rescue.Rescued;
import de.datenente.cyberente.space.missions.site.RepairAction;
import de.datenente.cyberente.space.missions.site.RepairTask;
import de.datenente.cyberente.space.missions.site.SignalAction;
import de.datenente.cyberente.space.missions.site.SignalTask;
import de.datenente.cyberente.space.missions.site.SiteField;
import de.datenente.cyberente.space.missions.site.Sites;
import de.datenente.cyberente.space.missions.transport.TransportTask;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.vehicles.Freighters;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Puts the missions together: the leaders in the stations and the lobby, what happens on the way and the progress in the
 * database.
 */
public final class MissionModule {

    /** What every part of the plugin needs. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Map<PlanetOre, OreItem> ores) {}

    /** What the missions need of moon and Mars. */
    public record Planets(
            MoonStation station,
            LandingPads pads,
            BaseDirectory bases,
            StationRooms rooms,
            MoonCows cows,
            Meteoroids meteoroids) {}

    /**
     * What the missions with something heavy need.
     *
     * @param isProtected where nothing heavy gets in
     */
    public record Heavy(
            GravityLaser laser, HeavyObjects objects, Freighters freighters, Predicate<Block> isProtected) {}

    private final Services services;
    private final Heavy heavy;
    private final PluginDatabase connection;
    private final MissionBoard board;
    private final Command command;
    private final List<Rescued> rescued;

    public MissionModule(Services services, Planets planets, Heavy heavy) {
        this.services = services;
        this.heavy = heavy;
        JavaPlugin plugin = services.plugin();
        Logger logger = plugin.getLogger();
        Messages messages = services.messages();
        TaskScheduler tasks = services.scheduler();
        BooleanSupplier enabled = services.features().when(Feature.MISSIONS);
        this.connection = services.core().getDatabases().openFor(plugin, MissionDatabase.ENTITIES);

        MissionPlaces places = new MissionPlaces(
                planet -> services.features().isOn(planet.feature()),
                world -> services.features().isOn(Feature.BASES)
                        ? planets.bases().sideBases(world).stream()
                                .map(OfficialBase::place)
                                .toList()
                        : List.of());
        listen(places);
        MissionRules rules = new MissionRules(new MissionConfig(logger, this::item, tasks(places))
                .load(plugin.getDataFolder().toPath()));
        MissionDatabase database = new MissionDatabase(this.connection, rules, Clock.systemDefaultZone());
        MissionWallet wallet = new MissionWallet(logger, tasks, messages, database, services.core()::getMoney);
        listen(wallet);
        PartyRuns runs = new PartyRuns(
                new PartyDatabase(this.connection, rules, Clock.systemDefaultZone()),
                rules,
                services.core()::getParties);
        this.board = new MissionBoard(database, rules, runs, enabled);
        listen(this.board);
        GearKeeper gear = new GearKeeper(tasks, messages, this.board);
        this.board.onChange(gear::clean);
        listen(new GearListener(gear));
        MissionDesk desk = new MissionDesk(logger, tasks, messages, database, rules, wallet, this.board, gear, runs);
        listen(desk.party());
        parties(desk, database, runs);
        this.rescued = field(planets, places, desk.counter(), gear);
        leaders(planets, places, new LeaderPosts(tasks, messages, desk, enabled));
        this.command = new MissionCommand(desk.overview(), messages, enabled);
    }

    /** What happens to the parties; nothing while they are switched off in Core. */
    private void parties(MissionDesk desk, MissionDatabase database, PartyRuns runs) {
        this.services.core().getParties().ifPresent(parties -> {
            PartyNews news = desk.news(Bukkit::getPlayer);
            runs.onChange(news);
            PartyWatch watch = new PartyWatch(
                    this.services.plugin().getLogger(), this.services.messages(), database, this.board, runs, news);
            listen(watch);
            watch.start(parties, this.services.scheduler());
        });
    }

    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    /** Every kind of task in {@code missions.json}. */
    private Map<String, TaskSettings.Factory> tasks(MissionPlaces places) {
        Messages messages = this.services.messages();
        MissionTask cows =
                new RescueTask(messages, places, this.services.features().when(Feature.COWS));
        return Map.of(
                DeliverTask.TYPE, settings -> new DeliverTask(messages, settings.items()),
                RescueTask.TYPE, TaskSettings.Factory.always(cows),
                ProbeTask.TYPE, TaskSettings.Factory.always(new ProbeTask(messages, places)),
                RepairTask.TYPE, RepairTask.factory(messages, places),
                DefeatTask.TYPE, DefeatTask.factory(messages, places),
                PrisonerTask.TYPE, TaskSettings.Factory.always(new PrisonerTask(messages, places)),
                HaulTask.TYPE,
                        HaulTask.factory(new HaulTask.Services(
                                messages,
                                places,
                                this.heavy.laser(),
                                this.heavy.isProtected(),
                                this.services.features().when(Feature.GRAVITY_LASER))),
                TransportTask.TYPE, TaskSettings.Factory.always(new TransportTask(messages, places)),
                SignalTask.TYPE, TaskSettings.Factory.always(new SignalTask(messages, places)));
    }

    private Optional<MissionItem> item(String key) {
        for (Map.Entry<PlanetOre, OreItem> ore : this.services.ores().entrySet()) {
            if (OreItem.keyOf(ore.getKey()).equals(key)) return Optional.of(ore.getValue());
        }
        return Optional.ofNullable(Material.matchMaterial(key))
                .filter(material -> material.isItem() && !material.isAir())
                .map(MissionItem::plain);
    }

    /** What happens on the way; returns those who can be rescued. */
    private List<Rescued> field(Planets planets, MissionPlaces places, MissionCounter counter, GearKeeper gear) {
        Messages messages = this.services.messages();
        TaskScheduler tasks = this.services.scheduler();
        Sites sites = new Sites(tasks, this.board);
        listen(sites);
        this.board.onChange(sites::tidy);
        Enemies enemies = new Enemies(tasks, messages, this.board);
        listen(enemies);
        SiteField clicks = new SiteField(
                messages,
                this.board,
                sites,
                Map.of(
                        ProbeTask.class, new ProbeAction(messages, gear),
                        RepairTask.class, new RepairAction(tasks, messages, counter, sites),
                        SignalTask.class, new SignalAction(counter, sites)));
        listen(clicks);
        CowRescue cows = new CowRescue(
                tasks, messages, planets.cows(), planets.meteoroids(), planets.rooms(), this.board, counter);
        listen(cows);
        PrisonerRescue prisoners = new PrisonerRescue(tasks, messages, places, sites, enemies, this.board, counter);
        listen(prisoners);
        HaulWork haul =
                new HaulWork(tasks, messages, this.heavy.objects(), this.heavy.freighters(), this.board, counter);
        listen(haul);
        new MissionField(
                        tasks,
                        this.board,
                        Map.of(
                                ProbeTask.class, clicks,
                                RepairTask.class, clicks,
                                SignalTask.class, clicks,
                                RescueTask.class, cows,
                                PrisonerTask.class, prisoners,
                                HaulTask.class, haul,
                                DefeatTask.class, new DefeatWork(tasks, messages, sites, enemies, this.board, counter)))
                .start();
        return List.of(cows, prisoners);
    }

    private void leaders(Planets planets, MissionPlaces places, LeaderPosts posts) {
        listen(posts);
        this.services.plugin().getServer().getWorlds().forEach(posts::lobby);
        planets.station().onReady(world -> {
            planets.station().center(world).ifPresent(middle -> places.add(Planet.MOON, middle));
            planets.station().leaderPlace(world).ifPresent(place -> posts.open(Leader.Home.MOON_STATION, place));
        });
        planets.pads().onReady(world -> {
            planets.pads().center(world).ifPresent(middle -> places.add(Planet.MARS, middle));
            planets.pads().leaderPlace(world).ifPresent(place -> posts.open(Leader.Home.MARS_STATION, place));
        });
        this.services.features().onChange(Feature.MISSIONS, on -> {
            posts.switched(on);
            if (on) this.services.plugin().getServer().getOnlinePlayers().forEach(this.board::arrive);
        });
    }

    /** {@code /mission}. */
    public Command command() {
        return this.command;
    }

    /** What the players are working on, for the sidebar. */
    public MissionBoard board() {
        return this.board;
    }

    /** Animals and people a vehicle may take along. */
    public List<Rescued> rescued() {
        return this.rescued;
    }

    /** After the scheduler: lets queued work finish. */
    public void close() {
        this.connection.close();
    }
}
