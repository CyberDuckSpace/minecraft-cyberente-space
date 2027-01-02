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

import java.util.function.Supplier;
import org.bukkit.entity.Player;

/** The menus a vehicle opens, see {@link OnboardMenu} and {@link TravelMenu}. On the thread of the player. */
public interface VehicleMenus {

    /** The vehicles are there before their menus. */
    static VehicleMenus later(Supplier<VehicleMenus> menus) {
        return new VehicleMenus() {
            @Override
            public void aboard(Player driver) {
                menus.get().aboard(driver);
            }

            @Override
            public void outside(Player player, Vehicle vehicle) {
                menus.get().outside(player, vehicle);
            }

            @Override
            public void travel(Player driver) {
                menus.get().travel(driver);
            }
        };
    }

    /** What the vehicle can do, for whoever drives it. */
    void aboard(Player driver);

    /** For somebody who stands next to the vehicle. */
    void outside(Player player, Vehicle vehicle);

    /** Where to go. */
    void travel(Player driver);
}
