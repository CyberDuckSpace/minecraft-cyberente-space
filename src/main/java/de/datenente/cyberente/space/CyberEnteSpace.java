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
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BaseActions;
import de.datenente.cyberente.space.bases.BaseExtra;
import de.datenente.cyberente.space.bases.BaseModule;
import de.datenente.cyberente.space.bases.BaseOffers;
import de.datenente.cyberente.space.build.BuildCommand;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.space.flags.FlagModule;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.guards.GuardModule;
import de.datenente.cyberente.space.lobby.LobbySetup;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MainStations;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.planets.PlanetModule;
import de.datenente.cyberente.space.race.RaceModule;
import de.datenente.cyberente.space.shop.FlagShop;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.storage.StorageConfig;
import de.datenente.cyberente.space.suit.SuitSetup;
import de.datenente.cyberente.space.town.TownModule;
import de.datenente.cyberente.space.town.cable.CableCars;
import de.datenente.cyberente.space.town.times.PondTimes;
import de.datenente.cyberente.space.upgrades.gear.GearUpgrades;
import de.datenente.cyberente.space.vehicles.VehicleModule;
import de.datenente.cyberente.space.worlds.WorldChanges;
import de.datenente.cyberente.utils.Shutdown;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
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

    /** Null as long as CyberEnte has them itself (up to 3.11.6). */
    private @Nullable FlagModule flags;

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
                ores(messages, features),
                this.buildMode,
                new StationRooms());

        context.listen(this.buildMode);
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
        BaseModule bases = stations.bases(pads, planets.stations(), compass, () -> town.base(messages));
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
                        services.getTravelFade(),
                        config),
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
        StationNpcs npcs = new StationNpcs(this, taskScheduler, viewers);
        npcs.start();
        GamesModule games = worlds.games(npcs, gear.pack()::hasGames);
        Command recipesCommand = worlds.recipes(games, gear.pack()::hasGames);
        TradeSetup tradeSetup = new TradeSetup(context, moon);
        this.trade = tradeSetup;
        ShopModule shopModule = tradeSetup.shop(npcs, pads, planets.stations(), bases, suitSetup.rules());
        this.shop = shopModule;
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
                townSetup.goods());
        missionModule.rescued().forEach(vehicleModule.rescueShips()::welcome);
        this.missions = missionModule;
        this.guards = new GuardModule(
                this,
                taskScheduler,
                messages,
                features,
                moon.zone(),
                gear.hitRules(),
                new LaserBolts(this, taskScheduler, shared.getBedrockPacks()));
        Command auctionCommand = tradeSetup.storage(
                pads,
                bases,
                vehicleModule,
                missionSetup.heavyObjects(),
                StorageConfig.load(config, dataDirectory, getLogger()));
        RaceModule raceModule = tradeSetup.races(vehicleModule, games, gear.pack()::hasGames);
        this.races = raceModule;
        games.start();
        PondTimes pondTimes = townSetup.times(raceModule.times());
        townSetup.trade(missionModule, shopModule, pondTimes);
        BaseExtra fridolin = townSetup.residents(viewers, pondTimes, gear.pack()::hasInventions);
        townSetup.workshop(suitSetup, vehicleModule);
        this.cableCars = townSetup.cableCars(viewers);
        ExtraSetup extraSetup = new ExtraSetup(context, moon, commands);
        this.extras = extraSetup;
        extraSetup.chickens();
        extraSetup.snacks();
        missionSetup.life(missionModule.board());
        FlagModule flagModule = extraSetup.flags();
        this.flags = flagModule;
        if (flagModule != null) FlagShop.open(this, shared, taskScheduler, messages, features, npcs, flagModule);
        Command worldsCommand = worlds.management(
                flagModule == null ? services.getFlagRegistry()::removeWorld : flagModule::removeWorld);
        Command sidebarCommand = extraSetup.sidebars(missionModule.board());
        BaseActions baseActions = bases.actions(
                new BaseOffers(shopModule::goodsIn, missionModule::leadersIn, () -> games(messages, features)),
                fridolin);
        commands.register(List.of(
                vehicleModule.command(),
                missionModule.command(),
                bases.command(baseActions),
                shopModule.command(),
                suitSetup.command(),
                auctionCommand,
                worldsCommand,
                sidebarCommand,
                lobby.returnCommand(),
                games.command(),
                new BuildCommand(this.buildMode, messages)));
        commands.registerQuietly(List.of(
                raceModule.command(),
                recipesCommand,
                missionModule.oldCommand(),
                townSetup.command(baseActions, fridolin)));
        commands.root();
        commands.help(flagModule != null);
    }

    @Override
    public void onDisable() {
        // Tasks first, so none touches a vehicle that is being removed
        Shutdown end = new Shutdown(getLogger());
        if (this.scheduler != null) end.now("tasks", this.scheduler::shutdown);
        if (this.cableCars != null) end.now("cable cars", this.cableCars::close);
        // Then the items of players: what is still at the mouse later goes back into the inventory by itself
        if (this.shop != null) end.now("shop", this.shop::close);
        if (this.suits != null) end.now("suit bench", this.suits::closeBench);
        if (this.trade != null) end.now("station chest", this.trade::closeStationChest);
        if (this.extras != null) end.now("sidebars", this.extras::close);
        if (this.vehicles != null) end.now("vehicles", this.vehicles::close);
        if (this.suits != null) end.now("suits", this.suits::close);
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

    /** What can be played from the Space Station, for its menu. */
    private static List<Component> games(Messages messages, Features features) {
        List<Component> games = new ArrayList<>();
        if (features.isOn(Feature.LUCKY_ISLANDS)) games.add(messages.text("base.game.lucky"));
        if (features.isOn(Feature.RACES)) games.add(messages.text("base.game.races"));
        return games;
    }

    private static Map<PlanetOre, OreItem> ores(Messages messages, Features features) {
        Map<PlanetOre, OreItem> ores = new EnumMap<>(PlanetOre.class);
        for (PlanetOre ore : PlanetOre.values()) {
            ores.put(ore, new OreItem(messages, ore, features.when(ore.planet())));
        }
        return Collections.unmodifiableMap(ores);
    }
}
