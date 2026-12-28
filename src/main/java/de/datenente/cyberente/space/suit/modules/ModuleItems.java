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
package de.datenente.cyberente.space.suit.modules;

import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** Modules as items, before they are built in and after they are taken out. Without the resource pack an echo shard. */
public final class ModuleItems {

    private static final Material MATERIAL = Material.ECHO_SHARD;

    private static final NamespacedKey MODULE = SpaceKeys.of("suit_module");
    private static final NamespacedKey LEVEL = SpaceKeys.of("suit_module_level");

    private final Messages messages;

    public ModuleItems(Messages messages) {
        this.messages = messages;
    }

    /** What a module item is. */
    public record Kind(SuitModule module, int level) {}

    public ItemStack create(Kind kind) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        look(item, kind.module());
        item.editMeta(meta -> {
            meta.itemName(name(kind));
            meta.lore(List.of(plain(effect(kind)), plain(this.messages.text("suit.module.lore"))));
            meta.getPersistentDataContainer()
                    .set(MODULE, PersistentDataType.STRING, kind.module().id());
            meta.getPersistentDataContainer().set(LEVEL, PersistentDataType.INTEGER, kind.level());
        });
        return item;
    }

    /** The pack has a picture for each; other echo shards stay as they are. */
    private static void look(ItemStack item, SuitModule module) {
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData()
                        .addString(SpaceKeys.of("suit_module_" + module.id()).asString()));
    }

    /** For a button of a menu. */
    public static MenuIcon icon(SuitModule module) {
        ItemStack item = ItemStack.of(MATERIAL);
        look(item, module);
        return new MenuIcon(module.icon(), item);
    }

    private static Component plain(Component line) {
        return line.decoration(TextDecoration.ITALIC, false);
    }

    /** Its name with the level. */
    public Component name(Kind kind) {
        return this.messages.text(
                "suit.module.with-level",
                this.messages.text(kind.module().nameKey()),
                SuitModule.numeral(kind.level()));
    }

    /** What it does. */
    public Component effect(Kind kind) {
        return this.messages.lines(kind.module().levelsKey()).get(kind.level() - 1);
    }

    /** Empty for all other items. */
    public static Optional<Kind> kindOf(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL) return Optional.empty();
        PersistentDataContainerView data = item.getPersistentDataContainer();
        String module = data.get(MODULE, PersistentDataType.STRING);
        Integer level = data.get(LEVEL, PersistentDataType.INTEGER);
        if (module == null || level == null || level < 1 || level > SuitModule.MAX_LEVEL) return Optional.empty();
        return SuitModule.find(module).map(found -> new Kind(found, level));
    }
}
