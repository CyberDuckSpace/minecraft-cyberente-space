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

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.ListPersistentDataType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Reads and writes what is saved of a spaceship: {@link ShipData} and what it carries, in the PersistentDataContainer of
 * its item or its root. The load is always in exactly one of the two. Only this class knows the keys.
 */
final class ShipTag {

    /** Marks a UFO; as old as the first one, never change it. */
    private static final NamespacedKey UFO = SpaceKeys.of("ufo");

    /** The id of every other kind. */
    private static final NamespacedKey KIND = SpaceKeys.of("ship");

    private static final NamespacedKey COLOR = SpaceKeys.of("ship_color");

    /** Who placed the ship; only roots have it. */
    private static final NamespacedKey OWNER = SpaceKeys.of("ship_owner");

    /** How much is in it: stacks or animals. */
    private static final NamespacedKey LOAD = SpaceKeys.of("ship_load");

    private static final NamespacedKey HOLD = SpaceKeys.of("ship_hold");
    private static final NamespacedKey BOXES = SpaceKeys.of("ship_boxes");
    private static final ListPersistentDataType<byte[], byte[]> BYTE_ARRAYS = PersistentDataType.LIST.byteArrays();

    private ShipTag() {}

    // region Kind and colour
    /** Empty if it is no spaceship, or a kind this version does not know. */
    static Optional<ShipData> read(PersistentDataContainerView container) {
        return kind(container).map(kind -> {
            String color = container.get(COLOR, PersistentDataType.STRING);
            boolean known = color != null && CarColors.BLOCKS.containsKey(color);
            return new ShipData(kind, known ? color : kind.defaultColor());
        });
    }

    private static Optional<ShipKind> kind(PersistentDataContainerView container) {
        if (container.has(UFO)) return Optional.of(ShipKind.UFO);
        String id = container.get(KIND, PersistentDataType.STRING);
        return id == null ? Optional.empty() : ShipKind.parse(id);
    }

    static void write(PersistentDataContainer container, ShipData ship) {
        if (ship.kind() == ShipKind.UFO) container.set(UFO, PersistentDataType.BOOLEAN, true);
        else container.set(KIND, PersistentDataType.STRING, ship.kind().id());
        if (ship.color() != null) container.set(COLOR, PersistentDataType.STRING, ship.color());
    }

    /** Null for ships from before it was saved. */
    static @Nullable UUID owner(PersistentDataContainerView container) {
        return OwnerTag.read(container, OWNER);
    }

    static void writeOwner(PersistentDataContainer container, UUID owner) {
        OwnerTag.write(container, OWNER, owner);
    }
    // endregion

    // region Load
    static int load(PersistentDataContainerView container) {
        return container.getOrDefault(LOAD, PersistentDataType.INTEGER, 0);
    }

    /** The items of a hold, as {@link CargoHold} writes them; empty if there never were any. */
    static byte[] hold(PersistentDataContainerView container) {
        return container.getOrDefault(HOLD, PersistentDataType.BYTE_ARRAY, new byte[0]);
    }

    static void writeHold(PersistentDataContainer container, byte[] items, int stacks) {
        container.set(HOLD, PersistentDataType.BYTE_ARRAY, items);
        container.set(LOAD, PersistentDataType.INTEGER, stacks);
    }

    /** The animals in the boxes, as {@link RescueBoxes} writes them. */
    static List<byte[]> boxes(PersistentDataContainerView container) {
        return container.getOrDefault(BOXES, BYTE_ARRAYS, List.of());
    }

    static void writeBoxes(PersistentDataContainer container, List<byte[]> animals) {
        container.set(BOXES, BYTE_ARRAYS, animals);
        container.set(LOAD, PersistentDataType.INTEGER, animals.size());
    }

    /** How many bytes the load needs. */
    static int size(PersistentDataContainerView container) {
        return hold(container).length
                + boxes(container).stream().mapToInt(animal -> animal.length).sum();
    }

    /** Takes the load along when a ship is packed or placed. */
    static void copyLoad(PersistentDataContainerView from, PersistentDataContainer to) {
        if (load(from) == 0) return;
        if (from.has(HOLD)) writeHold(to, hold(from), load(from));
        if (from.has(BOXES)) writeBoxes(to, boxes(from));
    }
    // endregion
}
