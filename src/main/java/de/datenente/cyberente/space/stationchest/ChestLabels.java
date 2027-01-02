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
package de.datenente.cyberente.space.stationchest;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Chest;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The text above every chest of a station. It is never saved with the world, comes with its chunk and goes with the chest or
 * the switch. Nobody can hit it, so clicks reach the chest.
 */
final class ChestLabels {

    private static final NamespacedKey MARK = SpaceKeys.of("station_chest_label");
    private static final long CHECK_TICKS = 20;

    /** Of the lower line, from the bottom of the chest. */
    private static final double HEIGHT = 1.1;

    /** Small enough for the wall behind the chest and the chests beside it. */
    private static final float SCALE = 0.7F;

    private static final float VIEW_RANGE = 0.4F;
    private static final int CHUNK_BITS = 4;

    private final TaskScheduler scheduler;
    private final Messages messages;
    private final StationBases bases;
    private final BooleanSupplier enabled;

    /** By the chest. */
    private final Map<Block, TextDisplay> labels = new ConcurrentHashMap<>();

    ChestLabels(TaskScheduler scheduler, Messages messages, StationBases bases, BooleanSupplier enabled) {
        this.scheduler = scheduler;
        this.messages = messages;
        this.bases = bases;
        this.enabled = enabled;
    }

    void start() {
        this.scheduler.runGlobalTimer(task -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** On the global region. */
    private void check() {
        Set<Block> chests = this.enabled.getAsBoolean() ? chests() : Set.of();
        this.labels.keySet().stream().filter(chest -> !chests.contains(chest)).forEach(this::remove);
        for (Block chest : chests) {
            if (isLoaded(chest)) this.scheduler.runAt(chest.getLocation(), () -> keep(chest));
        }
    }

    private Set<Block> chests() {
        return Bukkit.getWorlds().stream()
                .flatMap(world -> this.bases.stationChestPlaces(world).stream())
                .collect(Collectors.toSet());
    }

    /** On the region of the chest. */
    private void keep(Block chest) {
        Location spot = spot(chest).orElse(null);
        if (spot == null) {
            remove(chest);
            return;
        }
        TextDisplay label = this.labels.get(chest);
        if (label != null && label.isValid()) {
            // Another chest was put beside it
            if (label.getLocation().distanceSquared(spot) > 0) label.teleportAsync(spot);
            return;
        }
        // At the edge of the loaded chunks a new one would not be valid, so there would be another one every second
        if (chest.getChunk().getLoadLevel() != Chunk.LoadLevel.ENTITY_TICKING) return;
        // Of this plugin before it was loaded again
        spot.getNearbyEntitiesByType(TextDisplay.class, 1, ChestLabels::isLabel).forEach(TextDisplay::remove);
        this.labels.put(chest, spawn(spot));
    }

    /** From any thread. */
    private void remove(Block chest) {
        TextDisplay label = this.labels.remove(chest);
        if (label != null) this.scheduler.runOn(label, label::remove, null);
    }

    /** Empty if there is no such chest, or the other half has the text. */
    private Optional<Location> spot(Block block) {
        if (block.getType() != Material.TRAPPED_CHEST || !(block.getBlockData() instanceof Chest chest)) {
            return Optional.empty();
        }
        Location spot = block.getLocation().add(0.5, HEIGHT, 0.5);
        BlockFace other = otherHalf(chest.getType(), chest.getFacing());
        if (other == BlockFace.SELF) return Optional.of(spot);
        boolean isSecond = chest.getType() == Chest.Type.RIGHT && this.bases.isStorageChest(block.getRelative(other));
        if (isSecond) return Optional.empty();
        return Optional.of(spot.add(other.getDirection().multiply(0.5)));
    }

    /** Where the other half of a large chest is; {@link BlockFace#SELF} for a small one. */
    static BlockFace otherHalf(Chest.Type type, BlockFace facing) {
        return switch (type) {
            case SINGLE -> BlockFace.SELF;
            case LEFT -> clockwise(facing);
            case RIGHT -> clockwise(facing).getOppositeFace();
        };
    }

    private static BlockFace clockwise(BlockFace facing) {
        return switch (facing) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST -> BlockFace.NORTH;
            default -> throw new IllegalArgumentException("A chest does not look " + facing);
        };
    }

    private TextDisplay spawn(Location spot) {
        return spot.getWorld().spawn(spot, TextDisplay.class, label -> {
            label.setPersistent(false);
            label.getPersistentDataContainer().set(MARK, PersistentDataType.BOOLEAN, true);
            label.setBillboard(Display.Billboard.VERTICAL);
            label.setBrightness(new Display.Brightness(15, 15));
            label.setViewRange(VIEW_RANGE);
            label.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(SCALE, SCALE, SCALE), new AxisAngle4f()));
            label.text(this.messages.text("station-chest.label"));
        });
    }

    private static boolean isLabel(TextDisplay display) {
        return display.getPersistentDataContainer().has(MARK);
    }

    private static boolean isLoaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> CHUNK_BITS, block.getZ() >> CHUNK_BITS);
    }
}
