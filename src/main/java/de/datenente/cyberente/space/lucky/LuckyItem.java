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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.modes.PlayMode;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

/**
 * The Lucky Block. In its world every block of this kind is one: it shines yellow on Java and Bedrock, and nobody can make it
 * there.
 */
public final class LuckyItem {

    public static final Material BLOCK = Material.OCHRE_FROGLIGHT;

    private final Messages messages;

    public LuckyItem(Messages messages) {
        this.messages = messages;
    }

    /** To put down in the world of the islands; elsewhere it is a lamp. */
    public ItemStack create() {
        ItemStack item = ItemStack.of(BLOCK);
        item.setData(DataComponentTypes.ITEM_NAME, this.messages.text("lucky.item"));
        return item;
    }

    /** On the region of the block. */
    public static boolean isLuckyBlock(Block block) {
        return block.getType() == BLOCK && PlayMode.of(block.getWorld()) == PlayMode.LUCKY;
    }
}
