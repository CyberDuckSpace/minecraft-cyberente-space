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
package de.datenente.cyberente.space.labels;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** The chests that are more than chests: the one of a station, those with the own storage, and loading crates. */
public final class ChestLabels implements LabelSource {

    /**
     * Which kinds there are at the moment.
     *
     * @param hasShared whether the trapped chests of the stations are one for all
     * @param opensStorage whether a chest opens the own storage
     * @param crateOwner the name of the owner of a loading crate
     */
    public record Kinds(
            BooleanSupplier hasShared,
            BooleanSupplier hasStorage,
            Predicate<Block> opensStorage,
            Function<Block, Optional<String>> crateOwner) {}

    private static final int LINES = 2;

    private final Messages messages;
    private final StationBases bases;
    private final Kinds kinds;
    private final Function<World, List<Block>> enderChests;

    /** @param enderChests where else a station can have its ender chest */
    public ChestLabels(Messages messages, StationBases bases, Kinds kinds, Function<World, List<Block>> enderChests) {
        this.messages = messages;
        this.bases = bases;
        this.kinds = kinds;
        this.enderChests = enderChests;
    }

    @Override
    public Collection<Block> places(World world) {
        List<Block> places = new ArrayList<>(this.bases.stationChestPlaces(world));
        places.addAll(this.enderChests.apply(world));
        return places;
    }

    @Override
    public Optional<Label> label(Block block) {
        return switch (block.getType()) {
            case TRAPPED_CHEST -> chest(block, this::isShared, NpcMarker.STATION_CHEST, "station-chest.label");
            case CHEST -> chest(block, this::isStorage, NpcMarker.STORAGE, "storage.label");
            case ENDER_CHEST -> chest(block, this::isStorage, NpcMarker.STORAGE, "storage.label-all");
            case BARREL ->
                this.kinds
                        .crateOwner()
                        .apply(block)
                        .map(owner -> Label.over(
                                block.getLocation(), this.messages.text("crate.label", owner), LINES, NpcMarker.CRATE));
            default -> Optional.empty();
        };
    }

    private Optional<Label> chest(Block block, Predicate<Block> isKind, NpcMarker marker, String key) {
        if (!isKind.test(block)) return Optional.empty();
        Component text = this.messages.text(key);
        Optional<Location> spot = ChestHalves.spot(block, isKind);
        return spot.map(place -> new Label(text, LINES, marker, null, place));
    }

    private boolean isShared(Block block) {
        return block.getType() == Material.TRAPPED_CHEST
                && this.kinds.hasShared().getAsBoolean()
                && this.bases.isStorageChest(block);
    }

    private boolean isStorage(Block block) {
        return this.kinds.hasStorage().getAsBoolean()
                && this.kinds.opensStorage().test(block);
    }
}
