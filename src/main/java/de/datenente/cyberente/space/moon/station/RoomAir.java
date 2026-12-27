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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;

/**
 * The air in the rooms of moon and Mars, those of the stations and those players build: whoever is in a tight room
 * walks as on Earth. Rooms are looked at only while somebody is in them.
 */
public final class RoomAir implements Listener {

    /** What a player has around them. */
    public enum Breath {
        AIR,
        /** There is still air, but it leaves through a hole. */
        LEAKING,
        NONE
    }

    /** More rooms of a world are not remembered, the oldest is forgotten. */
    private static final int MAX_ROOMS = 200;

    private static final int MAX_JETS = 6;
    private static final int PARTICLES_PER_JET = 12;

    /** Players who are in no room are looked at this often, in caves less: there is much to look at. */
    private static final long LOOK_MILLIS = 2_000L;

    private static final long CAVE_MILLIS = 8_000L;

    private final Map<UUID, List<AirRoom>> rooms = new ConcurrentHashMap<>();

    /** When to look again for a room around a player. */
    private final Map<UUID, Long> nextLook = new ConcurrentHashMap<>();

    /** On the thread of the player, about once per second. */
    public Breath breathe(Player player) {
        return breathe(player.getUniqueId(), player.getEyeLocation(), System.currentTimeMillis());
    }

    private Breath breathe(UUID player, Location eyes, long now) {
        World world = eyes.getWorld();
        List<AirRoom> known = this.rooms.computeIfAbsent(world.getUID(), unknown -> new CopyOnWriteArrayList<>());
        BlockPos head = new BlockPos(eyes.getBlockX(), eyes.getBlockY(), eyes.getBlockZ());
        AirBlocks blocks = new AirBlocks(world);
        // In a doorway: the room beside it counts
        if (blocks.kind(head) != AirScan.Kind.OPEN) {
            return AirScan.neighbours(head).stream().anyMatch(beside -> hasAir(known, beside, now))
                    ? Breath.AIR
                    : Breath.NONE;
        }
        AirRoom room = find(known, head);
        if (room == null) return look(player, known, head, blocks, now) ? Breath.AIR : Breath.NONE;
        if (room.isDue(now)) room = check(room, known, head, blocks, now);
        if (!room.isLeaking()) return Breath.AIR;
        boolean air = room.hasAir(now);
        blow(world, room.holes(), air);
        return air ? Breath.LEAKING : Breath.NONE;
    }

    private static AirRoom find(List<AirRoom> known, BlockPos pos) {
        return known.stream().filter(room -> room.contains(pos)).findFirst().orElse(null);
    }

    private static boolean hasAir(List<AirRoom> known, BlockPos pos, long now) {
        AirRoom room = find(known, pos);
        return room != null && room.hasAir(now);
    }

    /** @return whether there is a tight room around this block */
    private boolean look(UUID player, List<AirRoom> known, BlockPos head, AirBlocks blocks, long now) {
        if (now < this.nextLook.getOrDefault(player, 0L)) return false;
        AirScan.Found found = AirScan.from(head, blocks);
        this.nextLook.put(player, now + (found.result() == AirScan.Result.TOO_BIG ? CAVE_MILLIS : LOOK_MILLIS));
        if (found.result() != AirScan.Result.TIGHT) return false;
        remember(known, new AirRoom(found, now), head);
        return true;
    }

    /** Whether the room is still tight; it may have grown or shrunk as well. */
    private static AirRoom check(AirRoom room, List<AirRoom> known, BlockPos head, AirBlocks blocks, long now) {
        AirScan.Found found = AirScan.from(head, blocks);
        switch (found.result()) {
            case TIGHT -> {
                AirRoom checked = new AirRoom(found, now);
                remember(known, checked, head);
                return checked;
            }
            case UNKNOWN -> room.skip(now);
            case OPEN, TOO_BIG -> room.leak(blocks, now);
        }
        return room;
    }

    /** Takes the place of what was known of this room and of rooms that are part of it now. */
    private static void remember(List<AirRoom> known, AirRoom room, BlockPos head) {
        known.removeIf(other -> other.contains(head) || other.isPartOf(room));
        known.add(room);
        if (known.size() > MAX_ROOMS) known.removeFirst();
    }

    /** The air blows out of the holes, strongly as long as there is some. */
    private static void blow(World world, List<AirRoom.Hole> holes, boolean air) {
        int jets = Math.min(holes.size(), MAX_JETS);
        for (int index = 0; index < jets; index++) {
            BlockPos place = holes.get(index).place();
            BlockPos inside = holes.get(index).inside();
            Location middle = new Location(world, inside.x() + 0.5, inside.y() + 0.5, inside.z() + 0.5);
            int amount = air ? PARTICLES_PER_JET : 1;
            for (int particle = 0; particle < amount; particle++) {
                double speed = air ? 0.15 + 0.03 * particle : 0.05;
                // Without an amount the offset is the direction
                world.spawnParticle(
                        Particle.CLOUD,
                        middle,
                        0,
                        place.x() - inside.x(),
                        place.y() - inside.y(),
                        place.z() - inside.z(),
                        speed);
            }
            if (air) world.playSound(middle, Sound.ENTITY_BREEZE_SHOOT, SoundCategory.BLOCKS, 0.5f, 0.7f);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.nextLook.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        this.rooms.remove(event.getWorld().getUID());
    }
}
