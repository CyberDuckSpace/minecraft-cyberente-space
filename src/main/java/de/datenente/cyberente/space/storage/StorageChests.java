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

import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.TileState;
import org.bukkit.inventory.DoubleChestInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Which chests open the own storage: each one has the base it belongs to in itself, so it stays with the world and goes with
 * the chest. All others are ordinary chests. All of it on the region of the block.
 */
final class StorageChests {

    private static final NamespacedKey BASE = SpaceKeys.of("storage_base");

    /** The base the chest stands in, whatever its world is called later. The ids of bases have a colon. */
    private static final String HERE = "here";

    private final StationBases bases;

    StorageChests(StationBases bases) {
        this.bases = bases;
    }

    /** Whether it is a block that can open a storage. The trapped chest is the one of all players. */
    static boolean isPossible(Block block) {
        return block.getType() == Material.CHEST || block.getType() == Material.ENDER_CHEST;
    }

    /** The base whose storage it opens; empty for an ordinary chest. */
    Optional<StationBase> baseOf(Block block) {
        return mark(block)
                .flatMap(base -> base.equals(HERE) ? this.bases.at(block) : Optional.of(this.bases.find(base)));
    }

    boolean isAssigned(Block block) {
        return mark(block).isPresent();
    }

    private static Optional<String> mark(Block block) {
        if (!isPossible(block) || !(block.getState(false) instanceof TileState chest)) return Optional.empty();
        return Optional.ofNullable(chest.getPersistentDataContainer().get(BASE, PersistentDataType.STRING));
    }

    /** A chest the station was built with. */
    void assignHere(Block block) {
        write(block, HERE);
    }

    /** With both halves of a large chest. */
    void assign(Block block, StationBase base) {
        // Without the base it would open another storage
        boolean isHere = !this.bases.canBeDeleted(base)
                && this.bases.at(block).filter(base::equals).isPresent();
        halves(block).forEach(half -> write(half, isHere ? HERE : base.id()));
    }

    /** From now on it is an ordinary chest. */
    void release(Block block) {
        halves(block).forEach(half -> write(half, null));
    }

    private static List<Block> halves(Block block) {
        if (!(block.getState(false) instanceof Chest chest)
                || !(chest.getInventory() instanceof DoubleChestInventory both)) return List.of(block);
        return Stream.of(both.getLeftSide(), both.getRightSide())
                .map(Inventory::getLocation)
                .map(Location::getBlock)
                .toList();
    }

    private static void write(Block block, @Nullable String base) {
        if (!(block.getState() instanceof TileState chest)) return;
        PersistentDataContainer data = chest.getPersistentDataContainer();
        if (base == null) data.remove(BASE);
        else data.set(BASE, PersistentDataType.STRING, base);
        chest.update(false, false);
    }
}
