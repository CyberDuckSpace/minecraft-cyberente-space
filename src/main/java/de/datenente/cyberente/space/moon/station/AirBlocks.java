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

import de.datenente.cyberente.space.MarkedBlocks;
import de.datenente.cyberente.space.moon.air.AirBlock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.BlockData;

/** The blocks of a world for one {@link AirScan} or {@link AirSupply}, on the thread of the region where it starts. */
public final class AirBlocks implements AirScan.Blocks, AirSupply.Devices {

    private static final Map<Material, AirScan.Kind> KINDS = new ConcurrentHashMap<>();

    private final World world;
    private final Map<Long, Boolean> usable = new HashMap<>();
    private final Map<Long, Set<Integer>> ducts = new HashMap<>();

    AirBlocks(World world) {
        this.world = world;
    }

    @Override
    public AirScan.Kind kind(BlockPos pos) {
        if (!isUsable(pos)) return AirScan.Kind.UNKNOWN;
        if (pos.y() < this.world.getMinHeight()) return AirScan.Kind.WALL;
        return kind(this.world.getType(pos.x(), pos.y(), pos.z()));
    }

    /** Loaded, and in this region (Folia). */
    private boolean isUsable(BlockPos pos) {
        int chunkX = pos.x() >> 4;
        int chunkZ = pos.z() >> 4;
        return this.usable.computeIfAbsent(
                chunk(pos),
                key -> Bukkit.isOwnedByCurrentRegion(this.world, chunkX, chunkZ)
                        && this.world.isChunkLoaded(chunkX, chunkZ));
    }

    private static long chunk(BlockPos pos) {
        return (long) (pos.x() >> 4) << 32 | (pos.z() >> 4) & 0xFFFFFFFFL;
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

    // region Devices
    @Override
    public AirSupply.Part part(BlockPos pos) {
        if (!isUsable(pos)) return AirSupply.Part.UNKNOWN;
        Material type = this.world.getType(pos.x(), pos.y(), pos.z());
        if (type == AirBlock.GENERATOR) return isWorking(pos) ? AirSupply.Part.GENERATOR : AirSupply.Part.NONE;
        return AirBlock.canBeDuct(type) && isDuct(pos) ? AirSupply.Part.DUCT : AirSupply.Part.NONE;
    }

    private boolean isDuct(BlockPos pos) {
        return this.ducts
                .computeIfAbsent(chunk(pos), key -> AirBlock.ducts(this.world.getChunkAt(pos.x() >> 4, pos.z() >> 4)))
                .contains(MarkedBlocks.place(pos.x(), pos.y(), pos.z()));
    }

    private boolean isWorking(BlockPos pos) {
        return AirBlock.isGenerator(this.world.getBlockAt(pos.x(), pos.y(), pos.z())) && hasBase(pos);
    }

    /** The 3x3 blocks below a generator. */
    public static List<BlockPos> base(BlockPos generator) {
        List<BlockPos> base = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                base.add(new BlockPos(generator.x() + x, generator.y() - 1, generator.z() + z));
            }
        }
        return base;
    }

    /** Whether there are 3x3 metal blocks below; what is not loaded counts. */
    boolean hasBase(BlockPos generator) {
        return base(generator).stream().allMatch(pos -> !isUsable(pos) || isMetal(pos));
    }

    private boolean isMetal(BlockPos pos) {
        return AirBlock.isBase(this.world.getType(pos.x(), pos.y(), pos.z()));
    }

    @Override
    public boolean isBase(BlockPos pos) {
        if (!isUsable(pos) || !isMetal(pos)) return false;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos above = new BlockPos(pos.x() + x, pos.y() + 1, pos.z() + z);
                if (part(above) == AirSupply.Part.GENERATOR) return true;
            }
        }
        return false;
    }
    // endregion
}
