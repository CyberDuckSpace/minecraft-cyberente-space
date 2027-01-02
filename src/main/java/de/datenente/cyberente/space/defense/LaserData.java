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
package de.datenente.cyberente.space.defense;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * What a laser of a player remembers, in the block itself.
 *
 * @param targets the {@link TargetKind#id} of what it shoots at
 * @param shots since the battery was full
 */
record LaserData(UUID owner, Set<String> targets, int shots) {

    private static final NamespacedKey OWNER = SpaceKeys.of("laser_owner");
    private static final NamespacedKey TARGETS = SpaceKeys.of("laser_targets");

    /** Also in the item: a laser that is placed again is not full again. */
    private static final NamespacedKey SHOTS = SpaceKeys.of("laser_shots");

    LaserData {
        targets = Set.copyOf(targets);
    }

    /** Empty for those of the stations and those from before. On the region of the block. */
    static Optional<LaserData> of(Block block) {
        if (!(block.getState(false) instanceof TileState state)) return Optional.empty();
        PersistentDataContainer data = state.getPersistentDataContainer();
        String owner = data.get(OWNER, PersistentDataType.STRING);
        if (owner == null) return Optional.empty();
        List<String> targets = data.getOrDefault(TARGETS, PersistentDataType.LIST.strings(), List.of());
        return Optional.of(new LaserData(
                UUID.fromString(owner), Set.copyOf(targets), data.getOrDefault(SHOTS, PersistentDataType.INTEGER, 0)));
    }

    /** On the region of the block. */
    void save(Block block) {
        if (!(block.getState() instanceof TileState state)) return;
        PersistentDataContainer data = state.getPersistentDataContainer();
        data.set(OWNER, PersistentDataType.STRING, this.owner.toString());
        data.set(TARGETS, PersistentDataType.LIST.strings(), List.copyOf(new TreeSet<>(this.targets)));
        data.set(SHOTS, PersistentDataType.INTEGER, this.shots);
        state.update();
    }

    static int shotsOf(ItemStack item) {
        return item.getPersistentDataContainer().getOrDefault(SHOTS, PersistentDataType.INTEGER, 0);
    }

    void saveShots(ItemStack item) {
        if (this.shots > 0) {
            item.editPersistentDataContainer(data -> data.set(SHOTS, PersistentDataType.INTEGER, this.shots));
        }
    }

    LaserData withShots(int count) {
        return new LaserData(this.owner, this.targets, Math.max(0, count));
    }

    /** With this target or without it. */
    LaserData switched(String target) {
        Set<String> changed = new TreeSet<>(this.targets);
        if (!changed.remove(target)) changed.add(target);
        return new LaserData(this.owner, changed, this.shots);
    }
}
