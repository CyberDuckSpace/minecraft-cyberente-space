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
package de.datenente.cyberente.space.build;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * One kind of item in the inventory of {@link BuildMode}. Further kinds only have to be added to {@link AdminItems}.
 *
 * <p>An item that is a block is placed like any other, so its own listeners do their work; {@link #onPlace} does the rest.
 */
public interface AdminItem {

    /** Its name in the mark of the item, unique among all kinds. */
    String id();

    Texts texts();

    /** What the admin needs besides {@link BuildMode#PERMISSION}. */
    String permission();

    /** Whether its part is switched on: others are not handed out. */
    default boolean isHandedOut() {
        return true;
    }

    /** A new one, without name, text and mark: {@link AdminItems} adds them. */
    ItemStack create();

    /**
     * Before the block is there.
     *
     * @return false if it must not stand there; the admin is told
     */
    default boolean canPlace(Player admin, Block block) {
        return true;
    }

    /** The block is there. On its region. */
    default void onPlace(Player admin, Block block) {}

    /**
     * A click on a block with the item in the main hand. On the region of the block.
     *
     * @return false to place the item as a block
     */
    default boolean onClick(Player admin, Click click) {
        return false;
    }

    /**
     * Keys of {@code messages.json}.
     *
     * @param info what it does, in some lines
     */
    record Texts(String name, String info) {}

    /**
     * @param face the side of the block
     * @param isLeft as for breaking
     */
    record Click(Block block, BlockFace face, boolean isLeft) {}
}
