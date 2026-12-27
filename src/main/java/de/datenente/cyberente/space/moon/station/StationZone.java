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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.moon.station.StationMarker.Entry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.jspecify.annotations.Nullable;

/**
 * Protects what the plugin has built: stations, landing pads and the tunnel between them. Only the blocks of the
 * building themselves: players can put something in and take it out again, and harvest the greenhouse. Admins change
 * the building with {@link BuildMode}.
 */
public final class StationZone implements Listener {

    /** A finished building in its world, with the blocks that belong to it. */
    record Building(StationSite site, int floor, Map<BlockPos, Material> blocks) {

        Building(Entry entry, Map<BlockPos, Material> blocks) {
            this(entry.site(), entry.floor(), blocks);
        }

        boolean has(int x, int y, int z, Material type) {
            return this.blocks.get(new BlockPos(x - this.site.x(), y - this.floor, z - this.site.z())) == type;
        }
    }

    private final Messages messages;
    private final BuildMode buildMode;

    private final List<Function<World, Stream<Building>>> sources = new CopyOnWriteArrayList<>();
    private final Map<UUID, List<Building>> buildings = new ConcurrentHashMap<>();

    public StationZone(Messages messages, BuildMode buildMode) {
        this.messages = messages;
        this.buildMode = buildMode;
    }

    /** @param source asked on the global region */
    void add(Function<World, Stream<Building>> source) {
        this.sources.add(source);
    }

    /** Looks for finished buildings. On the global region. */
    public void refresh(World world) {
        this.buildings.put(
                world.getUID(),
                this.sources.stream().flatMap(source -> source.apply(world)).toList());
    }

    /** What belongs to a building: no air and no plants. */
    static Map<BlockPos, Material> solid(Map<BlockPos, String> blueprint) {
        Map<BlockPos, Material> solid = new HashMap<>();
        blueprint.forEach((pos, block) -> {
            int properties = block.indexOf('[');
            String name = properties < 0 ? block : block.substring(0, properties);
            if (!StationBlueprint.isPlantOrAir(name)) solid.put(pos, Material.matchMaterial(name));
        });
        return Map.copyOf(solid);
    }

    // region Asking
    private boolean isProtected(Block block) {
        return isProtected(block, block.getType());
    }

    private boolean isProtected(Block block, Material type) {
        return this.buildings.getOrDefault(block.getWorld().getUID(), List.of()).stream()
                .anyMatch(building -> building.has(block.getX(), block.getY(), block.getZ(), type));
    }

    private void protect(Cancellable event, Block block, Material type, @Nullable Entity cause) {
        if (!isProtected(block, type) || this.buildMode.isOn(cause)) return;
        event.setCancelled(true);
        if (cause instanceof Player player) {
            boolean admin = player.hasPermission(BuildMode.PERMISSION);
            player.sendActionBar(this.messages.text(admin ? "build.protected-admin" : "build.protected"));
        }
    }
    // endregion

    // region Changes
    /** Before the listeners for ores and lasers. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), event.getPlayer());
    }

    /** Into the water of the greenhouse. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        protect(event, event.getBlock(), event.getBlockReplacedState().getType(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), event.getPlayer());
    }

    /** Mobs that take blocks, and trampled fields. */
    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        protect(event, event.getBlock(), event.getBlock().getType(), null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isProtected);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isProtected);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtected)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtected)) event.setCancelled(true);
    }
    // endregion
}
