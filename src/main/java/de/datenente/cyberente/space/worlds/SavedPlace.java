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
package de.datenente.cyberente.space.worlds;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * A place saved on a player, so it is still there after a restart. Call it on his thread.
 *
 * @param world key of the id of the world
 * @param place key of x, y, z, yaw and pitch
 */
public record SavedPlace(NamespacedKey world, NamespacedKey place) {

    private static final int SIZE = 5;

    public void save(Player player, Location location) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        data.set(
                this.world,
                PersistentDataType.STRING,
                location.getWorld().getUID().toString());
        data.set(
                this.place,
                PersistentDataType.LIST.doubles(),
                List.of(location.x(), location.y(), location.z(), (double) location.getYaw(), (double)
                        location.getPitch()));
    }

    /** Empty without one, or if its world is gone. */
    public Optional<Location> read(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        String id = data.get(this.world, PersistentDataType.STRING);
        List<Double> numbers = data.get(this.place, PersistentDataType.LIST.doubles());
        if (id == null || numbers == null || numbers.size() != SIZE) return Optional.empty();
        World there = Bukkit.getWorld(UUID.fromString(id));
        if (there == null) return Optional.empty();
        return Optional.of(new Location(
                there,
                numbers.get(0),
                numbers.get(1),
                numbers.get(2),
                numbers.get(3).floatValue(),
                numbers.get(4).floatValue()));
    }

    public void forget(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        data.remove(this.world);
        data.remove(this.place);
    }
}
