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
package de.datenente.cyberente.space;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.CyberEnteServices;
import de.datenente.cyberente.adminmodes.AdminMode;
import de.datenente.cyberente.adminmodes.ModeColor;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BaseActions;
import de.datenente.cyberente.space.bases.BaseExtra;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.bases.BaseOffers;
import de.datenente.cyberente.space.build.AdminItemListener;
import de.datenente.cyberente.space.build.AdminItems;
import de.datenente.cyberente.space.build.BuildCommand;
import de.datenente.cyberente.space.build.BuildGuard;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.build.BuildThings;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.combat.Rockets;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.defense.DefenseModule;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.space.flags.FlagModule;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.guards.GuardBodies;
import de.datenente.cyberente.space.guards.GuardHits;
import de.datenente.cyberente.space.guards.GuardModule;
import de.datenente.cyberente.space.labels.BlockLabels;
import de.datenente.cyberente.space.labels.LabelSource;
import de.datenente.cyberente.space.lobby.LobbySetup;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MainStations;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.moon.station.StationTrash;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPlacer;
import de.datenente.cyberente.space.npc.NpcPlaces;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.npc.PackPictures;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.planets.PlanetModule;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.shop.FlagShop;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.sounds.SoundMenu;
import de.datenente.cyberente.space.storage.StorageConfig;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitSetup;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.cable.CableCars;
import de.datenente.cyberente.space.town.pond.PondRaces;
import de.datenente.cyberente.space.town.times.PondTimes;
import de.datenente.cyberente.space.trash.TrashCan;
import de.datenente.cyberente.space.trash.TrashModule;
import de.datenente.cyberente.space.tutorial.TutorialModule;
import de.datenente.cyberente.space.upgrades.gear.GearUpgrades;
import de.datenente.cyberente.space.vacuum.LentHelmet;
import de.datenente.cyberente.space.vacuum.Vacuum;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import de.datenente.cyberente.space.worlds.WorldChanges;
import de.datenente.cyberente.utils.Shutdown;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.bukkit.command.Command;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Composition root of the space plugin: creates all services in {@link #onEnable()}, with one {@code …Setup} class for each
 * topic, and hands them on via constructors.
 * The shared services come from {@link CyberEnteCore}, the menu, help and commands from {@link CyberEnte}. The server
 * enables both first (see {@code paper-plugin.yml}).
 * Everything is always set up; the {@link Features} decide while the server runs what of it works.
 */
public final class CyberEnteSpace extends JavaPlugin {

    /** Who builds in protected places. */
    private final BuildMode buildMode = new BuildMode();

    private @Nullable BuildThings buildThings;

    private static final String CORE = "CyberEnte-Core";

    private @Nullable CyberEnteCore core;

    /** Own scheduler, so the tasks of this plugin stop with it. */
    private @Nullable TaskScheduler scheduler;

    private @Nullable VehicleModule vehicles;

    private @Nullable ExtraSetup extras;

    private @Nullable SuitSetup suits;

    private @Nullable MissionModule missions;

    private @Nullable GuardModule guards;

    private @Nullable TradeSetup trade;

    private @Nullable RaceModule races;
    private @Nullable CableCars cableCars;
    private @Nullable ShopModule shop;

    private @Nullable FlagModule flags;
    private @Nullable TutorialModule tutorial;

    // region Lifecycle
    @Override
    public void onEnable() {
        CyberEnte cyberEnte = JavaPlugin.getPlugin(CyberEnte.class);
        String version = cyberEnte.getPluginMeta().getVersion();
        // Before the core CyberEnte had the services itself
        if (!cyberEnte.getPluginMeta().getPluginSoftDependencies().contains(CORE)) {
            getLogger().severe("CyberEnte " + version + " is too old, this plugin needs one that uses " + CORE);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        CyberEnteCore shared = JavaPlugin.getPlugin(CyberEnteCore.class);
        OldCoreWarning.warn(this, shared);
        CyberEnteServices services = cyberEnte.getServices();
        getLogger()
                .info("Using CyberEnte " + version + " on "
                        + shared.getPlatform().getName());
        this.core = shared;

        Path dataDirectory = getDataFolder().toPath();
        TaskScheduler taskScheduler = new PaperFoliaTaskScheduler(this);
        this.scheduler = taskScheduler;
        Messages messages = new Messages(CyberEnteSpace.class, getLogger(), dataDirectory, shared.getMessages());
        messages.load();
        shared.getPlayModes().nameMain(messages.raw("mode.main"));
        SpaceConfig config = new SpaceConfig(getLogger(), dataDirectory);
        Features features = new Features(config);
        SpaceContext context = new SpaceContext(
                this,
                shared,
                services,
                taskScheduler,
                messages,
                features,
                config,
                ores(messages, features),
                this.buildMode,
                new StationRooms());

        AdminMode building = new AdminMode(messages.text("build.mode"), ModeColor.BUILDING);
        this.buildMode.onTurn(core.getAdminModes().add(this, building)::show);
        AdminItems adminItems = new AdminItems(messages);
        BuildThings things = new BuildThings(this.buildMode, adminItems, taskScheduler, messages);
        this.buildThings = things;
        context.listen(things);
        context.listen(new BuildGuard(messages));
        context.listen(new AdminItemListener(this.buildMode, adminItems));
        things.start();
        PlacedThings placed = new PlacedThings(taskScheduler);
        context.listen(placed);
        placed.start();
        context.listen(new WorldChanges(taskScheduler));
        CommandSetup commands = new CommandSetup(context);
        WorldSetup worlds = new WorldSetup(context);
        Moon moon = worlds.moon();
        LobbySetup lobby = worlds.lobby();
        StationSetup stations = new StationSetup(context, moon);
        LandingPads pads = stations.pads();
        PlanetModule planets = new PlanetModule(
                this, shared, taskScheduler, messages, features, services.getTravelFade(), moon.zone());
        stations.warps(pads, planets.stations());
        TownSetup townSetup = new TownSetup(context);
        TownModule town = townSetup.world(planets.stations(), moon.zone());
        WayCompass compass = new WayCompass(taskScheduler, messages);
        context.listen(compass);
        CombatConfig combat = CombatConfig.load(dataDirectory, getLogger());
        BaseModule bases = stations.bases(pads, planets.stations(), compass, () -> town.base(messages), placed);
        GearUpgrades upgrades = new GearUpgrades(dataDirectory, getLogger(), messages, features, combat);
        BatterySetup batteries = new BatterySetup(context);
        MainStations mainStations = new MainStations(moon.station(), pads, planets.stations());
        batteries.stations(mainStations);
        batteries.town(town, townSetup.towns());
        GearSetup gear = new GearSetup(context, moon, upgrades, batteries);
        VehicleModule vehicleModule = new VehicleModule(
                new VehicleModule.Services(
                        this,
                        shared,
                        services.getQuickMenu(),
                        taskScheduler,
                        messages,
                        features,
                        compass,
                        bases,
                        bases.directory()::runway,
                        bases.directory()::pads,
                        services.getTravelFade(),
                        config,
                        gear.pack()::isAtLeast),
                moon.station(),
                pads,
                planets.stations(),
                gear.hitRules(),
                combat.car(),
                upgrades.tractorBeam());
        this.vehicles = vehicleModule;
        SuitSetup suitSetup = gear.suits(mainStations, town, townSetup.towns());
        this.suits = suitSetup;
        gear.ores();
        NpcViewers viewers = NpcViewers.of(shared, services.getVanish());
        NpcMarkers markers =
                new NpcMarkers(this, taskScheduler, viewers, gear.pack()::isAtLeast, shared.getBedrockPacks());
        context.listen(markers);
        GuardBodies guardBodies =
                new GuardBodies(this, taskScheduler, viewers, gear.pack()::isAtLeast, shared.getBedrockPacks());
        context.listen(guardBodies);
        context.listen(new GuardHits(guardBodies));
        PackPictures pictures = new PackPictures(viewers, gear.pack()::isAtLeast, shared.getBedrockPacks());
        StationNpcs npcs = new StationNpcs(this, taskScheduler, viewers, markers);
        npcs.start();
        NpcPlaces npcPlaces = new NpcPlaces(taskScheduler, shared.getNpcs());
        NpcPlacer npcPlacer = new NpcPlacer(shared.getNpcs());
        context.listen(npcPlacer);
        context.listen(npcPlaces);
        npcPlaces.start();
        TradeSetup tradeSetup = new TradeSetup(context, moon, markers, pictures);
        GamesModule games = worlds.games(lobby, npcs, gear.pack()::hasGames, tradeSetup::stakes);
        Command recipesCommand = worlds.recipes(games, gear.pack()::hasGames);
        this.trade = tradeSetup;
        tradeSetup.bank();
        ShopModule shopModule = tradeSetup.shop(npcs, npcPlaces, pads, planets.stations(), bases, suitSetup.rules());
        this.shop = shopModule;
        StorageModule storage =
                tradeSetup.storage(pads, bases, placed, StorageConfig.load(config, dataDirectory, getLogger()));
        MissionSetup missionSetup = new MissionSetup(context, moon, gear, batteries.power());
        MissionModule missionModule = missionSetup.missions(
                pads,
                planets.stations(),
                bases,
                compass,
                shopModule.guide(),
                combat,
                upgrades,
                vehicleModule,
                townSetup.goods(),
                markers,
                npcPlaces,
                storage.rewards(),
                guardBodies);
        missionModule.rescued().forEach(vehicleModule.rescueShips()::welcome);
        this.missions = missionModule;
        this.guards = new GuardModule(
                this,
                taskScheduler,
                messages,
                features,
                moon.zone(),
                gear.hitRules(),
                new LaserBolts(this, taskScheduler, shared.getBedrockPacks()),
                guardBodies);
        defense(context, moon, gear, batteries, vehicleModule.rockets());
        Command auctionCommand = tradeSetup.auction(vehicleModule, missionSetup.heavyObjects());
        BlockLabels labels = new BlockLabels(taskScheduler, markers);
        labels.add(tradeSetup.chestLabels());
        labels.add(gear.benches());
        labels.add(trashCans(context, mainStations, lobby));
        context.listen(labels.listener());
        labels.start();
        RaceModule raceModule = tradeSetup.races(vehicleModule, games, gear.pack()::hasGames);
        this.races = raceModule;
        games.start();
        PondTimes pondTimes = townSetup.times(raceModule.times());
        PondRaces ponds = townSetup.ponds(raceModule.shared(), pondTimes, viewers);
        townSetup.trade(missionModule, shopModule, pondTimes, raceModule, vehicleModule.lentCars());
        this.cableCars = townSetup.cableCars(viewers);
        BaseExtra fridolin =
                townSetup.residents(viewers, ponds, this.cableCars, gear.pack()::hasInventions, upgrades.quackophone());
        townSetup.workshop(suitSetup, vehicleModule);
        townSetup.clicker(viewers);
        ExtraSetup extraSetup = new ExtraSetup(context, moon, commands);
        this.extras = extraSetup;
        extraSetup.chickens();
        extraSetup.snacks();
        extraSetup.texts();
        missionSetup.life(missionModule.board());
        FlagModule flagModule = extraSetup.flags();
        this.flags = flagModule;
        FlagShop.open(this, shared, taskScheduler, messages, features, npcs, flagModule);
        TutorialModule tutorialModule = new TutorialModule(new TutorialModule.Services(
                this,
                taskScheduler,
                messages,
                features,
                SpaceMenus.travel(shared, messages),
                services.getQuickMenu(),
                services.getTravelFade(),
                viewers.bedrock(),
                SpaceMode.of(shared),
                new SuitItems(messages, suitSetup.rules()),
                vehicleModule.lentCars(),
                missionModule));
        this.tutorial = tutorialModule;
        Vacuum vacuum = moon.vacuum();
        vacuum.lendWith(new LentHelmet(messages, new SuitItems(messages, suitSetup.rules())));
        vacuum.spare(vehicleModule::isInCabin);
        vacuum.spare(tutorialModule::isGuiding);
        npcs.onTalk(vacuum::meet);
        missionModule.posts().onTalk(vacuum::meet);
        Command worldsCommand = worlds.management(flagModule::removeWorld);
        Command sidebarCommand = extraSetup.sidebars(missionModule.board());
        BaseActions baseActions =
                bases.actions(new BaseOffers(shopModule::goodsIn, missionModule::leadersIn, games::waiting), fridolin);
        bases.clerk(baseActions, markers);
        bases.adminItems().forEach(adminItems::add);
        storage.adminItems().forEach(adminItems::add);
        adminItems.add(batteries.adminItem());
        adminItems.add(stations.airGeneratorItem(placed));
        adminItems.add(missionModule.leaderItem(npcPlacer));
        adminItems.add(shopModule.sellerItem(npcPlacer));
        commands.register(List.of(
                vehicleModule.command(),
                missionModule.command(),
                bases.command(baseActions, storage.chestAdmin()),
                shopModule.command(),
                suitSetup.command(),
                auctionCommand,
                worldsCommand,
                sidebarCommand,
                lobby.returnCommand(),
                tutorialModule.command(),
                games.command(),
                new BuildCommand(things, messages)));
        commands.registerQuietly(List.of(
                raceModule.command(),
                recipesCommand,
                missionModule.oldCommand(),
                townSetup.command(baseActions, fridolin)));
        new SoundMenu(shared, taskScheduler, messages, features, List.of(vehicleModule.engineSounds())).add();
        commands.root();
        commands.help();
    }

    /** The lasers against meteoroids shoot at more. */
    private static void defense(
            SpaceContext context, Moon moon, GearSetup gear, BatterySetup batteries, Rockets rockets) {
        CyberEnteCore core = context.core();
        DefenseModule module = new DefenseModule(
                new DefenseModule.Services(
                        context.scheduler(),
                        context.messages(),
                        core.getMenus(),
                        gear.hitRules(),
                        new LaserBolts(context.plugin(), context.scheduler(), core.getBedrockPacks()),
                        rockets,
                        moon.zone()::isProtected,
                        player -> core.getParties().flatMap(parties -> parties.of(player)),
                        context.cyberEnte().getVanish()::isVanished,
                        context.features().when(Feature.DEFENSE),
                        batteries.lasers(),
                        context.config().getLasersPerPlayer()),
                moon.laserItem());
        module.listeners().forEach(context::listen);
        module.start(moon.lasers());
    }

    /** In the stations and in the space station; admins can put more of them anywhere. */
    private static LabelSource trashCans(SpaceContext context, MainStations stations, LobbySetup lobby) {
        BooleanSupplier enabled = context.features().when(Feature.TRASH_CANS);
        StationTrash built = new StationTrash(context.logger(), context.scheduler(), stations, enabled);
        context.features().onChange(Feature.TRASH_CANS, on -> {
            if (on) context.scheduler().runGlobal(built::buildMissing);
        });
        TrashModule module = new TrashModule(
                context.messages(),
                enabled,
                world -> Stream.concat(built.blocks(world).stream(), lobby.trashCans(world).stream())
                        .toList());
        context.listen(module.listener());
        context.core().getExtraItems().add(TrashCan.ID, enabled, () -> TrashCan.item(context.messages()));
        return module.labels();
    }

    @Override
    public void onDisable() {
        // Tasks first, so none touches a vehicle that is being removed
        Shutdown end = new Shutdown(getLogger());
        if (this.scheduler != null) end.now("tasks", this.scheduler::shutdown);
        if (this.cableCars != null) end.now("cable cars", this.cableCars::close);
        // Before the cars: somebody may sit in one
        if (this.tutorial != null && this.core != null) {
            boolean isFolia = this.core.getPlatform().isFolia();
            end.now("tutorial", () -> this.tutorial.close(isFolia));
        }
        // Then the items of players: what is still at the mouse later goes back into the inventory by itself
        if (this.shop != null) end.now("shop", this.shop::close);
        if (this.suits != null) end.now("suit bench", this.suits::closeBench);
        if (this.trade != null) end.now("station chest", this.trade::closeStationChest);
        if (this.extras != null) end.now("sidebars", this.extras::close);
        if (this.vehicles != null) end.now("vehicles", this.vehicles::close);
        if (this.suits != null) end.now("suits", this.suits::close);
        if (this.buildThings != null) end.now("build mode", this.buildThings::close);
        if (this.guards != null) end.now("guards", this.guards::close);
        // Lets queued work finish
        if (this.missions != null) end.now("missions", this.missions::close);
        if (this.races != null) end.now("races", this.races::close);
        if (this.trade != null) end.now("storage", this.trade::closeStorage);
        if (this.flags != null) end.now("flags", this.flags::close);
    }

    /** The missions for other plugins, see {@code docs/missions-api.md}. There once this plugin is enabled. */
    public Missions getMissions() {
        if (this.missions == null) throw new IllegalStateException("the plugin is not enabled");
        return this.missions.missions();
    }

    /** For worlds of {@code bukkit.yml}; {@code CyberEnte:MOON} from before works as well. */
    @Override
    public @Nullable ChunkGenerator getDefaultWorldGenerator(String worldName, @Nullable String id) {
        return this.core == null ? null : JavaPlugin.getPlugin(CyberEnte.class).getDefaultWorldGenerator(worldName, id);
    }
    // endregion

    private static Map<PlanetOre, OreItem> ores(Messages messages, Features features) {
        Map<PlanetOre, OreItem> ores = new EnumMap<>(PlanetOre.class);
        for (PlanetOre ore : PlanetOre.values()) {
            ores.put(ore, new OreItem(messages, ore, features.when(ore.planet())));
        }
        return Collections.unmodifiableMap(ores);
    }
}
