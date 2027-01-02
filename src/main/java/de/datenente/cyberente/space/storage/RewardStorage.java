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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.space.missions.Planet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.hibernate.Session;
import org.jspecify.annotations.Nullable;

/** Brings what a player has earned into their own storage in a base, wherever they are. From any thread. */
public final class RewardStorage {

    /** In place of a base where there is none. */
    public static final String NOWHERE = "";

    private final StationBases bases;
    private final Deliveries deliveries;
    private final StorageDatabase database;
    private final BooleanSupplier enabled;

    RewardStorage(StationBases bases, Deliveries deliveries, StorageDatabase database, BooleanSupplier enabled) {
        this.bases = bases;
        this.deliveries = deliveries;
        this.database = database;
        this.enabled = enabled;
    }

    /** The {@link StationBase#id} of the base this place is in, or {@link #NOWHERE}. */
    public String baseAt(Location place) {
        return this.bases.around(place.getBlock()).map(StationBase::id).orElse(NOWHERE);
    }

    /**
     * Where the reward of a mission goes that is accepted here. The leaders in the space station and in the town have no
     * storage, for them it is the moon station; {@link #NOWHERE} without one.
     */
    public String baseForAccepted(Location place) {
        String here = baseAt(place);
        if (!here.equals(NOWHERE)) return here;
        return Bukkit.getWorlds().stream()
                .filter(world -> Planet.of(world).filter(Planet.MOON::equals).isPresent())
                .flatMap(world -> this.bases.of(world).stream())
                .map(StationBase::id)
                .findFirst()
                .orElse(NOWHERE);
    }

    /** Whether players have a storage there at the moment: it is switched on and the base is on this server. */
    public boolean isOpen(@Nullable String base) {
        return this.enabled.getAsBoolean()
                && this.bases.all().stream().anyMatch(known -> known.id().equals(base));
    }

    public Component name(String base) {
        return this.bases.find(base).name();
    }

    /** Part of the transaction in which they stop being due, see {@link Deliveries#add}. */
    public void add(Session session, UUID player, String base, List<ItemStack> items, String key) {
        this.deliveries.add(session, player, base, StoredItems.write(items.toArray(ItemStack[]::new)), key);
    }

    /** Whether the storage there has no room for everything that waits. */
    public CompletableFuture<Boolean> isFull(UUID player, String base) {
        return this.database.isFull(player, base);
    }
}
