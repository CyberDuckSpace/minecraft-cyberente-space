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
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.menu.MenuDialogs;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.LandingPads;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.vehicles.ShipDestinations.Kind;
import de.datenente.cyberente.switches.SwitchedRecipe;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the vehicles together: cars, boats, the UFO and the other spaceships, with their items and {@code /vehicle}. */
public final class VehicleModule {

    /** What every part of the plugin needs. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features) {}

    private final Services services;
    private final CarViewers viewers;
    private final Shipyard ships;
    private final List<Fleet<?>> fleets = new ArrayList<>();
    private final Command command;

    /**
     * @param station where the ships land on the moon as long as it has no landing pad
     * @param pads the landing pads on the moon and on Mars
     */
    public VehicleModule(Services services, MoonStation station, LandingPads pads) {
        this.services = services;
        CyberEnteCore core = services.core();
        this.viewers = new CarViewers(core.getBedrockPlayers(), core.getResourcePackPlayers()::hasPack);
        this.ships = ships(new ShipDestinations(destinations(station, pads)));
        this.command = command(cars());
    }

    // region Every kind
    private void listen(Listener listener) {
        this.services.plugin().getServer().getPluginManager().registerEvents(listener, this.services.plugin());
    }

    /** The vehicles of a fleet are there as long as its feature is on. */
    private void open(Fleet<?> fleet, Feature feature) {
        this.fleets.add(fleet);
        listen(new VehicleListener<>(fleet));
        // The worlds are loaded by then
        this.services.scheduler().runGlobalLater(fleet::loadAll, 1L);
        this.services.features().onChange(feature, on -> {
            if (on) fleet.loadAll();
            else fleet.hideAll();
        });
    }
    // endregion

    // region Cars and boats
    private CarGarage cars() {
        JavaPlugin plugin = this.services.plugin();
        CyberEnteCore core = this.services.core();
        Logger logger = plugin.getLogger();
        BooleanSupplier enabled = this.services.features().when(Feature.VEHICLE);
        Path dataDirectory = plugin.getDataFolder().toPath();
        VehicleConfig.takeOver(logger, dataDirectory.resolveSibling("CyberEnte"), dataDirectory);
        VehicleConfig config = new VehicleConfig(logger, dataDirectory);
        CarModels models = CarModels.bundled(logger);
        CarServices car = new CarServices(
                plugin,
                core.getPlatform(),
                this.services.scheduler(),
                this.viewers,
                this.services.messages(),
                CarSettings.of(config),
                new HornSpeaker(core.getResourcePackPlayers()::hasPack),
                new CarTag(models),
                new SpaceWorlds(core.getWorldsConfig()));
        CarItem item = new CarItem(this.services.messages(), car.tag());
        if (config.hasRecipes()) {
            item.registerRecipes(plugin, models);
            listen(new SwitchedRecipe(recipe -> item.read(recipe.getResult()).isPresent(), enabled));
        }
        for (String id : models.ids()) {
            core.getExtraItems().add("vehicle_" + id, enabled, () -> item.create(models.orDefault(id)));
        }
        CarFleet fleet = new CarFleet(car, item, enabled);
        open(fleet, Feature.VEHICLE);
        return new CarGarage(car, models, item, fleet, enabled);
    }

    /** {@code /vehicle} and its button in the quick menu. */
    private Command command(CarGarage garage) {
        Messages messages = this.services.messages();
        QuickMenu quickMenu = this.services.quickMenu();
        MenuDialogs dialogs = new MenuDialogs(this.services.scheduler(), messages);
        CarMenu menu = new CarMenu(dialogs, messages, garage, this.ships.hangar(), quickMenu::open);
        quickMenu.addButton(new MenuButton(
                messages.text("menu.vehicle"),
                VehicleCommand.PERMISSION,
                garage::isEnabled,
                Material.MINECART,
                menu::carMenu));
        return new VehicleCommand(
                garage, this.ships.hangar(), menu, this.services.core().getBedrockPlayers(), messages);
    }
    // endregion

    // region Spaceships
    private Shipyard ships(ShipDestinations destinations) {
        CyberEnteCore core = this.services.core();
        Features features = this.services.features();
        ShipServices ship = new ShipServices(
                this.services.plugin(),
                core.getPlatform(),
                this.services.scheduler(),
                this.viewers,
                this.services.messages(),
                ShipModels.bundled(this.services.plugin().getLogger()),
                new RescueShips());
        Shipyard yard = new Shipyard(ship, destinations, features::isOn);
        yard.registerRecipes();
        for (ShipKind kind : ShipKind.values()) {
            core.getExtraItems()
                    .add(
                            kind.id(),
                            features.when(kind.feature()),
                            () -> yard.items().create(kind));
        }
        yard.listeners().forEach(this::listen);
        yard.fleets().forEach((feature, fleet) -> {
            listen(new SwitchedRecipe(recipe -> fleet.isItem(recipe.getResult()), features.when(feature)));
            listen(new ShipListener(fleet));
            open(fleet, feature);
        });
        return yard;
    }

    private List<Kind> destinations(MoonStation station, LandingPads pads) {
        Features features = this.services.features();
        return List.of(
                new Kind(Feature.LOBBY, LobbyGenerator::isLobby, features.when(Feature.LOBBY), LobbyGenerator::docks),
                new Kind(
                        Feature.MOON,
                        MoonRules::isMoon,
                        features.when(Feature.MOON),
                        moon -> onMoon(moon, station, pads)),
                new Kind(Feature.MARS, LandingPads::isMars, features.when(Feature.MARS), pads::landing));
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
    // endregion

    /** {@code /vehicle}. */
    public Command command() {
        return this.command;
    }

    /** The server stops; after the scheduler. */
    public void close() {
        this.fleets.forEach(Fleet::clean);
    }
}
