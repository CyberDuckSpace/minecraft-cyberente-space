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
import de.datenente.cyberente.commands.brigadier.BrigadierCommands;
import de.datenente.cyberente.commands.help.HelpPlugin;
import de.datenente.cyberente.commands.help.HelpTopics;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.menu.PluginTab;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.root.FeaturesSubcommand;
import de.datenente.cyberente.root.RootCommand;
import de.datenente.cyberente.root.VersionSubcommand;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.AuctionModule;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.build.BuildCommand;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.cargo.CargoModule;
import de.datenente.cyberente.space.chicken.ChickenPlantListener;
import de.datenente.cyberente.space.chicken.ChickenReward;
import de.datenente.cyberente.space.chicken.RandomChickenReward;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.SpawnProtection;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.combat.gear.CombatGear;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.space.flags.FlagModule;
import de.datenente.cyberente.space.freight.FreightModule;
import de.datenente.cyberente.space.gravity.GravityModule;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.guards.GuardModule;
import de.datenente.cyberente.space.guns.GunModule;
import de.datenente.cyberente.space.life.LifeConfig;
import de.datenente.cyberente.space.life.LifeModule;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbySetup;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.mining.MiningModule;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.gear.ToolShop;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.MoonSides;
import de.datenente.cyberente.space.moon.air.AirInventoryListener;
import de.datenente.cyberente.space.moon.air.AirItem;
import de.datenente.cyberente.space.moon.air.AirItems;
import de.datenente.cyberente.space.moon.air.AirListener;
import de.datenente.cyberente.space.moon.laser.LaserConsole;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import de.datenente.cyberente.space.moon.laser.LaserListener;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.meteor.MeteorWeather;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.StationAir;
import de.datenente.cyberente.space.moon.station.StationBench;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.moon.station.StationStorage;
import de.datenente.cyberente.space.moon.station.StationTunnel;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.ZoneBorder;
import de.datenente.cyberente.space.moon.station.ZoneDecoration;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.OreListener;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.payments.Cashier;
import de.datenente.cyberente.space.payments.Payouts;
import de.datenente.cyberente.space.payments.SQLPayout;
import de.datenente.cyberente.space.planets.PlanetModule;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.recipes.RandomRecipeListener;
import de.datenente.cyberente.space.recipes.RandomRecipes;
import de.datenente.cyberente.space.recipes.RecipeDiscoveries;
import de.datenente.cyberente.space.recipes.RecipesCommand;
import de.datenente.cyberente.space.scoreboard.SidebarCommand;
import de.datenente.cyberente.space.scoreboard.Sidebars;
import de.datenente.cyberente.space.shop.FlagShop;
import de.datenente.cyberente.space.shop.SalesDatabase;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.stationchest.StationChestModule;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageConfig;
import de.datenente.cyberente.space.storage.StorageModule;
import de.datenente.cyberente.space.suit.SuitRules;
import de.datenente.cyberente.space.suit.SuitSetup;
import de.datenente.cyberente.space.upgrades.gear.GearUpgrades;
import de.datenente.cyberente.space.vehicles.Freighters;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import de.datenente.cyberente.space.warps.StationWarps;
import de.datenente.cyberente.space.warps.WorldWarps;
import de.datenente.cyberente.space.worlds.WorldRules;
import de.datenente.cyberente.space.worlds.WorldsCommand;
import de.datenente.cyberente.space.worlds.WorldsMenu;
import de.datenente.cyberente.utils.Shutdown;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import de.datenente.cyberente.warps.Warps;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Composition root of the space plugin: creates all services in {@link #onEnable()} and hands them on via constructors.
 * The shared services come from {@link CyberEnteCore}, the menu, help and commands from {@link CyberEnte}. The server
 * enables both first (see {@code paper-plugin.yml}).
 * Everything is always set up; the {@link Features} decide while the server runs what of it works.
 */
public final class CyberEnteSpace extends JavaPlugin {

    static final String FEATURES_PERMISSION = "cyberente.space.features";

    private final StationRooms stationRooms = new StationRooms();

    /** Who builds in protected places. */
    private final BuildMode buildMode = new BuildMode();

    static final String MOON_TYPE = "MOON";

    private static final String CORE = "CyberEnte-Core";

    /** The first tick comes after the start: all plugins have added their recipes. */
    private static final long RECIPE_LOAD_DELAY_TICKS = 2L;

    /** Features with a help topic of the same name. */
    static final List<Feature> HELP_TOPICS = List.of(
            Feature.VEHICLE,
            Feature.RACES,
            Feature.UFO,
            Feature.SHIPS,
            Feature.PLANES,
            Feature.MOON,
            Feature.MISSIONS,
            Feature.MARS,
            Feature.EARTH,
            Feature.VERDANIA,
            Feature.LOBBY,
            Feature.SUIT,
            Feature.CHICKEN,
            Feature.RECIPES,
            Feature.FLAGS,
            Feature.WORLDS,
            Feature.SCOREBOARD,
            Feature.SHOP,
            Feature.STORAGE,
            Feature.AUCTION,
            Feature.PICKUP_ORDERS,
            Feature.CARGO_BOXES);

    /** Features with only a line in another topic. */
    private static final List<Feature> HELP_LINES = List.of(
            Feature.ROCKETS,
            Feature.ARMORED_CAR,
            Feature.TRACTOR_BEAM,
            Feature.COMBAT_GEAR,
            Feature.ZONE_BORDER,
            Feature.AIR_GENERATOR,
            Feature.BASES,
            Feature.NETHER,
            Feature.END,
            Feature.SAFE_ZONES,
            Feature.GUARDS,
            Feature.METEOR_SHOWERS,
            Feature.MOON_MONSTERS,
            Feature.MARS_MONSTERS,
            Feature.MARS_ANIMALS,
            Feature.VERDANIA_ANIMALS,
            Feature.GRAVITY_LASER,
            Feature.GUNS,
            Feature.MINING_TOOLS,
            Feature.SUIT_MODULES,
            Feature.COMBAT_SUIT,
            Feature.UPGRADES,
            Feature.STORAGE,
            Feature.STATION_CHEST,
            Feature.PICKUP_ORDERS,
            Feature.WORLD_WARPS,
            Feature.FLAG_SHOP,
            Feature.SELLING,
            Feature.STATION_SHOPS,
            Feature.OWN_GEAR);

    private @Nullable CyberEnteCore core;

    /** Own scheduler, so the tasks of this plugin stop with it. */
    private @Nullable TaskScheduler scheduler;

    private @Nullable VehicleModule vehicles;

    private @Nullable Sidebars sidebars;

    private @Nullable SuitSetup suits;

    private @Nullable MissionModule missions;

    private @Nullable GuardModule guards;

    private @Nullable StorageModule storage;

    /** For what else is too heavy than the cargo of missions. */
    private @Nullable HeavyObjects heavyObjects;

    private @Nullable StationChestModule stationChest;
    private @Nullable RaceModule races;
    private @Nullable ShopModule shop;

    /** Null as long as CyberEnte has them itself (up to 3.11.6). */
    private @Nullable FlagModule flags;

    /** What every part needs. */
    private record Context(
            CyberEnteCore core,
            CyberEnteServices cyberEnte,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Map<PlanetOre, OreItem> ores) {}

    /** What the pads and the missions need of the moon. */
    private record Moon(
            MoonStation station,
            StationZone zone,
            RoomAir air,
            MoonCows cows,
            Meteoroids meteoroids,
            LifeConfig life) {}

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
        SpaceConfig config = new SpaceConfig(getLogger(), dataDirectory);
        Features features = new Features(config);
        Context context = new Context(shared, services, taskScheduler, messages, features, ores(messages, features));

        listen(this.buildMode);
        Moon moon = registerWorlds(context);
        LobbySetup lobby = registerLobby(context);
        LandingPads pads = registerPads(context, moon);
        PlanetModule planets = new PlanetModule(
                this, shared, taskScheduler, messages, features, services.getTravelFade(), moon.zone());
        registerWarps(context, moon, pads, planets.stations());
        WayCompass compass = new WayCompass(taskScheduler, messages);
        listen(compass);
        CombatConfig combat = CombatConfig.load(dataDirectory, getLogger());
        BaseModule bases = registerBases(context, moon, pads, planets.stations(), compass);
        GearUpgrades upgrades = new GearUpgrades(dataDirectory, getLogger(), messages, features);
        this.vehicles = new VehicleModule(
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
                        services.getTravelFade(),
                        config),
                moon.station(),
                pads,
                planets.stations(),
                hitRules(context, moon),
                combat.car(),
                upgrades.tractorBeam());
        this.suits = registerSuit(context, moon, pads, upgrades);
        registerOres(context, registerMining(context, upgrades));
        StationNpcs npcs = new StationNpcs(this, taskScheduler, NpcViewers.of(shared, services.getVanish()));
        npcs.start();
        ShopModule shopModule = registerShop(context, npcs, moon, pads, planets.stations(), bases, this.suits.rules());
        this.shop = shopModule;
        MissionModule missionModule = registerMissions(
                context, moon, pads, planets.stations(), bases, compass, shopModule.guide(), combat, upgrades);
        missionModule.rescued().forEach(this.vehicles.rescueShips()::welcome);
        this.missions = missionModule;
        this.guards = new GuardModule(this, taskScheduler, messages, features, moon.zone(), hitRules(context, moon));
        Command auctionCommand = registerStorage(
                context,
                moon,
                pads,
                bases,
                this.vehicles.freighters(),
                StorageConfig.load(config, dataDirectory, getLogger()));
        RaceModule raceModule = registerRaces(context, this.vehicles);
        this.races = raceModule;
        registerChickens(context);
        registerLife(context, moon, missionModule.board());
        Command recipesCommand = registerRecipes(context);
        FlagModule flagModule = registerFlags(context, moon);
        this.flags = flagModule;
        if (flagModule != null) FlagShop.open(this, shared, taskScheduler, messages, features, npcs, flagModule);
        Command worldsCommand = registerWorldManagement(
                context, flagModule == null ? services.getFlagRegistry()::removeWorld : flagModule::removeWorld);
        Command sidebarCommand = registerScoreboard(context, missionModule.board());
        registerCommands(
                services,
                List.of(
                        this.vehicles.command(),
                        missionModule.command(),
                        bases.command(),
                        shopModule.command(),
                        this.suits.command(),
                        auctionCommand,
                        raceModule.command(),
                        recipesCommand,
                        worldsCommand,
                        sidebarCommand,
                        lobby.returnCommand(),
                        new BuildCommand(this.buildMode, messages)));
        registerRoot(services, root(shared, features, messages));
        registerHelp(services.getHelpTopics(), features, core);
    }

    @Override
    public void onDisable() {
        // Tasks first, so none touches a vehicle that is being removed
        Shutdown end = new Shutdown(getLogger());
        if (this.scheduler != null) end.now("tasks", this.scheduler::shutdown);
        // Then the items of players: what is still at the mouse later goes back into the inventory by itself
        if (this.shop != null) end.now("shop", this.shop::close);
        if (this.suits != null) end.now("suit bench", this.suits::closeBench);
        if (this.stationChest != null) end.now("station chest", this.stationChest::close);
        if (this.sidebars != null) end.now("sidebars", this.sidebars::stop);
        if (this.vehicles != null) end.now("vehicles", this.vehicles::close);
        if (this.suits != null) end.now("suits", this.suits::close);
        if (this.guards != null) end.now("guards", this.guards::close);
        // Lets queued work finish
        if (this.missions != null) end.now("missions", this.missions::close);
        if (this.races != null) end.now("races", this.races::close);
        if (this.storage != null) end.now("storage", this.storage::close);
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

    // region Registration
    private void registerWarps(Context context, Moon moon, LandingPads pads, List<PlanetStation> planets) {
        Warps warps = context.cyberEnte().getWarps();
        StationWarps stations = new StationWarps(context.messages(), warps, context.features());
        stations.add(moon.station(), pads);
        planets.forEach(stations::add);
        WorldWarps worlds = new WorldWarps(
                warps,
                context.features(),
                // Nobody has anything to do there without a race
                world -> stations.leadInto(world) || RaceGenerator.isRaceWorld(world));
        worlds.addAll();
        listen(worlds);
    }

    private void listen(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    /** The moon (survival, low gravity, cows with helmets, station, meteoroids, lasers) and Mars. */
    private Moon registerWorlds(Context context) {
        CyberEnteCore core = context.core();
        TaskScheduler tasks = context.scheduler();
        Features features = context.features();
        addWorldType(context, new WorldType(MOON_TYPE, new MoonGenerator(), true), Feature.MOON);
        addWorldType(context, new WorldType("MARS", new MarsGenerator(), true), Feature.MARS);

        MoonRules moonRules = new MoonRules(features.when(Feature.MOON));
        listen(moonRules);
        RoomAir air = new RoomAir(features.when(Feature.AIR_GENERATOR));
        listen(air);
        StationZone zone = new StationZone(tasks, context.messages(), this.buildMode);
        listen(zone);
        listen(new ZoneDecoration(zone));
        ZoneBorder border =
                new ZoneBorder(tasks, context.messages(), this.buildMode, zone, features.when(Feature.ZONE_BORDER));
        listen(border);
        border.start();
        core.getPlayerSettings().add(border.setting());
        WorldRules worldRules = new WorldRules(
                features,
                moonRules,
                air,
                world -> {
                    this.stationRooms.refresh(world);
                    zone.refresh(world);
                },
                tasks,
                context.messages());
        listen(worldRules);
        worldRules.start();
        context.cyberEnte()
                .getDayNight()
                .addSky(
                        new MoonSides(context.messages(), features.when(Feature.MOON), features.when(Feature.LOBBY))
                                ::bar);
        MoonCows cows = new MoonCows(this, tasks, core.getBedrockPlayers(), features.when(Feature.COWS));
        listen(cows);
        cows.start();

        LaserItem laserItem = new LaserItem(context.messages());
        laserItem.registerRecipe(this);
        listen(new SwitchedRecipe(recipe -> laserItem.isLaser(recipe.getResult()), features.when(Feature.LASERS)));
        core.getExtraItems().add("moon_laser", features.when(Feature.LASERS), laserItem::create);
        LaserConsole laserConsole = new LaserConsole(context.messages());
        MoonLasers lasers = new MoonLasers(
                this,
                tasks,
                laserItem,
                laserConsole,
                core.getResourcePackPlayers(),
                core.getBedrockPlayers(),
                features.when(Feature.LASERS));
        listen(new LaserListener(lasers, laserItem, laserConsole, tasks, context.messages()));
        LifeConfig life = LifeConfig.load(getDataFolder().toPath(), getLogger());
        BooleanSupplier isStormy = features.when(Feature.METEOR_SHOWERS);
        Meteoroids meteoroids = new Meteoroids(
                tasks,
                lasers,
                features.when(Feature.METEOROIDS),
                () -> isStormy.getAsBoolean() ? life.weather() : MeteorWeather.CALM,
                zone::isNear);
        meteoroids.start();
        core.getSummonables().add("moon_cow", features.when(Feature.COWS), cows::spawn);
        core.getSummonables().add("meteoroid", features.when(Feature.METEOROIDS), meteoroids::summon);

        MoonStation station = new MoonStation(getLogger(), tasks, lasers, features.when(Feature.STATION));
        listen(station);
        station.addRooms(this.stationRooms);
        station.protect(zone);
        features.onChange(Feature.STATION, on -> {
            if (on) station.buildMissing();
        });
        return new Moon(station, zone, air, cows, meteoroids, life);
    }

    /** The floating lobby with everything around it. */
    private LobbySetup registerLobby(Context context) {
        addWorldType(context, new WorldType("LOBBY", new LobbyGenerator(), false), Feature.LOBBY);
        BooleanSupplier warps = context.cyberEnte().getFeatures().when(de.datenente.cyberente.features.Feature.WARPS);
        LobbySetup lobby = new LobbySetup(
                this,
                context.scheduler(),
                context.messages(),
                context.features(),
                this.buildMode,
                warps,
                context.cyberEnte().getTravelFade());
        lobby.listeners().forEach(this::listen);
        lobby.connect(context.cyberEnte().getMainSpawn(), context.core().getNetwork());
        return lobby;
    }

    private static void addWorldType(Context context, WorldType type, Feature feature) {
        WorldTypes types = context.core().getWorldTypes();
        types.register(type);
        types.offerWhile(type, context.features().when(feature));
    }

    private SuitSetup registerSuit(Context context, Moon moon, LandingPads pads, GearUpgrades upgrades) {
        BooleanSupplier hasModules = context.features().when(Feature.SUIT_MODULES);
        StationBench bench = new StationBench(
                getLogger(),
                context.scheduler(),
                moon.station(),
                pads,
                hasModules,
                () -> context.messages().lines("suit.bench.sign"));
        context.features().onChange(Feature.SUIT_MODULES, on -> {
            if (on) bench.buildMissing();
        });
        return new SuitSetup(new SuitSetup.Services(
                this,
                context.core(),
                context.cyberEnte().getQuickMenu(),
                context.scheduler(),
                context.messages(),
                context.features(),
                context.ores(),
                context.cyberEnte().getVanish()::isVanished,
                moon.zone()::isProtected,
                upgrades.upgradables()));
    }

    private LandingPads registerPads(Context context, Moon moon) {
        Features features = context.features();
        LandingPads pads = new LandingPads(
                getLogger(),
                context.scheduler(),
                moon.station(),
                features.when(Feature.STATION),
                features.when(Feature.MARS));
        pads.addRooms(this.stationRooms);
        pads.protect(moon.zone());
        StationTunnel tunnel = new StationTunnel(getLogger(), context.scheduler(), moon.station(), pads);
        tunnel.protect(moon.zone());
        registerAirGenerators(context, moon, pads, tunnel);
        listen(pads);
        features.onChange(Feature.MARS, on -> {
            if (on) pads.buildMissingOnMars();
        });
        return pads;
    }

    /** Larger main stations, side bases and broken bases out in the worlds. */
    private BaseModule registerBases(
            Context context, Moon moon, LandingPads pads, List<PlanetStation> planets, WayCompass compass) {
        CyberEnteServices cyberEnte = context.cyberEnte();
        BaseModule.Services services = new BaseModule.Services(
                this,
                context.core(),
                cyberEnte.getWarps(),
                context.scheduler(),
                context.messages(),
                context.features(),
                compass,
                cyberEnte.getFeatures().when(de.datenente.cyberente.features.Feature.WARPS),
                moon.air()::changed);
        return new BaseModule(services, moon.station(), pads, planets, moon.zone());
    }

    /** The devices that give rooms their air, as items and in the stations. */
    private void registerAirGenerators(Context context, Moon moon, LandingPads pads, StationTunnel tunnel) {
        BooleanSupplier enabled = context.features().when(Feature.AIR_GENERATOR);
        Runnable changed = moon.air()::changed;
        AirItems items = new AirItems(context.messages());
        items.registerRecipes(this);
        listen(new SwitchedRecipe(recipe -> items.isAny(recipe.getResult()), enabled));
        for (AirItem item : items.all()) {
            context.core().getExtraItems().add(item.id(), enabled, () -> item.create(1));
        }
        listen(new AirInventoryListener());
        listen(new AirListener(
                items, context.messages(), enabled, WorldRules::isSpaceWorld, RoomAir::isComplete, changed));
        new StationAir(getLogger(), context.scheduler(), moon.station(), pads, tunnel, enabled, changed).start();
    }

    private static Map<PlanetOre, OreItem> ores(Messages messages, Features features) {
        Map<PlanetOre, OreItem> ores = new EnumMap<>(PlanetOre.class);
        for (PlanetOre ore : PlanetOre.values()) {
            ores.put(ore, new OreItem(messages, ore, features.when(ore.planet())));
        }
        return Collections.unmodifiableMap(ores);
    }

    private MiningModule registerMining(Context context, GearUpgrades upgrades) {
        return new MiningModule(
                this,
                context.core(),
                context.scheduler(),
                context.messages(),
                context.features(),
                context.ores().get(PlanetOre.MOON_CRYSTAL).create(1),
                upgrades.miningDrill(),
                upgrades.miningLaser());
    }

    private void registerOres(Context context, MiningModule mining) {
        listen(new OreListener(context.ores(), mining::luck));
        context.ores()
                .forEach((ore, item) -> context.core()
                        .getExtraItems()
                        .addPlain(ore.id(), context.features().when(ore.planet()), () -> item.create(1)));
    }

    private ShopModule registerShop(
            Context context,
            StationNpcs npcs,
            Moon moon,
            LandingPads pads,
            List<PlanetStation> planets,
            BaseModule bases,
            SuitRules suits) {
        ShopModule.Services services = new ShopModule.Services(
                this,
                context.core(),
                context.cyberEnte().getQuickMenu(),
                context.scheduler(),
                context.messages(),
                context.features(),
                npcs,
                suits);
        return new ShopModule(
                services,
                moon.station(),
                pads,
                planets,
                bases.directory(),
                () -> Objects.requireNonNull(this.storage).connection());
    }

    /** The storages of the stations, and what brings items into them; returns {@code /auction}. */
    private Command registerStorage(
            Context context,
            Moon moon,
            LandingPads pads,
            BaseModule smallBases,
            Freighters freighters,
            StorageConfig limits) {
        Features features = context.features();
        StationStorage chests = new StationStorage(
                getLogger(), context.scheduler(), moon.station(), pads, features.when(Feature.STORAGE));
        features.onChange(Feature.STORAGE, on -> {
            if (on) chests.buildMissing();
        });
        StationBases bases = new StationBases(moon.zone(), context.messages(), smallBases.directory());
        List<Class<?>> tables = Stream.of(
                        List.<Class<?>>of(SQLPayout.class),
                        AuctionModule.ENTITIES,
                        StationChestModule.ENTITIES,
                        FreightModule.ENTITIES,
                        RaceModule.ENTITIES,
                        SalesDatabase.ENTITIES)
                .flatMap(List::stream)
                .toList();
        StorageModule module = new StorageModule(
                this, context.core(), context.scheduler(), context.messages(), features, bases, limits, tables);
        this.storage = module;
        return registerTrade(context, module, bases, freighters);
    }

    /** Nobody is hit in the lobby, at the stations and within the spawn protection of the server. */
    private HitRules hitRules(Context context, Moon moon) {
        CyberEnteCore core = context.core();
        return new HitRules(
                place -> isProtected(moon, place.getBlock()) || SpawnProtection.covers(place),
                player -> core.getParties().flatMap(parties -> parties.of(player)),
                context.features().when(Feature.COMBAT_GEAR),
                // Some are asked for before there are suits
                target -> this.suits == null ? 1 : this.suits.laserShare(target));
    }

    private static boolean isProtected(Moon moon, Block block) {
        return moon.zone().isProtected(block) || LobbyGenerator.isLobby(block.getWorld());
    }

    /** The auction house and the pickup orders. */
    private Command registerTrade(Context context, StorageModule storage, StationBases bases, Freighters freighters) {
        CyberEnteCore core = context.core();
        AuctionConfig config = AuctionConfig.load(getDataFolder().toPath(), getLogger());
        Cashier cashier = new Cashier(new Payouts(storage.connection(), storage.server()), core::getMoney);
        this.stationChest = new StationChestModule(
                new StationChestModule.Services(this, core, context.scheduler(), context.messages(), bases),
                storage,
                cashier,
                context.features().when(Feature.STATION_CHEST));
        FreightModule freight = new FreightModule(
                new FreightModule.Services(
                        this, core, context.scheduler(), context.messages(), context.features(), bases, freighters),
                storage,
                cashier,
                config.orders(),
                CargoModule.itemBytes(context.messages()));
        CargoModule cargo = new CargoModule(
                new CargoModule.Services(
                        this,
                        core,
                        context.scheduler(),
                        context.messages(),
                        context.features(),
                        bases,
                        this.vehicles.cargoShips(),
                        this.heavyObjects),
                storage,
                freight,
                config.maxBoxes());
        this.vehicles.connect(cargo.ships());
        AuctionModule auction = new AuctionModule(
                new AuctionModule.Services(
                        this,
                        core,
                        context.cyberEnte().getQuickMenu(),
                        context.scheduler(),
                        context.messages(),
                        context.features(),
                        bases),
                storage,
                cashier,
                config.offers(),
                freight::open);
        return auction.command();
    }

    /** The stakes are in the database of the storage. */
    private RaceModule registerRaces(Context context, VehicleModule cars) {
        CyberEnteCore core = context.core();
        CyberEnteServices cyberEnte = context.cyberEnte();
        StorageModule database = Objects.requireNonNull(this.storage);
        return new RaceModule(
                new RaceModule.Services(
                        this,
                        core,
                        cyberEnte.getQuickMenu(),
                        context.scheduler(),
                        context.messages(),
                        context.features(),
                        this.buildMode,
                        cyberEnte.getTravelFade(),
                        cyberEnte.getMainSpawn()::location),
                database,
                new Cashier(new Payouts(database.connection(), database.server()), core::getMoney),
                cars.lentCars());
    }

    private MissionModule registerMissions(
            Context context,
            Moon moon,
            LandingPads pads,
            List<PlanetStation> planets,
            BaseModule bases,
            WayCompass compass,
            ToolShop tools,
            CombatConfig combat,
            GearUpgrades upgrades) {
        Predicate<Block> isProtected = block -> isProtected(moon, block);
        HitRules rules = hitRules(context, moon);
        GravityModule gravity = new GravityModule(
                this,
                context.core(),
                context.scheduler(),
                context.messages(),
                context.features(),
                rules,
                upgrades.gravityLaser());
        this.heavyObjects = gravity.objects();
        ItemStack crystal = context.ores().get(PlanetOre.MOON_CRYSTAL).create(1);
        GunModule guns = new GunModule(
                this,
                context.core(),
                context.scheduler(),
                context.messages(),
                context.features(),
                rules,
                new GunModule.Tracks(upgrades.laserGun(), upgrades.laserRifle()),
                crystal);
        CombatGear gear = new CombatGear(this, context.core(), context.messages(), context.features(), combat, crystal);
        return new MissionModule(
                new MissionModule.Services(
                        this,
                        context.core(),
                        context.scheduler(),
                        context.messages(),
                        context.features(),
                        compass,
                        context.ores(),
                        rules),
                new MissionModule.Planets(
                        moon.station(),
                        pads,
                        planets,
                        bases.directory(),
                        this.stationRooms,
                        moon.cows(),
                        moon.meteoroids()),
                new MissionModule.Heavy(gravity.laser(), gravity.objects(), this.vehicles.freighters(), isProtected),
                run -> Stream.of(guns.lend(run), gear.lend(run))
                        .flatMap(List::stream)
                        .toList(),
                tools);
    }

    /** Monsters and animals of Mars, monsters and showers of meteoroids on the moon. */
    private void registerLife(Context context, Moon moon, MissionBoard board) {
        LifeModule.Services services = new LifeModule.Services(
                this,
                context.core(),
                context.scheduler(),
                context.messages(),
                context.features(),
                moon.zone(),
                hitRules(context, moon),
                board);
        new LifeModule(services, moon.life(), moon.meteoroids());
    }

    private void registerChickens(Context context) {
        BooleanSupplier rewarded = context.features().when(Feature.CHICKEN_REWARD);
        ChickenReward random = new RandomChickenReward(context.messages());
        ChickenReward reward = location -> {
            if (rewarded.getAsBoolean()) random.grant(location);
        };
        listen(new ChickenPlantListener(
                context.scheduler(),
                reward,
                context.messages(),
                context.features().when(Feature.CHICKEN)));
    }

    /** The worlds with random recipes; returns their command. */
    private Command registerRecipes(Context context) {
        RandomRecipes recipes = new RandomRecipes(
                getLogger(),
                context.core().getWorldsConfig(),
                context.features().when(Feature.RECIPES));
        RecipeDiscoveries discoveries = new RecipeDiscoveries();
        listen(new RandomRecipeListener(recipes, discoveries, context.messages()));
        context.scheduler().runGlobalLater(() -> recipes.load(getServer().recipeIterator()), RECIPE_LOAD_DELAY_TICKS);
        return new RecipesCommand(recipes, discoveries, context.messages());
    }

    /** Null if CyberEnte is not updated yet and still has the flags. */
    private @Nullable FlagModule registerFlags(Context context, Moon moon) {
        if (FlagModule.isInCyberEnte()) {
            getLogger().info("CyberEnte still has the flags, they move here with its next update");
            return null;
        }
        FlagModule module = new FlagModule(new FlagModule.Services(
                this,
                context.core(),
                context.cyberEnte().getQuickMenu(),
                context.scheduler(),
                context.messages(),
                context.features(),
                (player, block) -> !isProtected(moon, block) && !moon.zone().isFixed(block)
                        || moon.zone().mayBuild(player)));
        registerCommands(context.cyberEnte(), List.of(module.command()));
        return module;
    }

    /** {@code /worlds} and its button in the quick menu. */
    private Command registerWorldManagement(Context context, Consumer<String> onDeleted) {
        CyberEnteCore core = context.core();
        Messages messages = context.messages();
        BooleanSupplier enabled = context.features().when(Feature.WORLDS);
        QuickMenu quickMenu = context.cyberEnte().getQuickMenu();
        WorldsMenu menu = new WorldsMenu(SpaceMenus.travel(core, messages), messages, quickMenu::open);
        quickMenu.addButton(new MenuButton(
                messages.text("menu.worlds"), WorldsCommand.PERMISSION, enabled, Material.GRASS_BLOCK, menu::open));
        return new SwitchedCommand(
                new WorldsCommand(
                        getLogger(),
                        core.getWorldsConfig(),
                        core.getWorldTypes(),
                        core.getPlatform(),
                        context.scheduler(),
                        context.cyberEnte().getTravelFade(),
                        onDeleted,
                        core.getCriticalWork(),
                        messages),
                enabled);
    }

    /** The sidebar and {@code /sidebar}, which hides it for a player. */
    private Command registerScoreboard(Context context, MissionBoard missionBoard) {
        CyberEnteCore core = context.core();
        BooleanSupplier enabled = context.features().when(Feature.SCOREBOARD);
        Sidebars bars = new Sidebars(
                getLogger(),
                context.scheduler(),
                core.getPlatform(),
                core.getBedrockPlayers(),
                core.getCoreConfig().getServerName(),
                List.of(getPluginMeta().getVersion(), core.getPluginMeta().getVersion()),
                context.messages(),
                core::getMoney,
                missionBoard);
        this.sidebars = bars;
        context.features().onChange(Feature.SCOREBOARD, on -> {
            if (on) bars.start();
            else bars.stop();
        });
        if (enabled.getAsBoolean()) bars.start();
        return new SwitchedCommand(
                new SidebarCommand(bars, context.messages()),
                () -> enabled.getAsBoolean() && core.getPlatform().supportsScoreboards());
    }

    private void registerHelp(HelpTopics topics, Features features, CyberEnteCore core) {
        topics.add(CyberEnteSpace.class, getLogger());
        for (Feature feature : HELP_TOPICS) {
            // The topic is the one of CyberEnte then
            if (feature == Feature.FLAGS && this.flags == null) continue;
            topics.showWhile(feature.id(), features.when(feature));
        }
        for (Feature feature : HELP_LINES) topics.feature(feature.id(), features.when(feature));
        topics.feature("party_missions", () -> core.getParties().isPresent());
    }

    /** {@code /space}. */
    private static RootCommand root(CyberEnteCore core, Features features, Messages messages) {
        PluginTab tab = new PluginTab("space", messages.text("plugin.space"), MenuIcon.of(Material.ENDER_EYE));
        return new RootCommand(
                        "space",
                        List.of(),
                        FEATURES_PERMISSION,
                        messages.raw("command.space.about"),
                        tab.name(),
                        messages)
                .add(new FeaturesSubcommand(
                        core.getSwitchBoard().add(tab, FEATURES_PERMISSION, "/space features", features, messages),
                        messages))
                .add(new VersionSubcommand("space", FEATURES_PERMISSION, messages));
    }

    private void registerRoot(CyberEnteServices cyberEnte, RootCommand root) {
        cyberEnte.getHelp().addRoot(HelpPlugin.SPACE, root);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> BrigadierCommands.register(event.registrar(), List.of(root)));
    }

    private void registerCommands(CyberEnteServices cyberEnte, List<Command> commands) {
        cyberEnte.getHelp().addCommands(commands);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS, event -> BrigadierCommands.register(event.registrar(), commands));
    }
    // endregion
}
