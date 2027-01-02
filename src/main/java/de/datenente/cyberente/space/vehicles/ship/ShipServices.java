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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.upgrades.BeamBoost;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.vehicles.ParkingSpace;
import de.datenente.cyberente.space.vehicles.VehicleServices;
import de.datenente.cyberente.space.vehicles.VehicleTools;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.ship.animals.AnimalItems;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueShips;
import de.datenente.cyberente.space.vehicles.ship.flight.PlaneServices;
import de.datenente.cyberente.space.vehicles.weapons.GunServices;
import de.datenente.cyberente.travel.TravelFade;
import java.util.function.BooleanSupplier;
import org.bukkit.plugin.Plugin;

/**
 * What every {@link Ship} needs from the plugin.
 *
 * @param viewers how each player sees the ships
 * @param rescue who may get into the boxes of a rescue ship
 * @param animals creatures as items and in the ships
 * @param ufoAnimals how many of them fit into a UFO
 * @param beamMovesPlayers whether pilots can push players up and down that hang in their beam
 * @param parking finds the place for a vehicle that is placed
 * @param traffic who is in the way of a landing
 * @param queue which ship lands where
 * @param places where the parking help lands
 * @param vehicle for the {@link VehicleTools}
 * @param guns for the ships with weapons
 * @param cargo the cargo boxes in the ships
 * @param hasBeams whether all large ships have a tractor beam, not only the UFO
 * @param beamLevels what the levels of the beams bring
 * @param planes what only planes need
 * @param fade makes everybody blind before a trip
 */
public record ShipServices(
        Plugin plugin,
        ServerPlatform platform,
        TaskScheduler scheduler,
        CarViewers viewers,
        Messages messages,
        ShipModels models,
        RescueShips rescue,
        AnimalItems animals,
        int ufoAnimals,
        boolean beamMovesPlayers,
        ParkingSpace parking,
        ShipTraffic traffic,
        LandingQueue queue,
        ParkingPlaces places,
        VehicleServices vehicle,
        GunServices guns,
        ShipCargo cargo,
        BooleanSupplier hasBeams,
        Track<BeamBoost> beamLevels,
        PlaneServices planes,
        TravelFade fade) {}
