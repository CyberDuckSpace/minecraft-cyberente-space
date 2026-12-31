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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.build.SignText;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Rotatable;
import org.bukkit.block.sign.Side;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;

/**
 * The suit bench: a giant mushroom block with skin on no side or on one, like the ores of the planets, so the resource pack can
 * give only these states another look, see {@link BenchLook}. The sign on top says what it is, also without the pack.
 */
public final class BenchBlock {

    private static final Material MATERIAL = Material.BROWN_MUSHROOM_BLOCK;

    /** On the signs from before Space 2.4.0. */
    private static final String OLD_NAME = "Anzugbank";

    private BenchBlock() {}

    /** Whether it is a bench or its sign. Where it may stand is up to the caller. */
    static boolean isBenchOrSign(Block block) {
        return isBench(block) || block.getType() == Material.OAK_SIGN && isBench(block.getRelative(BlockFace.DOWN));
    }

    public static boolean isBench(Block block) {
        return block.getType() == MATERIAL && look(block.getBlockData()).isPresent();
    }

    /** The same for a block in a snapshot. */
    public static boolean isBench(BlockData block) {
        return block.getMaterial() == MATERIAL && look(block).isPresent();
    }

    private static Optional<BenchLook> look(BlockData block) {
        return block instanceof MultipleFacing faces ? BenchLook.of(faces.getFaces()) : Optional.empty();
    }

    private static BlockData bench(BenchLook look) {
        MultipleFacing bench = (MultipleFacing) MATERIAL.createBlockData();
        bench.getAllowedFaces().forEach(face -> bench.setFace(face, look.skin().contains(face)));
        return bench;
    }

    /** For admins with {@code /build}, e.g. where the place in the station is taken. */
    public static ItemStack item(Messages messages) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addString(SpaceKeys.of("suit_bench").asString()));
        item.editMeta(BlockDataMeta.class, meta -> {
            meta.itemName(messages.text("suit.bench.title"));
            meta.lore(List.of(messages.text("suit.bench.where").decoration(TextDecoration.ITALIC, false)));
            // Placed like this and not as a mushroom
            meta.setBlockData(bench(BenchLook.NORMAL));
        });
        return item;
    }

    /** Whether there is room for bench and sign. */
    public static boolean fits(Material place, Material above) {
        return place.isAir() && above.isAir();
    }

    /**
     * Puts a bench with its sign here, whatever was there. On the thread of the block's region.
     *
     * @param front where the sign looks
     */
    public static void place(Block block, BlockFace front, BenchLook look, List<Component> text) {
        block.setBlockData(bench(look), false);
        Rotatable rotation = (Rotatable) Material.OAK_SIGN.createBlockData();
        rotation.setRotation(front);
        Block above = block.getRelative(BlockFace.UP);
        above.setBlockData(rotation, false);
        if (!(above.getState(false) instanceof Sign sign)) return;
        SignText.write(sign, text);
    }

    /** Gives a bench another look, and leaves everything else as it is. On the thread of the block's region. */
    public static void restyle(Block block, BenchLook look) {
        if (isBench(block)) block.setBlockData(bench(look), false);
    }

    /** Gives the sign of a bench its new text if it still has the old name. On the thread of the block's region. */
    public static void renameSign(Block bench, List<Component> text) {
        if (!isBench(bench) || !(bench.getRelative(BlockFace.UP).getState(false) instanceof Sign sign)) return;
        boolean hasOldName = sign.getSide(Side.FRONT).lines().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .anyMatch(OLD_NAME::equals);
        if (hasOldName) SignText.write(sign, text);
    }
}
