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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Sounds that move along with a vehicle: they are bound to its driver. The seat cannot carry them, because it is silent and
 * clients play nothing that is bound to a silent entity. Whoever does not see the driver, or if there is none, hears them at the
 * place of the vehicle. For one moment, on the region of the vehicle.
 */
public final class VehicleSound {

    /** A sound for one player. */
    @FunctionalInterface
    public interface Voice {

        void play(String sound, SoundCategory category, float volume, float pitch);

        /** @param source must not be silent */
        static Voice of(Player listener, Entity source) {
            return (sound, category, volume, pitch) -> listener.playSound(source, sound, category, volume, pitch);
        }
    }

    private final Location place;
    private final @Nullable Player driver;
    private final Set<Player> seesDriver;
    private final Set<Player> around;

    public VehicleSound(Vehicle vehicle) {
        this.place = vehicle.seat().getLocation();
        this.driver = vehicle.driver();
        this.seesDriver = this.driver == null || this.driver.isSilent() ? Set.of() : this.driver.getTrackedBy();
        this.around = new HashSet<>(vehicle.seat().getTrackedBy());
        this.around.addAll(vehicle.riders());
    }

    /** Everybody this close, riders included. No world lookup, so it is safe on Folia. */
    public List<Player> listeners(double blocks) {
        return this.around.stream()
                .filter(listener -> listener.getWorld().equals(this.place.getWorld()))
                .filter(listener -> distance(listener) <= blocks)
                .toList();
    }

    public double distance(Player listener) {
        return listener.getLocation().distance(this.place);
    }

    public Voice to(Player listener) {
        Player source = this.driver;
        boolean isKnown =
                source != null && !source.isSilent() && (source.equals(listener) || this.seesDriver.contains(listener));
        if (isKnown) return Voice.of(listener, source);
        return (sound, category, volume, pitch) -> listener.playSound(this.place, sound, category, volume, pitch);
    }
}
