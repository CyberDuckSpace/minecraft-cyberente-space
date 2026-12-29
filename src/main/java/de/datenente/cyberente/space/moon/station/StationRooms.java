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
package de.datenente.cyberente.space.moon.station;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;

/** Where the rooms of the stations are, with or without air ({@link RoomAir}): there the rescued cows arrive. */
public final class StationRooms {

    /** The rooms of a finished station in its world. */
    record Rooms(StationSite site, int floor, Predicate<BlockPos> inside) {

        boolean contains(Location location) {
            return this.inside.test(new BlockPos(
                    location.getBlockX() - this.site.x(),
                    location.getBlockY() - this.floor,
                    location.getBlockZ() - this.site.z()));
        }
    }

    private final List<Function<World, Optional<Rooms>>> stations = new CopyOnWriteArrayList<>();
    private final Map<UUID, Rooms> rooms = new ConcurrentHashMap<>();

    /** @param station asked on the global region */
    void add(Function<World, Optional<Rooms>> station) {
        this.stations.add(station);
    }

    /** Looks for finished stations. On the global region. */
    public void refresh(World world) {
        Rooms found = this.stations.stream()
                .flatMap(station -> station.apply(world).stream())
                .findFirst()
                .orElse(null);
        if (found == null) this.rooms.remove(world.getUID());
        else this.rooms.put(world.getUID(), found);
    }

    /** From any thread. */
    public boolean isInside(Location location) {
        Rooms here = this.rooms.get(location.getWorld().getUID());
        return here != null && here.contains(location);
    }

    // region Shapes
    static Predicate<BlockPos> moonStation(StationMarker.Entry entry) {
        Predicate<BlockPos> rooms = StationRooms::inMoonStation;
        return entry.hasStorageRoom() ? rooms.or(StorageRoom.MOON::contains) : rooms;
    }

    static Predicate<BlockPos> marsStation(StationMarker.Entry entry) {
        Predicate<BlockPos> dome = StationRooms::inMarsStation;
        return entry.hasStorageRoom() ? dome.or(StorageRoom.MARS::contains) : dome;
    }

    /** Hub, greenhouse, three rooms and the corridors between them. */
    static boolean inMoonStation(BlockPos pos) {
        int x = pos.x();
        int z = pos.z();
        if (inDome(pos, 0, StationBlueprint.HUB_RADIUS)) return true;
        if (inDome(pos, -StationBlueprint.GREENHOUSE_DISTANCE, StationBlueprint.GREENHOUSE_RADIUS)) return true;
        if (pos.y() < 0 || pos.y() > StationBlueprint.ROOM_ROOF) return false;
        int along = Math.max(Math.abs(x), Math.abs(z));
        int side = Math.min(Math.abs(x), Math.abs(z));
        if (along <= StationBlueprint.CORRIDOR_END) {
            return side <= StationCanvas.CORRIDOR_HALF_WIDTH && pos.y() <= StationCanvas.CORRIDOR_ROOF;
        }
        // There is no room in the north but the greenhouse
        return z != -along
                && side <= StationBlueprint.ROOM_HALF
                && along <= StationBlueprint.ROOM_DISTANCE + StationBlueprint.ROOM_HALF;
    }

    static boolean inMarsStation(BlockPos pos) {
        return inDome(pos, PadBlueprint.DOME_Z, PadBlueprint.DOME_RADIUS);
    }

    private static boolean inDome(BlockPos pos, int centerZ, int radius) {
        int z = pos.z() - centerZ;
        return pos.y() >= 0 && pos.x() * pos.x() + pos.y() * pos.y() + z * z <= radius * radius;
    }
    // endregion
}
