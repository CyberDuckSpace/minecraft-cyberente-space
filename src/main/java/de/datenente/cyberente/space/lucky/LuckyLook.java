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
package de.datenente.cyberente.space.lucky;

import java.util.Set;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.generator.ChunkGenerator.ChunkData;

/**
 * What a Lucky Block is made of. The resource pack gives one state of the red mushroom block its own look, the same as in
 * {@code generate_lucky.py} there. That block gives no light, so an invisible one above it does. Without such a pack it is a
 * froglight; those stay Lucky Blocks when the pack comes.
 */
public final class LuckyLook {

    static final Material LAMP = Material.OCHRE_FROGLIGHT;
    static final Material MUSHROOM = Material.RED_MUSHROOM_BLOCK;

    /** The sides with skin. It does not grow like this, and the ore of Mars and the charging pad have other ones. */
    private static final Set<BlockFace> SKIN = Set.of(BlockFace.UP, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.WEST);

    private final BooleanSupplier isInPack;

    /** @param isInPack whether the players get a pack that has the model, asked each time */
    public LuckyLook(BooleanSupplier isInPack) {
        this.isInPack = isInPack;
    }

    /** For new ones. From any thread. */
    BlockData data() {
        return this.isInPack.getAsBoolean() ? model() : LAMP.createBlockData();
    }

    private static BlockData model() {
        MultipleFacing model = (MultipleFacing) MUSHROOM.createBlockData();
        model.getAllowedFaces().forEach(face -> model.setFace(face, SKIN.contains(face)));
        return model;
    }

    /** Whether this can be a Lucky Block; whether it is one depends on the world. */
    static boolean matches(BlockData block) {
        return block.getMaterial() == LAMP || isModel(block);
    }

    static boolean isModel(BlockData block) {
        return block.getMaterial() == MUSHROOM
                && block instanceof MultipleFacing faces
                && faces.getFaces().equals(SKIN);
    }

    // region World
    /** On the region of the block. */
    void place(Block block) {
        block.setBlockData(data(), false);
        light(block);
    }

    /** Puts the light above one with the model, if there is room. */
    static void light(Block block) {
        Block above = block.getRelative(BlockFace.UP);
        if (isModel(block.getBlockData()) && above.isEmpty()) above.setType(Material.LIGHT, false);
    }

    /** Where the light of a Lucky Block was. */
    static void darken(Block block) {
        Block above = block.getRelative(BlockFace.UP);
        if (above.getType() == Material.LIGHT) above.setType(Material.AIR, false);
    }

    /** Whether something can be put here; the light gives way and comes back when the place is free again. */
    static boolean isFree(Block block) {
        return block.isEmpty() || block.getType() == Material.LIGHT;
    }

    /** While a chunk is made. Nothing comes above it later. */
    void draw(ChunkData chunk, int x, int y, int z) {
        BlockData data = data();
        chunk.setBlock(x, y, z, data);
        if (isModel(data) && chunk.getType(x, y + 1, z).isAir()) chunk.setBlock(x, y + 1, z, Material.LIGHT);
    }
    // endregion
}
