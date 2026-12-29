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
package de.datenente.cyberente.space.upgrades;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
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

/**
 * A level that is paid but not built in yet, as an item. Usually it is built in at once and nobody sees it. If the part is
 * gone by then, or the server failed in between, it lies in the inventory and can be built in later: at every moment the
 * order, the kit or the better item is there, and only one of them.
 */
public final class UpgradeKits {

    private static final Material MATERIAL = Material.ECHO_SHARD;

    private static final NamespacedKey UPGRADE = SpaceKeys.of("upgrade_kit");
    private static final NamespacedKey LEVEL = SpaceKeys.of("upgrade_kit_level");

    private final Messages messages;

    public UpgradeKits(Messages messages) {
        this.messages = messages;
    }

    /**
     * What a kit is for.
     *
     * @param upgrade its id. One from before each value of a device had a level of its own has the id of the device, and makes
     *     all of them better
     */
    public record Kit(String upgrade, int level) {

        public boolean isFor(Upgrade other, int nextLevel) {
            boolean isForAll =
                    other.device() != null && this.upgrade.equals(other.device().id());
            return (isForAll || this.upgrade.equals(other.id())) && this.level == nextLevel;
        }
    }

    public ItemStack create(Upgrade upgrade, int level) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.editMeta(meta -> {
            meta.itemName(this.messages.text("upgrade.kit.name", name(upgrade), level));
            Component lore = this.messages.text("upgrade.kit.lore");
            meta.lore(List.of(lore.decoration(TextDecoration.ITALIC, false)));
            meta.getPersistentDataContainer().set(UPGRADE, PersistentDataType.STRING, upgrade.id());
            meta.getPersistentDataContainer().set(LEVEL, PersistentDataType.INTEGER, level);
        });
        return item;
    }

    /** With the device it is for. */
    private Component name(Upgrade upgrade) {
        Component name = this.messages.text(upgrade.nameKey());
        return upgrade.device() == null
                ? name
                : this.messages.text(
                        "upgrade.kit.value", this.messages.text(upgrade.device().nameKey()), name);
    }

    /** Empty for all other items. */
    public static Optional<Kit> of(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL) return Optional.empty();
        PersistentDataContainerView data = item.getPersistentDataContainer();
        String upgrade = data.get(UPGRADE, PersistentDataType.STRING);
        Integer level = data.get(LEVEL, PersistentDataType.INTEGER);
        return upgrade == null || level == null ? Optional.empty() : Optional.of(new Kit(upgrade, level));
    }
}
