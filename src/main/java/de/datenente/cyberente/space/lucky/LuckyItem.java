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
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.modes.PlayMode;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;

/** The Lucky Block. In its world every block that {@linkplain LuckyLook looks like one} is one, see {@link LuckyPlacing}. */
public final class LuckyItem {

    /** Stands for it in the plans of the islands; {@link LuckyLook} says what it really is. */
    public static final Material BLOCK = LuckyLook.LAMP;

    /** In {@code custom_model_data}, for the model in the resource pack. It is no mark of a device of space, those are shut there. */
    private static final String MODEL = SpaceKeys.of("lucky_block").asString();

    private final Messages messages;
    private final LuckyLook look;

    public LuckyItem(Messages messages, LuckyLook look) {
        this.messages = messages;
        this.look = look;
    }

    /** To put down in the world of the islands; elsewhere it is only decoration. */
    public ItemStack create() {
        BlockData block = this.look.data();
        ItemStack item = ItemStack.of(block.getMaterial());
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(MODEL));
        // Placed like this and not as a mushroom
        if (LuckyLook.isModel(block)) item.editMeta(BlockDataMeta.class, meta -> meta.setBlockData(block));
        item.setData(DataComponentTypes.ITEM_NAME, this.messages.text("lucky.item"));
        return item;
    }

    static boolean isItem(ItemStack item) {
        CustomModelData model = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        return model != null && model.strings().contains(MODEL);
    }

    /** On the region of the block. */
    public static boolean isLuckyBlock(Block block) {
        return PlayMode.of(block.getWorld()) == PlayMode.LUCKY && LuckyLook.matches(block.getBlockData());
    }
}
