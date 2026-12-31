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
package de.datenente.cyberente.space.battery.charging;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.MarkedBlocks;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.Set;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * A plate in the floor that charges who stands on it: a giant mushroom block with bark only above and below, a state the
 * resource pack gives another look and that nature does not have. What makes it a pad is its mark in the chunk, so nobody can
 * build one out of mushrooms, and it needs no database.
 */
public final class ChargingPad {

    /** Of the item, the shop and the look in the resource pack. */
    public static final String ID = "charging_pad";

    public static final Material MATERIAL = Material.RED_MUSHROOM_BLOCK;

    /** Mars ore is the same block without bark. */
    private static final Set<BlockFace> BARK = Set.of(BlockFace.UP, BlockFace.DOWN);

    private static final MarkedBlocks PADS = new MarkedBlocks("charging_pads");

    private ChargingPad() {}

    private static BlockData look() {
        MultipleFacing look = (MultipleFacing) MATERIAL.createBlockData();
        look.getAllowedFaces().forEach(face -> look.setFace(face, BARK.contains(face)));
        return look;
    }

    // region Item
    public static ItemStack item(Messages messages) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(SpaceKeys.of(ID).asString()));
        item.editMeta(BlockDataMeta.class, meta -> {
            meta.itemName(messages.text("battery.pad.name"));
            meta.lore(messages.lines("battery.pad.info").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            // Placed like this and not as a mushroom
            meta.setBlockData(look());
            meta.getPersistentDataContainer().set(SpaceKeys.of(ID), PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    public static boolean isItem(ItemStack item) {
        return item.getType() == MATERIAL && item.getPersistentDataContainer().has(SpaceKeys.of(ID));
    }
    // endregion

    // region Block
    /** On the region of the block, like all the others. */
    public static boolean isPad(Block block) {
        return block.getType() == MATERIAL && PADS.has(block);
    }

    /** Whatever was here becomes a pad. */
    public static void place(Block block) {
        block.setBlockData(look(), false);
        PADS.add(block);
    }

    /** Another mushroom block above or below takes its bark away, and with it the look of the pack. */
    static void restore(Block pad) {
        BlockData look = look();
        if (!pad.getBlockData().equals(look)) pad.setBlockData(look, false);
    }

    static void forget(Block block) {
        PADS.remove(block);
    }
    // endregion
}
