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
package de.datenente.cyberente.space.vehicles.backup;

import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * What a vehicle was when it was placed, for {@link VehicleBackups}.
 *
 * @param world its name
 * @param item the item it was placed from
 */
record VehicleBackup(UUID id, UUID owner, String world, double x, double y, double z, float yaw, byte[] item) {

    static VehicleBackup of(UUID id, UUID owner, Location place, byte[] item) {
        return new VehicleBackup(
                id, owner, place.getWorld().getName(), place.getX(), place.getY(), place.getZ(), place.getYaw(), item);
    }

    int chunkX() {
        return (int) Math.floor(this.x) >> 4;
    }

    int chunkZ() {
        return (int) Math.floor(this.z) >> 4;
    }

    /** Whether this place is in the chunk where it was placed. */
    boolean isIn(Location place) {
        return place.getWorld().getName().equals(this.world)
                && place.getBlockX() >> 4 == chunkX()
                && place.getBlockZ() >> 4 == chunkZ();
    }

    Location place(World world) {
        return new Location(world, this.x, this.y, this.z, this.yaw, 0f);
    }
}
