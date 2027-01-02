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
package de.datenente.cyberente.space.town.cable;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownPlace;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Brings everybody who leaves the gondola onto a platform, wherever it is at that moment. Players remember their exit while they
 * ride: who leaves the server in the air, or is thrown out because it stops, stands on the platform when they come back.
 */
final class RiderExits implements Listener {

    /** World (two halves) and block of the exit. */
    private static final NamespacedKey EXIT = SpaceKeys.of("cable_car_exit");

    private static final int FIELDS = 5;

    /** Who is further away after the ride was teleported meanwhile (blocks). */
    private static final double MAX_DISTANCE = 6;

    /** The same for somebody who comes back to the server: anywhere on the line. */
    private static final double MAX_LINE = 48;

    private final TaskScheduler scheduler;
    private final boolean folia;

    RiderExits(TaskScheduler scheduler, boolean folia) {
        this.scheduler = scheduler;
        this.folia = folia;
    }

    /**
     * The best place first: that of the own seat, then the others there, and those on the other side.
     *
     * @param seat number of the seat
     */
    private static List<Location> places(TownPlace town, World world, CableStation station, int seat) {
        List<BlockPos> here = station.exits();
        Stream<BlockPos> own = Stream.of(here.get(seat % here.size()));
        return Stream.of(
                        own,
                        here.stream(),
                        station.spareExits().stream(),
                        station.other().exits().stream(),
                        station.other().spareExits().stream())
                .flatMap(places -> places)
                .map(place -> place.plus(town.middle()))
                .map(place -> new Location(world, place.x() + 0.5, place.y(), place.z() + 0.5))
                .toList();
    }

    private static Location choose(List<Location> places) {
        return places.stream().filter(RiderExits::isFree).findFirst().orElse(places.getFirst());
    }

    private static boolean isFree(Location place) {
        if (!place.isChunkLoaded() || !Bukkit.isOwnedByCurrentRegion(place)) return false;
        Block feet = place.getBlock();
        return feet.isPassable()
                && feet.getRelative(BlockFace.UP).isPassable()
                && !feet.getRelative(BlockFace.DOWN).isPassable();
    }

    /** Somebody sits down. On their thread. */
    void remember(Player player, TownPlace town, CableStation station, int seat) {
        Location exit = choose(places(town, player.getWorld(), station, seat));
        UUID world = town.world();
        player.getPersistentDataContainer().set(EXIT, PersistentDataType.LONG_ARRAY, new long[] {
            world.getMostSignificantBits(),
            world.getLeastSignificantBits(),
            exit.getBlockX(),
            exit.getBlockY(),
            exit.getBlockZ()
        });
    }

    /** Takes the exit they remember. */
    private static Optional<Location> forget(Player player) {
        long[] data = player.getPersistentDataContainer().get(EXIT, PersistentDataType.LONG_ARRAY);
        player.getPersistentDataContainer().remove(EXIT);
        if (data == null || data.length != FIELDS) return Optional.empty();
        return Optional.ofNullable(Bukkit.getWorld(new UUID(data[0], data[1])))
                .map(world -> new Location(world, data[2] + 0.5, data[3], data[4] + 0.5));
    }

    /**
     * Somebody is out of the gondola, for whatever reason. A moment later it is clear whether they are still there: the dead and
     * those who were teleported stay where they are.
     */
    void leave(Player player, TownPlace town, CableStation station, int seat) {
        this.scheduler.runOn(
                player,
                () -> {
                    if (player.isInsideVehicle()) return;
                    forget(player);
                    if (player.isDead() || !isOnLine(player.getLocation(), town)) return;
                    Location exit = choose(places(town, player.getWorld(), station, seat));
                    // Somebody else may be taking them away right now, and that one has to win: nothing in between
                    if (this.folia) put(player, exit);
                    else player.teleport(facing(player, exit));
                },
                null);
    }

    /** Between the platforms or on them, and not far from the height of the gondola. */
    private static boolean isOnLine(Location now, TownPlace town) {
        double x = now.getX() - town.middle().x();
        double y = now.getY() - town.middle().y();
        double z = now.getZ() - town.middle().z() - CableStation.MIDDLE;
        return now.getWorld().getUID().equals(town.world())
                && x > CableStation.WEST.tower() - MAX_DISTANCE
                && x < CableStation.EAST.tower() + MAX_DISTANCE
                && Math.abs(z) < MAX_DISTANCE
                && Math.abs(y - CableStation.PLATFORM) < MAX_DISTANCE;
    }

    private static void put(Player player, Location exit) {
        player.teleportAsync(facing(player, exit));
    }

    private static Location facing(Player player, Location exit) {
        player.setFallDistance(0);
        return exit.setDirection(player.getLocation().getDirection());
    }

    /** The server stops, and nothing runs later any more. Paper only. */
    void leaveNow(Player player) {
        player.leaveVehicle();
        forget(player).ifPresent(player::teleport);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        forget(player)
                .filter(exit -> !player.isDead() && exit.getWorld().equals(player.getWorld()))
                .filter(exit -> exit.distanceSquared(player.getLocation()) < MAX_LINE * MAX_LINE)
                .ifPresent(exit -> put(player, exit));
    }
}
