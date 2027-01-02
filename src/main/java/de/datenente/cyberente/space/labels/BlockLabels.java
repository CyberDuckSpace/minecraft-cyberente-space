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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.npc.NpcMarkers;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Lets a {@link Label} float over every block that has one. It is never saved with the world, comes with its chunk and goes
 * with the block or the switch. Nobody can hit it, so clicks reach the block.
 */
public final class BlockLabels {

    /** On every text. */
    public static final NamespacedKey MARK = SpaceKeys.of("block_label");

    private static final long CHECK_TICKS = 20;
    private static final float VIEW_RANGE = 0.4F;
    private static final int CHUNK_BITS = 4;

    private final TaskScheduler scheduler;
    private final NpcMarkers markers;
    private final List<LabelSource> sources = new CopyOnWriteArrayList<>();
    private final BlockFinder finder;

    /** Those that are in no list of a source. */
    private final Set<Block> found = ConcurrentHashMap.newKeySet();

    /** By the block. */
    private final Map<Block, Shown> labels = new ConcurrentHashMap<>();

    private record Shown(Label label, TextDisplay text) {}

    public BlockLabels(TaskScheduler scheduler, NpcMarkers markers) {
        this.scheduler = scheduler;
        this.markers = markers;
        this.finder = new BlockFinder(
                scheduler, chunk -> this.sources.stream().flatMap(source -> source.in(chunk).stream()), block -> {
                    if (label(block).isPresent()) this.found.add(block);
                });
    }

    public void add(LabelSource source) {
        this.sources.add(source);
    }

    /** Once all sources are there. */
    public void start() {
        this.scheduler.runGlobal(this.finder::start);
        this.scheduler.runGlobalTimer(task -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    public Listener listener() {
        return this.finder;
    }

    /** On the global region. */
    private void check() {
        this.found.removeIf(block -> !isLoaded(block));
        Set<Block> places = new HashSet<>(this.found);
        Bukkit.getWorlds().forEach(world -> this.sources.forEach(source -> places.addAll(source.places(world))));
        this.labels.keySet().stream().filter(block -> !places.contains(block)).forEach(this::remove);
        for (Block block : places) {
            if (isLoaded(block)) this.scheduler.runAt(block.getLocation(), () -> keep(block));
        }
    }

    /** On the region of the block. */
    private Optional<Label> label(Block block) {
        return this.sources.stream()
                .flatMap(source -> source.label(block).stream())
                .findFirst();
    }

    /** On the region of the block. */
    private void keep(Block block) {
        Label label = label(block).orElse(null);
        if (label == null) {
            remove(block);
            return;
        }
        Shown shown = this.labels.get(block);
        if (shown != null && shown.text().isValid() && shown.label().equals(label)) return;
        remove(block);
        // At the edge of the loaded chunks a new one would not be valid, so there would be another one every second
        if (block.getChunk().getLoadLevel() != Chunk.LoadLevel.ENTITY_TICKING) return;
        // Of this plugin before it was loaded again
        label.spot()
                .getNearbyEntitiesByType(TextDisplay.class, 0.1, BlockLabels::isLabel)
                .forEach(TextDisplay::remove);
        TextDisplay text = spawn(label);
        this.labels.put(block, new Shown(label, text));
        if (label.marker() != null) this.markers.above(text, label.marker(), label.markerHeight(), () -> true);
        Label.Model model = label.model();
        if (model != null) {
            this.markers.model(text, model.look(), model.place(block.getLocation(), label.spot()));
        }
    }

    /** From any thread. */
    private void remove(Block block) {
        Shown shown = this.labels.remove(block);
        if (shown != null) this.scheduler.runOn(shown.text(), shown.text()::remove, null);
    }

    private static TextDisplay spawn(Label label) {
        Location spot = label.spot();
        return spot.getWorld().spawn(spot, TextDisplay.class, text -> {
            text.setPersistent(false);
            text.getPersistentDataContainer().set(MARK, PersistentDataType.BOOLEAN, true);
            text.setBillboard(Display.Billboard.VERTICAL);
            text.setBrightness(new Display.Brightness(15, 15));
            text.setViewRange(VIEW_RANGE);
            text.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(Label.SCALE), new AxisAngle4f()));
            text.text(label.text());
        });
    }

    private static boolean isLabel(TextDisplay display) {
        return display.getPersistentDataContainer().has(MARK);
    }

    private static boolean isLoaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> CHUNK_BITS, block.getZ() >> CHUNK_BITS);
    }
}
