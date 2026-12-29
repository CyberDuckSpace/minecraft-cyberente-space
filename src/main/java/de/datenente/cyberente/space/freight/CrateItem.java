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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The loading crate as item and as block: a barrel with a mark. The barrel itself stays empty, what players put in is in the
 * storage.
 */
final class CrateItem {

    static final String ID = "loading_crate";
    static final Material BLOCK = Material.BARREL;

    private static final NamespacedKey ITEM = SpaceKeys.of(ID);
    private static final NamespacedKey CRATE = SpaceKeys.of("loading_crate_id");
    private static final NamespacedKey OWNER = SpaceKeys.of("loading_crate_owner");
    private static final NamespacedKey OWNER_NAME = SpaceKeys.of("loading_crate_owner_name");

    private final Messages messages;

    CrateItem(Messages messages) {
        this.messages = messages;
    }

    void registerRecipe(Plugin plugin) {
        CustomShapedRecipe.of()
                .key("loading_crate")
                .shape("IPI", "PBP", "IPI")
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('P', Material.PAPER)
                .ingredient('B', Material.BARREL)
                .result(create())
                .register(plugin);
    }

    ItemStack create() {
        ItemStack item = ItemStack.of(BLOCK);
        item.editMeta(meta -> {
            meta.displayName(this.messages.text("crate.item.name").decoration(TextDecoration.ITALIC, false));
            meta.lore(this.messages.lines("crate.item.lore").stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(ITEM, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    static boolean isCrate(ItemStack item) {
        return item.getType() == BLOCK && item.getPersistentDataContainer().has(ITEM);
    }

    // region Block
    /** On the region of the block. */
    static boolean isCrate(Block block) {
        return block.getType() == BLOCK
                && block.getState(false) instanceof TileState state
                && state.getPersistentDataContainer().has(CRATE);
    }

    /** On the region of the block. */
    static Optional<Crate> read(Block block) {
        if (block.getType() != BLOCK || !(block.getState(false) instanceof TileState state)) return Optional.empty();
        PersistentDataContainer data = state.getPersistentDataContainer();
        String id = data.get(CRATE, PersistentDataType.STRING);
        String owner = data.get(OWNER, PersistentDataType.STRING);
        String name = data.get(OWNER_NAME, PersistentDataType.STRING);
        if (id == null || owner == null || name == null) return Optional.empty();
        return Optional.of(Crate.at(block, UUID.fromString(id), UUID.fromString(owner), name));
    }

    /** Makes a crate of a barrel that was just placed. */
    static void mark(Block block, Player owner) {
        if (!(block.getState() instanceof TileState state)) return;
        PersistentDataContainer data = state.getPersistentDataContainer();
        data.set(CRATE, PersistentDataType.STRING, UUID.randomUUID().toString());
        data.set(OWNER, PersistentDataType.STRING, owner.getUniqueId().toString());
        data.set(OWNER_NAME, PersistentDataType.STRING, owner.getName());
        state.update();
    }
    // endregion
}
