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
package de.datenente.cyberente.space.vehicles.ship;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.upgrades.LevelTag;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.owners.OwnerTag;
import de.datenente.cyberente.space.vehicles.ship.animals.RescueBoxes;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoHold;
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
public final class ShipTag {

    /** Marks a UFO; as old as the first one, never change it. */
    private static final NamespacedKey UFO = SpaceKeys.of("ufo");

    /** The id of every other kind. */
    private static final NamespacedKey KIND = SpaceKeys.of("ship");

    private static final NamespacedKey COLOR = SpaceKeys.of("ship_color");

    /** The levels of its tractor beam; missing without any, so that UFOs from before stack with new ones. */
    private static final LevelTag BEAM =
            new LevelTag(SpaceKeys.of("ship_beam_level"), SpaceKeys.of("ship_beam_levels"));

    /** Who placed the ship; only roots have it. */
    private static final NamespacedKey OWNER = SpaceKeys.of("ship_owner");

    /** How much is in it: stacks and animals. */
    private static final NamespacedKey LOAD = SpaceKeys.of("ship_load");

    private static final NamespacedKey HOLD = SpaceKeys.of("ship_hold");
    private static final NamespacedKey BOXES = SpaceKeys.of("ship_boxes");
    /** What the cargo boxes in it are saved with in the database; missing if it is the id of the root. */
    private static final NamespacedKey CARGO = SpaceKeys.of("ship_cargo");

    /** How many boxes that are, {@link ShipCargo#UNKNOWN} if nobody could tell. */
    private static final NamespacedKey CARGO_COUNT = SpaceKeys.of("ship_cargo_count");

    private static final ListPersistentDataType<byte[], byte[]> BYTE_ARRAYS = PersistentDataType.LIST.byteArrays();

    private ShipTag() {}

    // region Kind, colour and levels
    /** Empty if it is no spaceship, or a kind this version does not know. */
    public static Optional<ShipData> read(PersistentDataContainerView container) {
        return kind(container).map(kind -> {
            String color = container.get(COLOR, PersistentDataType.STRING);
            boolean known = color != null && CarColors.BLOCKS.containsKey(color);
            return new ShipData(kind, known ? color : kind.defaultColor(), BEAM.read(container));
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
        BEAM.write(container, ship.beam());
    }

    /** Whether the levels of its beam can be changed without losing something. */
    static boolean hasReadableBeam(PersistentDataContainerView container) {
        return BEAM.isReadable(container);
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

    /** How many slots of the hold are used. */
    public static int stacks(PersistentDataContainerView container) {
        return Math.max(0, load(container) - boxes(container).size());
    }

    static boolean isEmpty(PersistentDataContainerView container) {
        return load(container) == 0 && cargoCount(container) == 0;
    }

    /** The items of a hold, as {@link CargoHold} writes them; empty if there never were any. */
    public static byte[] hold(PersistentDataContainerView container) {
        return container.getOrDefault(HOLD, PersistentDataType.BYTE_ARRAY, new byte[0]);
    }

    public static void writeHold(PersistentDataContainer container, byte[] items, int stacks) {
        container.set(HOLD, PersistentDataType.BYTE_ARRAY, items);
        container.set(
                LOAD, PersistentDataType.INTEGER, stacks + boxes(container).size());
    }

    /** The animals in the boxes, as {@link RescueBoxes} writes them. */
    public static List<byte[]> boxes(PersistentDataContainerView container) {
        return container.getOrDefault(BOXES, BYTE_ARRAYS, List.of());
    }

    public static void writeBoxes(PersistentDataContainer container, List<byte[]> animals) {
        int stacks = stacks(container);
        container.set(BOXES, BYTE_ARRAYS, animals);
        container.set(LOAD, PersistentDataType.INTEGER, stacks + animals.size());
    }

    static Optional<UUID> cargo(PersistentDataContainerView container) {
        return Optional.ofNullable(container.get(CARGO, PersistentDataType.STRING))
                .map(UUID::fromString);
    }

    static int cargoCount(PersistentDataContainerView container) {
        return container.getOrDefault(CARGO_COUNT, PersistentDataType.INTEGER, 0);
    }

    static void writeCargo(PersistentDataContainer container, UUID cargo, int count) {
        container.set(CARGO, PersistentDataType.STRING, cargo.toString());
        container.set(CARGO_COUNT, PersistentDataType.INTEGER, count);
    }

    /** How many bytes the load needs. */
    static int size(PersistentDataContainerView container) {
        return hold(container).length
                + boxes(container).stream().mapToInt(animal -> animal.length).sum();
    }

    /** Takes the load along when a ship is packed or placed. */
    static void copyLoad(PersistentDataContainerView from, PersistentDataContainer to) {
        if (from.has(HOLD) && stacks(from) > 0) writeHold(to, hold(from), stacks(from));
        if (!boxes(from).isEmpty()) writeBoxes(to, boxes(from));
        String cargo = from.get(CARGO, PersistentDataType.STRING);
        if (cargo != null && cargoCount(from) != 0) writeCargo(to, UUID.fromString(cargo), cargoCount(from));
    }
    // endregion
}
