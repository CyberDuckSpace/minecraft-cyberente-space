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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.gear.CombatConfig;
import de.datenente.cyberente.space.vehicles.ParkingSpace;
import de.datenente.cyberente.space.vehicles.VehicleServices;
import de.datenente.cyberente.space.vehicles.VehicleTools;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockEntities;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import de.datenente.cyberente.space.vehicles.weapons.GunServices;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * What every {@link Car} needs from the plugin.
 *
 * @param vehicle for the {@link VehicleTools}
 * @param bedrockEntities own entities for Bedrock players, if this server has them; known from the first tick on
 * @param guns for the cars with weapons
 * @param armored how strong the armoured car is
 * @param parking finds the place for a vehicle that is placed
 * @param spaceWorld whether a world is one where some models are faster
 */
public record CarServices(
        Plugin plugin,
        ServerPlatform platform,
        TaskScheduler scheduler,
        CarViewers viewers,
        Supplier<BedrockEntities> bedrockEntities,
        Messages messages,
        CarSettings settings,
        VehicleServices vehicle,
        GunServices guns,
        CombatConfig.ArmoredCar armored,
        CarTag tag,
        ParkingSpace parking,
        Predicate<World> spaceWorld) {}
