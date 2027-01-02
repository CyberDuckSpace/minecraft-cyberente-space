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
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.space.bases.BaseExplorer;
import de.datenente.cyberente.space.bases.OfficialBase;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.missions.combat.DefeatTask;
import de.datenente.cyberente.space.missions.combat.DefeatWork;
import de.datenente.cyberente.space.missions.combat.Enemies;
import de.datenente.cyberente.space.missions.explore.ExploreGoals;
import de.datenente.cyberente.space.missions.explore.ExploreTask;
import de.datenente.cyberente.space.missions.explore.ExploreWork;
import de.datenente.cyberente.space.missions.explore.HideoutTask;
import de.datenente.cyberente.space.missions.explore.HideoutWork;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.missions.gear.GearListener;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import de.datenente.cyberente.space.missions.haul.HaulTask;
import de.datenente.cyberente.space.missions.haul.HaulWork;
import de.datenente.cyberente.space.missions.probe.ProbeAction;
import de.datenente.cyberente.space.missions.probe.ProbeTask;
import de.datenente.cyberente.space.missions.rescue.AnimalRescue;
import de.datenente.cyberente.space.missions.rescue.CampRescue;
import de.datenente.cyberente.space.missions.rescue.CampTask;
import de.datenente.cyberente.space.missions.rescue.CowRescue;
import de.datenente.cyberente.space.missions.rescue.HerdGlow;
import de.datenente.cyberente.space.missions.rescue.PrisonerRescue;
import de.datenente.cyberente.space.missions.rescue.RescueTask;
import de.datenente.cyberente.space.missions.site.RepairAction;
import de.datenente.cyberente.space.missions.site.RepairTask;
import de.datenente.cyberente.space.missions.site.SignalAction;
import de.datenente.cyberente.space.missions.site.SignalTask;
import de.datenente.cyberente.space.missions.site.SiteField;
import de.datenente.cyberente.space.missions.site.SiteWork;
import de.datenente.cyberente.space.missions.site.Sites;
import de.datenente.cyberente.space.missions.transport.TransportTask;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPlacer;
import de.datenente.cyberente.space.npc.NpcPlaces;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.space.vehicles.Freighters;
import de.datenente.cyberente.space.vehicles.RescueShips;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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

    /**
     * What every part of the plugin needs.
     *
     * @param items of our own, by their name in {@code missions.json}
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            WayCompass compass,
            Map<String, MissionItem> items,
            HitRules rules,
            NpcMarkers markers,
            NpcPlaces npcs) {}

    /**
     * What the missions need of the planets.
     *
     * @param others besides moon and Mars
     */
    public record Planets(
            MoonStation station,
            LandingPads pads,
            List<PlanetStation> others,
            BaseDirectory bases,
            BaseExplorer explorer,
            StationRooms rooms,
            MoonCows cows,
            Meteoroids meteoroids) {}

    /**
     * What the missions with something heavy need.
     *
     * @param isProtected where no mission leads to
     */
    public record Heavy(
            GravityLaser laser, HeavyObjects objects, Freighters freighters, Predicate<Block> isProtected) {}

    private final Services services;
    private final Heavy heavy;
    private final DefeatTask.Weapons weapons;
    private final PluginDatabase connection;
    private final MissionBoard board;
    private final LeaderPlaces leaderPlaces = new LeaderPlaces();
    private final LeaderPosts posts;
    private final PlacedLeaders placedLeaders;
    private final MissionCommand command;
    private final Missions missions;
    private final FailWatch failWatch;
    private final List<RescueShips.Guests> rescued;
    private final GearKeeper gear;

    /**
     * @param shop sells what missions need
     * @param storage gets the items of the rewards
     */
    public MissionModule(
            Services services,
            Planets planets,
            Heavy heavy,
            DefeatTask.Weapons weapons,
            ToolShop shop,
            RewardStorage storage) {
        this.services = services;
        this.placedLeaders = new PlacedLeaders(
                services.messages(),
                services.features().when(Feature.MISSIONS),
                services.core().getNpcs(),
                services.markers(),
                services.npcs(),
                this::listen);
        this.heavy = heavy;
        this.weapons = weapons;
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
                        : List.of(),
                heavy.isProtected());
        listen(places);
        MissionRules rules = new MissionRules(List.of());
        MissionCatalog catalog = new MissionCatalog(logger, this::item, rules);
        MissionEvents events = new MissionEvents(tasks);
        Clock clock = Clock.systemDefaultZone();
        String scope = services.core().getCoreConfig().getDataScopes().key(DataKind.MISSIONS);
        String server = services.core().getCoreConfig().getServerId();
        MissionDatabase database = new MissionDatabase(this.connection, rules, scope, server, clock, events, storage);
        SpaceMode mode = SpaceMode.of(services.core());
        MissionWallet wallet = new MissionWallet(logger, tasks, messages, database, mode::money, mode::coins);
        listen(wallet);
        PartyRuns runs = new PartyRuns(
                new PartyDatabase(this.connection, rules, scope, server, clock, storage),
                rules,
                services.core()::getParties);
        this.board = new MissionBoard(database, rules, runs, enabled);
        listen(this.board);
        GearKeeper gear = new GearKeeper(tasks, messages, this.board, shop);
        this.board.onChange(gear::clean);
        listen(new GearListener(gear));

        AdminDatabase admin = new AdminDatabase(this.connection, rules, scope, clock, events);
        MissionCompass compass = new MissionCompass(
                services.compass(),
                messages,
                ShipHint.of(messages, services.features()),
                this.board,
                this.leaderPlaces);
        Menus menus = SpaceMenus.missions(services.core(), messages);
        CreativeFree free = CreativeFree.of(services.features());
        MissionDesk desk = new MissionDesk(
                logger,
                tasks,
                messages,
                menus,
                database,
                rules,
                wallet,
                mode,
                this.board,
                gear,
                runs,
                admin,
                compass,
                storage,
                free);
        listen(desk.openRewards());
        parties(desk, database, runs, events);
        LeaderPosts posts = new LeaderPosts(tasks, messages, desk, enabled, services.markers(), this.leaderPlaces);
        this.posts = posts;
        this.gear = gear;
        this.missions = new Missions(catalog, rules, places, this.board, events, desk, this.leaderPlaces, leader -> {
            posts.open(leader);
            this.placedLeaders.offer(leader, desk);
        });
        this.rescued = kinds(planets, places, desk.counter(), gear);
        catalog.load(plugin.getDataFolder().toPath());
        // The other plugins are enabled by then
        tasks.runGlobal(catalog::tellWaiting);
        new MissionField(tasks, this.board, compass).start();
        this.failWatch = failing(desk.control(), database, runs);
        this.missions.addListener(this.failWatch);
        leaders(planets, places, posts);
        // She is a duck and has her own place
        Leader.all().stream()
                .filter(leader -> leader != Leader.MATHILDE)
                .forEach(leader -> this.placedLeaders.offer(leader, desk));
        this.command = new MissionCommand(
                desk.overview(),
                desk.admin(logger, services.core().getDatabases().getPlayerDatabase()),
                messages,
                enabled);
    }

    /** Places another leader of the planet. */
    public AdminItem leaderItem(NpcPlacer placer) {
        return this.placedLeaders.item(placer);
    }

    private FailWatch failing(MissionControl control, MissionDatabase database, PartyRuns runs) {
        FailWatch watch = new FailWatch(this.services.scheduler(), this.board, control, (assignment, used) -> {
            if (assignment.isParty()) runs.use(assignment, used);
            else database.use(assignment.player(), assignment, used);
        });
        listen(watch);
        watch.start();
        return watch;
    }

    /** What happens to the parties; nothing while they are switched off in Core. */
    private void parties(MissionDesk desk, MissionDatabase database, PartyRuns runs, MissionEvents events) {
        this.services.core().getParties().ifPresent(parties -> {
            PartyNews news = desk.news(events, Bukkit::getPlayer);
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

    private Optional<MissionItem> item(String key) {
        return Optional.ofNullable(this.services.items().get(key))
                .or(() -> Optional.ofNullable(Material.matchMaterial(key))
                        .filter(material -> material.isItem() && !material.isAir())
                        .map(MissionItem::plain));
    }

    /** Registers every built-in kind of task; returns those who can be rescued. */
    private List<RescueShips.Guests> kinds(
            Planets planets, MissionPlaces places, MissionCounter counter, GearKeeper gear) {
        Messages messages = this.services.messages();
        TaskScheduler tasks = this.services.scheduler();
        Features features = this.services.features();
        Sites sites = new Sites(tasks, this.board, places);
        listen(sites);
        this.board.onChange(sites::tidy);
        listen(new SiteField(messages, this.board));
        CyberEnteCore core = this.services.core();
        LaserBolts bolts = new LaserBolts(this.services.plugin(), tasks, core.getBedrockPacks());
        Enemies enemies = new Enemies(tasks, messages, this.board, this.services.rules(), bolts);
        listen(enemies);
        HerdGlow glow = new HerdGlow(
                this.services.plugin(),
                tasks,
                core.getBedrockPlayers(),
                core.getPlatform().isFolia(),
                this.board);
        CowRescue cows = new CowRescue(
                tasks,
                messages,
                planets.cows(),
                planets.meteoroids(),
                planets.rooms(),
                glow,
                places,
                this.board,
                counter);
        listen(cows);
        CampRescue.Services camps =
                new CampRescue.Services(tasks, messages, places, sites, enemies, this.board, counter);
        PrisonerRescue prisoners = new PrisonerRescue(camps);
        listen(prisoners);
        AnimalRescue animals = new AnimalRescue(camps);
        listen(animals);
        HaulWork haul =
                new HaulWork(tasks, messages, this.heavy.objects(), this.heavy.freighters(), this.board, counter);
        listen(haul);

        kind(DeliverTask.TYPE, settings -> new DeliverTask(messages, settings.items()), FieldWork.NONE);
        kind(
                RescueTask.TYPE,
                TaskSettings.Factory.always(new RescueTask(messages, places, features.when(Feature.COWS))),
                cows);
        kind(CampTask.PEOPLE, TaskSettings.Factory.always(CampTask.people(messages, places)), prisoners);
        kind(CampTask.ANIMALS, TaskSettings.Factory.always(CampTask.animals(messages, places)), animals);
        kind(ProbeTask.TYPE, ProbeTask.factory(messages, places), new SiteWork(sites, new ProbeAction(messages, gear)));
        kind(
                RepairTask.TYPE,
                RepairTask.factory(messages, places),
                new SiteWork(sites, new RepairAction(messages, counter, sites, CreativeFree.of(features))));
        kind(
                SignalTask.TYPE,
                TaskSettings.Factory.always(new SignalTask(messages, places)),
                new SiteWork(sites, new SignalAction(counter, sites)));
        DefeatWork fights = new DefeatWork(tasks, messages, sites, enemies, this.board, counter);
        kind(DefeatTask.TYPE, DefeatTask.factory(messages, places, this.weapons), fights);
        ExploreGoals goals = new ExploreGoals(planets.explorer());
        kind(
                ExploreTask.TYPE,
                ExploreTask.factory(messages, goals),
                new ExploreWork(messages, counter, CreativeFree.of(features)));
        HideoutWork hideouts = new HideoutWork(fights);
        listen(hideouts);
        this.missions.addListener(hideouts);
        kind(HideoutTask.TYPE, HideoutTask.factory(messages, goals, places, this.weapons), hideouts);
        kind(TransportTask.TYPE, TaskSettings.Factory.always(new TransportTask(messages, places)), FieldWork.NONE);
        kind(
                HaulTask.TYPE,
                HaulTask.factory(new HaulTask.Services(
                        messages, places, this.heavy.laser(), features.when(Feature.GRAVITY_LASER))),
                haul);
        return List.of(cows, prisoners, animals);
    }

    private void kind(String type, TaskSettings.Factory tasks, FieldWork work) {
        this.missions.registerKind(new MissionKind(type, tasks, work));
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
        planets.others()
                .forEach(station -> station.onReady(world -> {
                    station.arrival(world).ifPresent(middle -> places.add(station.planet(), middle));
                    Leader.homeOn(station.planet())
                            .ifPresent(home -> station.leaderPlace(world).ifPresent(place -> posts.open(home, place)));
                }));
        this.services.features().onChange(Feature.MISSIONS, on -> {
            posts.switched(on);
            if (on) this.services.plugin().getServer().getOnlinePlayers().forEach(this.board::arrive);
        });
    }

    /** {@code /mission}. */
    public Command command() {
        return this.command;
    }

    /** {@code /miss}, which the help does not name. */
    public Command oldCommand() {
        return this.command.fromBefore();
    }

    /** The names of those who have missions in this area now. From any thread. */
    public List<Component> leadersIn(Predicate<Location> area) {
        if (!this.services.features().isOn(Feature.MISSIONS)) return List.of();
        return Stream.concat(
                        this.leaderPlaces.in(area).stream().map(leader -> leader.name(this.services.messages())),
                        this.placedLeaders.in(area))
                .distinct()
                .toList();
    }

    /** The figures of the leaders. */
    public LeaderPosts posts() {
        return this.posts;
    }

    /** For other plugins. */
    public Missions missions() {
        return this.missions;
    }

    /** Hands out what a mission lends. */
    public GearKeeper gear() {
        return this.gear;
    }

    /** What the players are working on, for the sidebar. */
    public MissionBoard board() {
        return this.board;
    }

    /** Animals and people a vehicle may take along. */
    public List<RescueShips.Guests> rescued() {
        return this.rescued;
    }

    /** After the scheduler: lets queued work finish. */
    public void close() {
        this.failWatch.save();
        this.connection.close();
    }
}
