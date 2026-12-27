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

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.BlockData;

/** The blocks of a world for one {@link AirScan}, on the thread of the region where it starts. */
final class AirBlocks implements AirScan.Blocks {

    private static final Map<Material, AirScan.Kind> KINDS = new ConcurrentHashMap<>();

    private final World world;
    private final Map<Long, Boolean> usable = new HashMap<>();

    AirBlocks(World world) {
        this.world = world;
    }

    @Override
    public AirScan.Kind kind(BlockPos pos) {
        int chunkX = pos.x() >> 4;
        int chunkZ = pos.z() >> 4;
        long chunk = (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
        boolean known = this.usable.computeIfAbsent(
                chunk,
                key -> Bukkit.isOwnedByCurrentRegion(this.world, chunkX, chunkZ)
                        && this.world.isChunkLoaded(chunkX, chunkZ));
        if (!known) return AirScan.Kind.UNKNOWN;
        if (pos.y() < this.world.getMinHeight()) return AirScan.Kind.WALL;
        return kind(this.world.getType(pos.x(), pos.y(), pos.z()));
    }

    /** Panes look tight. Otherwise a block is, if at least one side is closed: slabs and stairs are, fences and leaves not. */
    static AirScan.Kind kind(Material type) {
        return KINDS.computeIfAbsent(type, unknown -> {
            if (type.isAir() || !type.isBlock()) return AirScan.Kind.OPEN;
            if (Tag.DOORS.isTagged(type) || Tag.TRAPDOORS.isTagged(type)) return AirScan.Kind.DOOR;
            if (type.name().endsWith("GLASS_PANE")) return AirScan.Kind.WALL;
            BlockData data = type.createBlockData();
            for (BlockFace face : new BlockFace[] {BlockFace.DOWN, BlockFace.UP, BlockFace.NORTH, BlockFace.SOUTH}) {
                if (data.isFaceSturdy(face, BlockSupport.FULL)) return AirScan.Kind.WALL;
            }
            return AirScan.Kind.OPEN;
        });
    }

    @Override
    public boolean isUnderSky(BlockPos pos) {
        return pos.y() > this.world.getHighestBlockYAt(pos.x(), pos.z());
    }
}
