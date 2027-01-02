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
package de.datenente.cyberente.space.trash;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.MarkedBlocks;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * A flower pot that throws away what somebody puts into it. What makes it one is its mark in the chunk; those with the pack see
 * a model around it.
 */
public final class TrashCan {

    /** Of the item. */
    public static final String ID = "trash_can";

    public static final Material MATERIAL = Material.FLOWER_POT;

    /** Until 3.3: too big for a small model. */
    private static final Material OLD = Material.CAULDRON;

    private static final MarkedBlocks CANS = new MarkedBlocks("trash_cans");

    private TrashCan() {}

    public static ItemStack item(Messages messages) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.itemName(messages.text("trash-can.name"));
            meta.lore(messages.lines("trash-can.lore").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.getPersistentDataContainer().set(SpaceKeys.of(ID), PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    static boolean isItem(ItemStack item) {
        return isMaterial(item.getType()) && item.getPersistentDataContainer().has(SpaceKeys.of(ID));
    }

    // region Block
    /** On the region of the block, like all the others. */
    public static boolean isCan(Block block) {
        return isMaterial(block.getType()) && CANS.has(block);
    }

    /** Whatever was here becomes one. */
    public static void place(Block block) {
        block.setType(MATERIAL, false);
        CANS.add(block);
    }

    /** Those from before become small, on the region of the chunk. */
    static void renew(Chunk chunk) {
        for (Block block : in(chunk)) if (block.getType() == OLD) place(block);
    }

    static boolean isMaterial(Material material) {
        return material == MATERIAL || material == OLD;
    }

    static void forget(Block block) {
        CANS.remove(block);
    }

    static List<Block> in(Chunk chunk) {
        return CANS.blocks(chunk);
    }
    // endregion
}
