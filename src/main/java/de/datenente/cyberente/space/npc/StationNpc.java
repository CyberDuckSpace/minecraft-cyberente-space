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
package de.datenente.cyberente.space.npc;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

/**
 * A person in the stations, made with {@link StationNpcs#add}: a mission leader or the shopkeeper. It stands in one place
 * of each world, always there while it is switched on and never saved with the world; admins can place more.
 */
public final class StationNpc {

    /** Buttons of a menu should only work this close (blocks). */
    private static final double REACH = 10;

    private static final int CHUNK_BITS = 4;

    private final StationNpcs npcs;
    private final NpcPerson person;
    private final BooleanSupplier enabled;
    private final Consumer<Player> onClick;

    /** By world. */
    private final Map<UUID, Location> places = new ConcurrentHashMap<>();

    private final Map<UUID, Mannequin> standing = new ConcurrentHashMap<>();

    StationNpc(StationNpcs npcs, NpcPerson person, BooleanSupplier enabled, Consumer<Player> onClick) {
        this.npcs = npcs;
        this.person = person;
        this.enabled = enabled;
        this.onClick = onClick;
    }

    String id() {
        return this.person.skin().id();
    }

    NpcPerson person() {
        return this.person;
    }

    void click(Player player) {
        this.onClick.accept(player);
    }

    // region By itself
    /** From now on it stands here, looking the way of the location. One place for each world. From any thread. */
    public void standAt(Location place) {
        this.places.put(place.getWorld().getUID(), place.clone());
    }

    /** Whether the player is close to its place, for menus that stay open. On the player's thread. */
    public boolean isNear(Player player) {
        Location place = this.places.get(player.getWorld().getUID());
        return place != null && place.distanceSquared(player.getLocation()) <= REACH * REACH;
    }

    void forget(World world) {
        this.places.remove(world.getUID());
        this.standing.remove(world.getUID());
    }

    /** Comes with its chunk, after a {@code /kill} and when it is switched on; goes when it is switched off. */
    void keep() {
        for (Location place : this.places.values()) {
            if (isLoaded(place)) this.npcs.scheduler().runAt(place, () -> keep(place));
        }
    }

    private void keep(Location place) {
        UUID world = place.getWorld().getUID();
        Mannequin present = this.standing.get(world);
        boolean isThere = present != null && present.isValid();
        if (this.enabled.getAsBoolean()) {
            if (!isThere && isTicking(place)) this.standing.put(world, this.npcs.spawn(this, place));
        } else if (isThere) {
            present.remove();
            this.standing.remove(world);
        }
    }

    /** At the edge of the loaded chunks a new figure would not be valid, so there would be another one every second. */
    private static boolean isTicking(Location place) {
        return isLoaded(place) && place.getChunk().getLoadLevel() == Chunk.LoadLevel.ENTITY_TICKING;
    }

    private static boolean isLoaded(Location place) {
        return place.getWorld().isChunkLoaded(place.getBlockX() >> CHUNK_BITS, place.getBlockZ() >> CHUNK_BITS);
    }
    // endregion

    // region Placed by admins
    /** Another one where the player stands, saved with the world. On the player's thread. */
    public void create(Player player) {
        this.npcs.clickNpcs().create(player, id());
    }

    /** Removes the nearest one that was placed; false if there is none. On the player's thread. */
    public boolean remove(Player player) {
        return this.npcs.clickNpcs().remove(player, id());
    }
    // endregion
}
