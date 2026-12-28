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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.combat.Rockets;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * What every {@link Ship} needs from the plugin.
 *
 * @param viewers how each player sees the ships
 * @param rescue who may get into the boxes of a rescue ship
 * @param animals creatures as items and in the ships
 * @param ufoAnimals how many of them fit into a UFO
 * @param parking finds the place for a vehicle that is placed
 * @param traffic who is in the way of a landing
 * @param queue which ship lands where
 * @param horns the horn a pilot sounds
 * @param hits who can be shot at
 * @param rockets of the fighter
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
        ParkingSpace parking,
        ShipTraffic traffic,
        LandingQueue queue,
        VehicleWords words,
        HornSpeaker hornSpeaker,
        Function<Player, HornTune> horns,
        HitRules hits,
        Rockets rockets) {

    /** For the {@link VehicleTools}. */
    VehicleServices vehicle() {
        return new VehicleServices(this.viewers, this.messages, this.words, this.hornSpeaker);
    }
}
