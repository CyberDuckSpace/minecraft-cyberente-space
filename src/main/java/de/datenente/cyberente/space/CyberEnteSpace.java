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
import de.datenente.cyberente.commands.help.HelpTopics;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildCommand;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.chicken.ChickenPlantListener;
import de.datenente.cyberente.space.chicken.ChickenReward;
import de.datenente.cyberente.space.chicken.RandomChickenReward;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceCommand;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbySetup;
import de.datenente.cyberente.space.mars.MarsGenerator;
import de.datenente.cyberente.space.missions.MissionBoard;
import de.datenente.cyberente.space.missions.MissionModule;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.MoonSides;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import de.datenente.cyberente.space.moon.laser.LaserListener;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.StationRooms;
import de.datenente.cyberente.space.moon.station.StationTunnel;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.terrain.MoonGenerator;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.OreListener;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.recipes.RandomRecipeListener;
import de.datenente.cyberente.space.recipes.RandomRecipes;
import de.datenente.cyberente.space.recipes.RecipeDiscoveries;
import de.datenente.cyberente.space.recipes.RecipesCommand;
import de.datenente.cyberente.space.scoreboard.SidebarCommand;
import de.datenente.cyberente.space.scoreboard.Sidebars;
import de.datenente.cyberente.space.shop.ShopModule;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitListener;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.vehicles.CarFleet;
import de.datenente.cyberente.space.vehicles.CarGarage;
import de.datenente.cyberente.space.vehicles.CarItem;
import de.datenente.cyberente.space.vehicles.CarMenu;
import de.datenente.cyberente.space.vehicles.CarModel;
import de.datenente.cyberente.space.vehicles.CarModels;
import de.datenente.cyberente.space.vehicles.CarServices;
import de.datenente.cyberente.space.vehicles.CarSettings;
import de.datenente.cyberente.space.vehicles.CarTag;
import de.datenente.cyberente.space.vehicles.CarViewers;
import de.datenente.cyberente.space.vehicles.HornSpeaker;
import de.datenente.cyberente.space.vehicles.SpaceWorlds;
import de.datenente.cyberente.space.vehicles.UfoDestinations;
import de.datenente.cyberente.space.vehicles.UfoDestinations.Kind;
import de.datenente.cyberente.space.vehicles.UfoFleet;
import de.datenente.cyberente.space.vehicles.UfoItem;
import de.datenente.cyberente.space.vehicles.UfoLanding;
import de.datenente.cyberente.space.vehicles.UfoListener;
import de.datenente.cyberente.space.vehicles.UfoServices;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.space.vehicles.VehicleConfig;
import de.datenente.cyberente.space.vehicles.VehicleListener;
import de.datenente.cyberente.space.warps.StationWarps;
import de.datenente.cyberente.space.worlds.WorldRules;
import de.datenente.cyberente.space.worlds.WorldsCommand;
import de.datenente.cyberente.space.worlds.WorldsMenu;
import de.datenente.cyberente.switches.SwitchedCommand;
import de.datenente.cyberente.switches.SwitchedRecipe;
import de.datenente.cyberente.utils.worlds.WorldType;
import de.datenente.cyberente.utils.worlds.WorldTypes;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Composition root of the space plugin: creates all services in {@link #onEnable()} and hands them on via constructors.
 * The shared services come from {@link CyberEnteCore}, the menu, help and commands from {@link CyberEnte}. The server
 * enables both first (see {@code paper-plugin.yml}).
 * Everything is always set up; the {@link Features} decide while the server runs what of it works.
 */
public final class CyberEnteSpace extends JavaPlugin {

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
            Feature.UFO,
            Feature.MOON,
            Feature.MISSIONS,
            Feature.MARS,
            Feature.LOBBY,
            Feature.SUIT,
            Feature.CHICKEN,
            Feature.RECIPES,
            Feature.WORLDS,
            Feature.SCOREBOARD,
            Feature.SHOP);

    private @Nullable CyberEnteCore core;

    /** Own scheduler, so the tasks of this plugin stop with it. */
    private @Nullable TaskScheduler scheduler;

    private @Nullable CarFleet carFleet;

    private @Nullable UfoFleet ufoFleet;

    private @Nullable Sidebars sidebars;

    private @Nullable MissionModule missions;

    /** What every part needs. */
    private record Context(
            CyberEnteCore core,
            CyberEnteServices cyberEnte,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Map<PlanetOre, OreItem> ores) {}

    /** What the missions need of the moon. */
    private record Moon(MoonStation station, StationZone zone, MoonCows cows, Meteoroids meteoroids) {}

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
        Features features = new Features(new SpaceConfig(getLogger(), dataDirectory));
        Context context = new Context(shared, services, taskScheduler, messages, features, ores(messages, features));

        listen(this.buildMode);
        Command carCommand = registerCar(context);
        Moon moon = registerWorlds(context);
        LobbySetup lobby = registerLobby(context);
        LandingPads pads = registerUfo(context, moon);
        new StationWarps(messages, services.getWarps(), features).add(moon.station(), pads);
        registerSuit(context);
        registerOres(context);
        MissionModule missionModule = registerMissions(context, moon, pads);
        this.missions = missionModule;
        Command shopCommand = registerShop(context, moon, pads);
        registerChickens(context);
        Command recipesCommand = registerRecipes(context);
        Command worldsCommand = registerWorldManagement(context);
        Command sidebarCommand = registerScoreboard(context, missionModule.board());
        registerCommands(
                services,
                List.of(
                        carCommand,
                        missionModule.command(),
                        shopCommand,
                        recipesCommand,
                        worldsCommand,
                        sidebarCommand,
                        lobby.returnCommand(),
                        new BuildCommand(this.buildMode, messages),
                        new SpaceCommand(features, taskScheduler, messages, getLogger(), services.getSwitchLinks())));
        registerHelp(services.getHelpTopics(), features);
    }

    @Override
    public void onDisable() {
        // Tasks first, so none touches a car or UFO that is being removed
        if (this.scheduler != null) this.scheduler.shutdown();
        if (this.sidebars != null) this.sidebars.stop();
        if (this.carFleet != null) this.carFleet.clean();
        if (this.ufoFleet != null) this.ufoFleet.clean();
        // Lets queued work finish
        if (this.missions != null) this.missions.close();
    }

    /** For worlds of {@code bukkit.yml}; {@code CyberEnte:MOON} from before works as well. */
    @Override
    public @Nullable ChunkGenerator getDefaultWorldGenerator(String worldName, @Nullable String id) {
        return this.core == null ? null : JavaPlugin.getPlugin(CyberEnte.class).getDefaultWorldGenerator(worldName, id);
    }
    // endregion

    // region Registration
    private void listen(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    /** Sets up the cars and their button in the quick menu; returns their command. */
    private Command registerCar(Context context) {
        CyberEnteCore core = context.core();
        Features features = context.features();
        Predicate<CarModel> allowed = model -> features.isOn(model.isBoat() ? Feature.BOATS : Feature.CARS);
        Path dataDirectory = getDataFolder().toPath();
        VehicleConfig.takeOver(getLogger(), dataDirectory.resolveSibling("CyberEnte"), dataDirectory);
        VehicleConfig config = new VehicleConfig(getLogger(), dataDirectory);
        CarModels models = CarModels.bundled(getLogger());
        CarServices services = new CarServices(
                this,
                core.getPlatform(),
                context.scheduler(),
                new CarViewers(core.getBedrockPlayers(), core.getResourcePackPlayers()::hasPack),
                context.messages(),
                CarSettings.of(config),
                new HornSpeaker(core.getResourcePackPlayers()::hasPack),
                new CarTag(models),
                new SpaceWorlds(core.getWorldsConfig()));
        CarItem carItem = new CarItem(context.messages(), services.tag());
        if (config.hasRecipes()) {
            carItem.registerRecipes(this, models);
            for (boolean boat : List.of(false, true)) {
                listen(new SwitchedRecipe(
                        recipe -> carItem.read(recipe.getResult())
                                .filter(car -> car.model().isBoat() == boat)
                                .isPresent(),
                        features.when(boat ? Feature.BOATS : Feature.CARS)));
            }
        }
        CarFleet fleet = new CarFleet(
                services, carItem, () -> features.isOn(Feature.CARS) || features.isOn(Feature.BOATS), allowed);
        CarGarage garage = new CarGarage(services, models, carItem, fleet, allowed);
        garage.addTo(core.getExtraItems());
        this.carFleet = fleet;
        listen(new VehicleListener<>(fleet));
        // The worlds are loaded by then
        context.scheduler().runGlobalLater(fleet::loadAll, 1L);
        for (Feature kind : List.of(Feature.CARS, Feature.BOATS)) {
            features.onChange(kind, on -> {
                if (on) fleet.loadAll();
                else fleet.hideDisabled();
            });
        }
        return registerCarMenu(context, garage);
    }

    private static Command registerCarMenu(Context context, CarGarage garage) {
        Messages messages = context.messages();
        QuickMenu quickMenu = context.cyberEnte().getQuickMenu();
        CarMenu carMenu =
                new CarMenu(new MenuDialogs(context.scheduler(), messages), messages, garage, quickMenu::open);
        quickMenu.addButton(new MenuButton(
                messages.text("menu.vehicle"),
                VehicleCommand.PERMISSION,
                garage::isEnabled,
                Material.MINECART,
                carMenu::carMenu));
        return new VehicleCommand(garage, carMenu, context.core().getBedrockPlayers(), messages);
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
        RoomAir air = new RoomAir();
        listen(air);
        StationZone zone =
                new StationZone(tasks, context.messages(), this.buildMode, features.when(Feature.STATION_BUILDING));
        listen(zone);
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
        MoonLasers lasers = new MoonLasers(
                this,
                tasks,
                laserItem,
                core.getResourcePackPlayers(),
                core.getBedrockPlayers(),
                features.when(Feature.LASERS));
        listen(new LaserListener(lasers, laserItem, tasks, context.messages()));
        Meteoroids meteoroids = new Meteoroids(tasks, lasers, features.when(Feature.METEOROIDS));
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
        return new Moon(station, zone, cows, meteoroids);
    }

    /** The floating lobby with everything around it. */
    private LobbySetup registerLobby(Context context) {
        addWorldType(context, new WorldType("LOBBY", new LobbyGenerator(), false), Feature.LOBBY);
        BooleanSupplier warps = context.cyberEnte().getFeatures().when(de.datenente.cyberente.features.Feature.WARPS);
        LobbySetup lobby = new LobbySetup(
                getLogger(), context.scheduler(), context.messages(), context.features(), this.buildMode, warps);
        lobby.listeners().forEach(this::listen);
        lobby.connect(context.cyberEnte().getMainSpawn(), context.core().getNetwork());
        return lobby;
    }

    private static void addWorldType(Context context, WorldType type, Feature feature) {
        WorldTypes types = context.core().getWorldTypes();
        types.register(type);
        types.offerWhile(type, context.features().when(feature));
    }

    private void registerSuit(Context context) {
        CyberEnteCore core = context.core();
        BooleanSupplier enabled = context.features().when(Feature.SUIT);
        SuitItems items = new SuitItems(context.messages());
        items.registerRecipes(this, context.ores().get(PlanetOre.MOON_CRYSTAL).create(1));
        listen(new SwitchedRecipe(recipe -> SuitItems.isSuit(recipe.getResult()), enabled));
        for (SuitPiece piece : SuitPiece.values()) {
            core.getExtraItems().add(piece.id(), enabled, () -> items.create(piece));
        }
        // Also while it is off: finished suits stay
        listen(new SuitListener(items, context.scheduler(), core.getResourcePackPlayers()::hasPack));
    }

    private LandingPads registerUfo(Context context, Moon moon) {
        CyberEnteCore core = context.core();
        Features features = context.features();
        UfoItem ufoItem = new UfoItem(context.messages());
        ufoItem.registerRecipe(this);
        listen(new SwitchedRecipe(recipe -> ufoItem.isUfo(recipe.getResult()), features.when(Feature.UFO)));
        core.getExtraItems().add("ufo", features.when(Feature.UFO), ufoItem::create);
        LandingPads pads = new LandingPads(
                getLogger(),
                context.scheduler(),
                moon.station(),
                features.when(Feature.STATION),
                features.when(Feature.MARS));
        pads.addRooms(this.stationRooms);
        pads.protect(moon.zone());
        new StationTunnel(getLogger(), context.scheduler(), moon.station(), pads).protect(moon.zone());
        listen(pads);
        features.onChange(Feature.MARS, on -> {
            if (on) pads.buildMissingOnMars();
        });
        UfoFleet fleet = new UfoFleet(
                new UfoServices(
                        this,
                        core.getPlatform(),
                        context.scheduler(),
                        new CarViewers(core.getBedrockPlayers(), core.getResourcePackPlayers()::hasPack),
                        context.messages(),
                        features.when(Feature.UFO)),
                ufoItem,
                destinations(features, pads, moon.station()));
        this.ufoFleet = fleet;
        listen(new VehicleListener<>(fleet));
        listen(new UfoListener(fleet, ufoItem));
        // The worlds are loaded by then
        context.scheduler().runGlobalLater(fleet::loadAll, 1L);
        features.onChange(Feature.UFO, on -> {
            if (on) fleet.loadAll();
            else fleet.hideDisabled();
        });
        return pads;
    }

    private static UfoDestinations destinations(Features features, LandingPads pads, MoonStation station) {
        return new UfoDestinations(List.of(
                new Kind(Feature.LOBBY, LobbyGenerator::isLobby, features.when(Feature.LOBBY), LobbyGenerator::docks),
                new Kind(Feature.MOON, MoonRules::isMoon, features.when(Feature.MOON), moon -> {
                    List<Location> pad = pads.landing(moon);
                    // No room for a pad, or it is not finished yet
                    return !pad.isEmpty()
                            ? pad
                            : station.landingPlace(moon).map(UfoLanding::around).orElse(List.of());
                }),
                new Kind(Feature.MARS, LandingPads::isMars, features.when(Feature.MARS), pads::landing)));
    }

    private static Map<PlanetOre, OreItem> ores(Messages messages, Features features) {
        Map<PlanetOre, OreItem> ores = new EnumMap<>(PlanetOre.class);
        for (PlanetOre ore : PlanetOre.values()) {
            ores.put(ore, new OreItem(messages, ore, features.when(ore.planet())));
        }
        return Collections.unmodifiableMap(ores);
    }

    private void registerOres(Context context) {
        listen(new OreListener(context.ores()));
        context.ores()
                .forEach((ore, item) -> context.core()
                        .getExtraItems()
                        .addPlain(ore.id(), context.features().when(ore.planet()), () -> item.create(1)));
    }

    private Command registerShop(Context context, Moon moon, LandingPads pads) {
        StationNpcs npcs = new StationNpcs(
                this,
                context.scheduler(),
                NpcViewers.of(context.core(), context.cyberEnte().getVanish()));
        npcs.start();
        ShopModule.Services services = new ShopModule.Services(
                this,
                context.core(),
                context.cyberEnte().getQuickMenu(),
                context.scheduler(),
                context.messages(),
                context.features(),
                npcs);
        return new ShopModule(services, moon.station(), pads).command();
    }

    private MissionModule registerMissions(Context context, Moon moon, LandingPads pads) {
        return new MissionModule(
                new MissionModule.Services(
                        this,
                        context.core(),
                        context.scheduler(),
                        context.messages(),
                        context.features(),
                        context.ores()),
                new MissionModule.Planets(moon.station(), pads, this.stationRooms, moon.cows(), moon.meteoroids()));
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

    /** {@code /worlds} and its button in the quick menu. */
    private Command registerWorldManagement(Context context) {
        CyberEnteCore core = context.core();
        Messages messages = context.messages();
        BooleanSupplier enabled = context.features().when(Feature.WORLDS);
        QuickMenu quickMenu = context.cyberEnte().getQuickMenu();
        WorldsMenu menu = new WorldsMenu(new MenuDialogs(context.scheduler(), messages), quickMenu::open);
        quickMenu.addButton(new MenuButton(
                messages.text("menu.worlds"), WorldsCommand.PERMISSION, enabled, Material.GRASS_BLOCK, menu::open));
        return new SwitchedCommand(
                new WorldsCommand(
                        getLogger(),
                        core.getWorldsConfig(),
                        core.getWorldTypes(),
                        core.getPlatform(),
                        context.scheduler(),
                        context.cyberEnte().getFlagRegistry(),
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

    private void registerHelp(HelpTopics topics, Features features) {
        topics.add(CyberEnteSpace.class, getLogger());
        for (Feature feature : HELP_TOPICS) {
            topics.showWhile(feature.id(), features.when(feature));
        }
    }

    private void registerCommands(CyberEnteServices cyberEnte, List<Command> commands) {
        cyberEnte.getHelp().addCommands(commands);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS, event -> BrigadierCommands.register(event.registrar(), commands));
    }
    // endregion
}
