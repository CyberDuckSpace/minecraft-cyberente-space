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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.Menus;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.settings.PlayerSetting;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.RocketItem;
import de.datenente.cyberente.space.combat.Rockets;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.compass.PlaceList;
import de.datenente.cyberente.space.compass.WayCompass;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.features.SpaceConfig;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.Runway;
import de.datenente.cyberente.space.planets.PlanetStation;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.vehicles.backup.BackupDatabase;
import de.datenente.cyberente.space.vehicles.backup.SQLVehicleBackup;
import de.datenente.cyberente.space.vehicles.backup.VehicleBackups;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockCar;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockEntities;
import de.datenente.cyberente.space.vehicles.car.ArmorListener;
import de.datenente.cyberente.space.vehicles.car.CarFleet;
import de.datenente.cyberente.space.vehicles.car.CarGarage;
import de.datenente.cyberente.space.vehicles.car.CarItem;
import de.datenente.cyberente.space.vehicles.car.CarServices;
import de.datenente.cyberente.space.vehicles.car.CarSettings;
import de.datenente.cyberente.space.vehicles.car.CarTag;
import de.datenente.cyberente.space.vehicles.car.LentCars;
import de.datenente.cyberente.space.vehicles.controls.ControlGroup;
import de.datenente.cyberente.space.vehicles.controls.ControlMenu;
import de.datenente.cyberente.space.vehicles.controls.ControlStorage;
import de.datenente.cyberente.space.vehicles.controls.ControlStyle;
import de.datenente.cyberente.space.vehicles.controls.DriverControls;
import de.datenente.cyberente.space.vehicles.controls.PacketBar;
import de.datenente.cyberente.space.vehicles.controls.SQLVehicleControls;
import de.datenente.cyberente.space.vehicles.engine.EngineSpeaker;
import de.datenente.cyberente.space.vehicles.horn.HornGroup;
import de.datenente.cyberente.space.vehicles.horn.HornMenu;
import de.datenente.cyberente.space.vehicles.horn.HornSpeaker;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import de.datenente.cyberente.space.vehicles.owners.OwnerRules;
import de.datenente.cyberente.space.vehicles.owners.Owners;
import de.datenente.cyberente.space.vehicles.ship.LandingQueue;
import de.datenente.cyberente.space.vehicles.ship.ParkingPlaces;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations;
import de.datenente.cyberente.space.vehicles.ship.ShipDestinations.Kind;
import de.datenente.cyberente.space.vehicles.ship.ShipKind;
import de.datenente.cyberente.space.vehicles.ship.ShipLanding;
import de.datenente.cyberente.space.vehicles.ship.ShipModels;
import de.datenente.cyberente.space.vehicles.ship.ShipServices;
import de.datenente.cyberente.space.vehicles.ship.ShipTag;
import de.datenente.cyberente.space.vehicles.ship.ShipTraffic;
import de.datenente.cyberente.space.vehicles.ship.Shipyard;
import de.datenente.cyberente.space.vehicles.ship.animals.AnimalItems;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueShips;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoLink;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoShips;
import de.datenente.cyberente.space.vehicles.ship.cargo.Freighters;
import de.datenente.cyberente.space.vehicles.ship.flight.PlaneServices;
import de.datenente.cyberente.space.vehicles.weapons.GunServices;
import de.datenente.cyberente.travel.TravelFade;
import de.datenente.cyberente.updater.Version;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the vehicles together: cars, boats, the UFO, the other spaceships and the planes, with their items and {@code /vehicle}. */
public final class VehicleModule {

    /**
     * What every part of the plugin needs.
     *
     * @param runways where the runway of a world is
     * @param isInPack whether the pack of the server is at least this version
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            WayCompass compass,
            PlaceList bases,
            Function<World, Optional<Runway>> runways,
            Function<World, List<Location>> pads,
            TravelFade fade,
            SpaceConfig config,
            Predicate<Version> isInPack) {}

    /** Everything in {@code vehicle-models.json} that somebody can have. */
    private static final List<Feature> CAR_KINDS = List.of(Feature.CARS, Feature.ARMORED_CAR, Feature.BOATS);

    private final Services services;
    private final CarViewers viewers;
    private final Shipyard ships;
    private final Track<BeamBoost> beamLevels;
    private final CargoLink cargo = new CargoLink();
    private final Vehicles vehicles = new Vehicles();
    private final Owners owners;
    private final VehicleWords words = new VehicleWords();
    private final Command command;
    private volatile BedrockEntities bedrockEntities = BedrockEntities.NONE;
    private final Menus menus;
    private VehicleMenus vehicleMenus;
    private LentCars lentCars;
    private CarItem carItem;

    private final ControlStorage controlStorage;
    private final VehicleBackups backups;
    private final DriverControls controls;
    private final ControlStyle style;
    private final ControlMenu controlMenu;
    private final PlayerSetting engineSounds;

    /**
     * @param station where the ships land on the moon as long as it has no landing pad
     * @param pads the landing pads on the moon and on Mars
     * @param planets the stations of the other planets
     * @param hits who can be shot at
     * @param armored how strong the armoured car is
     */
    public VehicleModule(
            Services services,
            MoonStation station,
            LandingPads pads,
            List<PlanetStation> planets,
            HitRules hits,
            CombatConfig.ArmoredCar armored,
            Track<BeamBoost> beamLevels) {
        this.services = services;
        this.beamLevels = beamLevels;
        CyberEnteCore core = services.core();
        this.viewers =
                new CarViewers(core.getBedrockPlayers(), core.getResourcePackPlayers()::hasPack, services.isInPack());
        this.owners = new Owners(
                new OwnerRules(
                        Duration.ofMinutes(services.config().getVehicleUnusedMinutes()),
                        Duration.ofMinutes(services.config().getVehicleAwayMinutes()),
                        System.currentTimeMillis()),
                Owners.SERVER,
                player -> core.getParties().flatMap(parties -> parties.of(player)),
                System::currentTimeMillis,
                services.messages());
        this.controlStorage = new ControlStorage(
                core.getDatabases()
                        .openShared(
                                core.getCoreConfig().getSharedDatabase(), services.plugin(), SQLVehicleControls.class),
                core.getCoreConfig().getDataScopes().key(DataKind.SPACE));
        this.backups = new VehicleBackups(
                services.plugin().getLogger(),
                services.scheduler(),
                new BackupDatabase(
                        core.getDatabases().openFor(services.plugin(), SQLVehicleBackup.class),
                        core.getCoreConfig().getDataScopes().key(DataKind.SPACE),
                        core.getCoreConfig().getServerId(),
                        System::currentTimeMillis),
                VehicleBackups::dataOf);
        listen(this.backups);
        // The worlds are loaded by then
        services.scheduler().runGlobalLater(this.backups::start, 1L);
        this.style = new ControlStyle(core.getSettingStore(), services.messages());
        this.menus =
                core.getMenus().in(core.getMenuAreas().add(SpaceMenus.tab(services.messages()), this.style.area()));
        this.controls = new DriverControls(
                services.scheduler(),
                services.messages(),
                this.controlStorage::load,
                this.controlStorage::save,
                this.style);
        listen(this.controls);
        this.controlMenu = new ControlMenu(this.menus, services.messages(), this.controls, this.style, this.viewers);
        for (ControlGroup group : ControlGroup.values()) {
            core.getMenuAreas().addSetting(this.style.area(), this.controlMenu.setting(group, this::isOn));
        }
        this.engineSounds = EngineSpeaker.setting(core.getPlayerSettings(), services.messages())
                .onlyFor(player -> Stream.of(ControlGroup.values()).anyMatch(this::isOn));
        core.getMenuAreas().addSetting(this.style.area(), this.engineSounds);
        VehicleConfig config = config();
        ShipModels shipModels = ShipModels.bundled(services.plugin().getLogger());
        LaserBolts bolts = new LaserBolts(services.plugin(), services.scheduler(), core.getBedrockPacks());
        GunServices guns = new GunServices(services.scheduler(), services.messages(), hits, rockets(hits), bolts);
        CarServices car = carServices(config, shipModels, guns, armored);
        ShipDestinations destinations =
                new ShipDestinations(destinations(station, pads, planets), SpaceMode.of(core)::hasTrade);
        this.ships = ships(car, shipModels, config, destinations);
        this.command = command(cars(car, config), destinations, car.vehicle().horns());
    }

    private boolean isOn(ControlGroup group) {
        Features features = this.services.features();
        return switch (group) {
            case CAR -> features.isOn(Feature.CARS);
            case BOAT -> features.isOn(Feature.BOATS);
            case SHIP -> features.isOn(Feature.UFO) || features.isOn(Feature.SHIPS);
            case PLANE -> features.isOn(Feature.PLANES);
        };
    }

    // region Every kind
    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    /** The vehicles of a fleet are there as long as their feature is on. */
    private void open(Fleet<?> fleet, Feature... kinds) {
        this.vehicles.add(fleet);
        this.backups.add(fleet);
        listen(new VehicleListener<>(fleet, new VehicleDye(this.services.messages(), this.owners)));
        listen(new DriverListener(fleet));
        // The worlds are loaded by then
        this.services.scheduler().runGlobalLater(fleet::loadAll, 1L);
        for (Feature kind : kinds) {
            this.services.features().onChange(kind, on -> {
                if (on) fleet.loadAll();
                else fleet.hideDisabled();
            });
        }
    }
    // endregion

    private void findBedrockEntities() {
        this.bedrockEntities = BedrockEntities.find(
                this.services.plugin(),
                () -> this.services.features().isOn(Feature.BEDROCK_CARS),
                player ->
                        BedrockCar.isIn(this.services.core().getBedrockPacks().version(player, BedrockPacks.CYBERENTE)),
                this::showAgain);
    }

    /** Everybody sees the vehicles anew. On any thread. */
    private void showAgain() {
        this.services.plugin().getServer().getOnlinePlayers().forEach(this.vehicles::showTo);
    }

    // region Cars and boats
    private VehicleConfig config() {
        Logger logger = this.services.plugin().getLogger();
        Path dataDirectory = this.services.plugin().getDataFolder().toPath();
        VehicleConfig.takeOver(logger, dataDirectory.resolveSibling("CyberEnte"), dataDirectory);
        return new VehicleConfig(logger, dataDirectory);
    }

    private CarServices carServices(
            VehicleConfig config, ShipModels ships, GunServices guns, CombatConfig.ArmoredCar armored) {
        CyberEnteCore core = this.services.core();
        CarTag tag = new CarTag(CarModels.bundled(this.services.plugin().getLogger()));
        return new CarServices(
                this.services.plugin(),
                core.getPlatform(),
                this.services.scheduler(),
                this.viewers,
                () -> this.bedrockEntities,
                this.services.messages(),
                CarSettings.of(config),
                new VehicleServices(
                        this.viewers,
                        this.services.messages(),
                        this.words,
                        new Horns(
                                this.services.scheduler(),
                                core.getSettingStore(),
                                config::getHorn,
                                new HornSpeaker(core.getResourcePackPlayers()::hasPack),
                                tag),
                        EngineSpeaker.of(core.getSettingStore(), core.getResourcePackPlayers()::hasPack),
                        this.controls,
                        new PacketBar(this.services.plugin().getLogger()),
                        this.services.compass(),
                        VehicleMenus.later(() -> this.vehicleMenus),
                        this.owners,
                        this.backups),
                guns,
                armored,
                tag,
                new ParkingSpace(root -> shape(root.getPersistentDataContainer(), tag, ships)),
                new SpaceWorlds(core.getWorldsConfig()));
    }

    /** Vehicles of a kind that is off are not in the way: nobody sees them. */
    private Optional<VehicleShape> shape(PersistentDataContainerView root, CarTag tag, ShipModels ships) {
        Features features = this.services.features();
        if (tag.isCar(root)) {
            CarModel model = tag.read(root).model();
            return features.isOn(model.feature()) ? Optional.of(model.shape()) : Optional.empty();
        }
        return ShipTag.read(root)
                .filter(ship -> features.isOn(ship.kind().feature()))
                .map(ship -> ships.of(ship.kind()).shape());
    }

    private CarGarage cars(CarServices car, VehicleConfig config) {
        Features features = this.services.features();
        Predicate<CarModel> allowed = model -> features.isOn(model.feature());
        CarModels models = car.tag().models();
        CarItem item = new CarItem(this.services.messages(), car.tag());
        this.carItem = item;
        if (config.hasRecipes()) {
            item.registerRecipes(this.services.plugin(), models);
            for (Feature kind : CAR_KINDS) {
                listen(new SwitchedRecipe(
                        recipe -> item.read(recipe.getResult())
                                .filter(made -> made.model().feature() == kind)
                                .isPresent(),
                        features.when(kind)));
            }
        }
        CarFleet fleet = new CarFleet(
                car,
                item,
                () -> Stream.of(Feature.CARS, Feature.BOATS, Feature.DUCK_TOWN).anyMatch(features::isOn),
                allowed);
        open(
                fleet,
                Stream.concat(CAR_KINDS.stream(), Stream.of(Feature.DUCK_TOWN)).toArray(Feature[]::new));
        features.onChange(Feature.BEDROCK_CARS, on -> showAgain());
        // Geyser knows its entities only when it has started, and that is after the worlds
        this.services.scheduler().runGlobalLater(this::findBedrockEntities, 1L);
        listen(new ArmorListener(fleet, car.armored()));
        this.lentCars = new LentCars(this.services.scheduler(), fleet, car.tag());
        listen(this.lentCars);
        CarGarage garage = new CarGarage(models, item, allowed);
        garage.addTo(this.services.core().getExtraItems());
        return garage;
    }

    /** {@code /vehicle} and its button in the quick menu. */
    private Command command(CarGarage garage, ShipDestinations destinations, Horns horns) {
        Messages messages = this.services.messages();
        QuickMenu quickMenu = this.services.quickMenu();
        CyberEnteCore core = this.services.core();
        WayCompass compass = this.services.compass();
        TravelMenu travel = new TravelMenu(
                SpaceMenus.travel(core, messages),
                messages,
                this.services.scheduler(),
                destinations,
                this.ships.hangar(),
                compass,
                this.services.bases());
        compass.add(travel::offer);
        HornMenu hornMenu = new HornMenu(this.menus, messages, horns, this.vehicles);
        this.vehicleMenus =
                new OnboardMenu(this.menus, messages, this.vehicles, travel, hornMenu, this.controlMenu, this.style);
        FootMenu foot = new FootMenu(
                this.menus,
                messages,
                hornMenu,
                this.controlMenu,
                quickMenu::open,
                () -> HornGroup.IN_USE.stream().filter(this::isOn).toList(),
                () -> Stream.of(ControlGroup.values()).filter(this::isOn).toList());
        quickMenu.addButton(new MenuButton(
                messages.text("menu.vehicle"),
                VehicleCommand.PERMISSION,
                () -> garage.isEnabled() || this.ships.hangar().isEnabled(),
                Material.MINECART,
                player -> openMenu(player, foot)));
        return new VehicleCommand(
                garage,
                this.ships.hangar(),
                player -> openMenu(player, foot),
                foot,
                hornMenu,
                new ActionCommands(this.vehicles, this.ships.hangar(), travel, this.words, messages),
                messages);
    }

    private void openMenu(Player player, FootMenu foot) {
        if (this.vehicles.drivenBy(player).isPresent()) this.vehicleMenus.aboard(player);
        else foot.open(player);
    }

    private boolean isOn(HornGroup group) {
        return isOn(
                switch (group) {
                    case CAR, BUS -> ControlGroup.CAR;
                    case BOAT -> ControlGroup.BOAT;
                    case SHIP -> ControlGroup.SHIP;
                    case PLANE -> ControlGroup.PLANE;
                });
    }
    // endregion

    // region Spaceships
    /** @param car knows the cars, and has what is the same for all vehicles */
    private Shipyard ships(CarServices car, ShipModels models, VehicleConfig config, ShipDestinations destinations) {
        CyberEnteCore core = this.services.core();
        Features features = this.services.features();
        LandingQueue queue = new LandingQueue();
        ShipServices ship = new ShipServices(
                this.services.plugin(),
                core.getPlatform(),
                this.services.scheduler(),
                this.viewers,
                this.services.messages(),
                models,
                new RescueShips(),
                new AnimalItems(this.services.messages(), this.services.plugin().getLogger()),
                config.getMaxAnimalsInUfo(),
                config.isBeamMovingPlayers(),
                car.parking(),
                new ShipTraffic(models, root -> car.tag().isCar(root.getPersistentDataContainer()), queue),
                queue,
                new ParkingPlaces(this.services.pads(), car.guns().hits()::isProtected),
                car.vehicle(),
                car.guns(),
                this.cargo,
                features.when(Feature.TRACTOR_BEAM),
                this.beamLevels,
                planes(),
                this.services.fade());
        Shipyard yard = new Shipyard(ship, destinations, features::isOn);
        if (config.hasShipRecipes()) yard.registerRecipes();
        for (ShipKind kind : ShipKind.values()) {
            core.getExtraItems()
                    .addVariants(
                            kind.id(),
                            features.when(kind.feature()),
                            List.of(ExtraItems.Choice.listed("color", CarColors.NAMES)),
                            chosen -> yard.items().create(kind, chosen.get("color")));
        }
        yard.listeners().forEach(this::listen);
        yard.fleets().forEach((feature, fleet) -> {
            listen(new SwitchedRecipe(recipe -> fleet.isItem(recipe.getResult()), features.when(feature)));
            open(fleet, feature);
        });
        return yard;
    }

    private PlaneServices planes() {
        CyberEnteCore core = this.services.core();
        PlaneServices planes = PlaneServices.of(core.getSettingStore(), this.services.runways());
        core.getMenuAreas()
                .addSetting(
                        this.style.area(),
                        planes.setting(core.getPlayerSettings(), this.services.messages())
                                .onlyFor(player ->
                                        player.hasPermission(VehicleCommand.PERMISSION) && isOn(ControlGroup.PLANE)));
        return planes;
    }

    /** The rockets of the fighter and the armoured car with their ammunition. */
    private Rockets rockets(HitRules hits) {
        CyberEnteCore core = this.services.core();
        BooleanSupplier enabled = this.services.features().when(Feature.ROCKETS);
        RocketItem item = new RocketItem(this.services.messages());
        item.registerRecipe(this.services.plugin());
        listen(new SwitchedRecipe(recipe -> RocketItem.isRocket(recipe.getResult()), enabled));
        // They are paper: no book and no map
        listen(new CraftingGuard(List.of(RocketItem::isRocket)));
        core.getExtraItems().add(RocketItem.ID, enabled, item::create);
        return new Rockets(
                this.services.plugin(),
                this.services.scheduler(),
                this.viewers,
                core.getPlatform().isFolia(),
                hits,
                enabled);
    }

    private List<Kind> destinations(MoonStation station, LandingPads pads, List<PlanetStation> planets) {
        Features features = this.services.features();
        List<Kind> kinds = new ArrayList<>(List.of(
                new Kind(
                        Feature.SPACE_STATION,
                        LobbyGenerator::isLobby,
                        features.when(Feature.SPACE_STATION),
                        LobbyGenerator::docks),
                new Kind(
                        Feature.MOON,
                        MoonRules::isMoon,
                        features.when(Feature.MOON),
                        moon -> onMoon(moon, station, pads)),
                new Kind(Feature.MARS, LandingPads::isMars, features.when(Feature.MARS), pads::landing)));
        // Only once there is somewhere to land
        planets.stream()
                .filter(PlanetStation::hasPads)
                .map(planet -> new Kind(
                        planet.feature(),
                        world -> !planet.landing(world).isEmpty(),
                        features.when(planet.feature()),
                        planet::landing))
                .forEach(kinds::add);
        return kinds;
    }

    private static List<Location> onMoon(World moon, MoonStation station, LandingPads pads) {
        List<Location> pad = pads.landing(moon);
        if (!pad.isEmpty()) return pad;
        // No room for a pad, or it is not finished yet
        return station.landingPlace(moon).map(ShipLanding::around).orElse(List.of());
    }

    /** How missions get somebody into the boxes of a rescue ship. */
    public RescueShips rescueShips() {
        return this.ships.rescueShips();
    }

    /** What missions can load heavy things into. */
    public Freighters freighters() {
        return this.ships.freighters();
    }
    /** What the cargo boxes need to know about the ships. */
    public CargoShips cargoShips() {
        return this.ships.cargoShips();
    }

    /** From now on the ships have cargo boxes. */
    public void connect(ShipCargo boxes) {
        this.cargo.connect(boxes);
    }
    // endregion

    /** Cars for the races, and the boats of the towns. */
    public LentCars lentCars() {
        return this.lentCars;
    }

    /** Another colour for packed vehicles. */
    public VehiclePaint paint() {
        return new VehiclePaint(
                this.services.messages(), this.carItem, this.ships.items(), this.services.features()::isOn);
    }

    /** Whether somebody hears the engines; also part of the other sounds. */
    public PlayerSetting engineSounds() {
        return this.engineSounds;
    }

    /** {@code /vehicle}. */
    public Command command() {
        return this.command;
    }

    /** The server stops; after the scheduler. */
    public void close() {
        this.vehicles.close();
        this.controlStorage.close();
        this.backups.close();
    }
}
