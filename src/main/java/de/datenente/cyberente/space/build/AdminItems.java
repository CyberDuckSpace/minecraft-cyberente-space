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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** All kinds of {@link AdminItem}, in the order they have in the hotbar. */
public final class AdminItems {

    /** One slot of the hotbar stays free for blocks. */
    static final int MOST = 8;

    /** The kind of an item. Only items of admins have it. */
    private static final NamespacedKey KIND = SpaceKeys.of("admin_item");

    private final Messages messages;
    private final List<AdminItem> kinds = new CopyOnWriteArrayList<>();

    public AdminItems(Messages messages) {
        this.messages = messages;
    }

    /** While the plugin is being enabled. */
    public void add(AdminItem kind) {
        boolean isTaken = this.kinds.stream().anyMatch(other -> other.id().equals(kind.id()));
        if (isTaken) throw new IllegalArgumentException("there is an admin item " + kind.id() + " already");
        this.kinds.add(kind);
    }

    /**
     * Puts what this admin may use into the free slots of his hotbar, and a free hand in front.
     *
     * @return whether there was anything to give and room for it
     */
    boolean handOut(Player admin) {
        PlayerInventory inventory = admin.getInventory();
        int given = 0;
        for (AdminItem kind : this.kinds) {
            int slot = inventory.firstEmpty();
            if (given == MOST || slot < 0 || slot > MOST) break;
            if (!kind.isHandedOut() || !admin.hasPermission(kind.permission())) continue;
            inventory.setItem(slot, item(kind));
            given++;
        }
        int free = inventory.firstEmpty();
        if (free >= 0 && free <= MOST) inventory.setHeldItemSlot(free);
        return given > 0;
    }

    static boolean hasOne(Player player) {
        return Stream.of(player.getInventory().getContents()).anyMatch(AdminItems::isOne);
    }

    private ItemStack item(AdminItem kind) {
        ItemStack item = kind.create();
        item.editMeta(meta -> {
            meta.itemName(this.messages.text(kind.texts().name()));
            meta.lore(this.messages.lines(kind.texts().info()).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
        });
        item.editPersistentDataContainer(data -> data.set(KIND, PersistentDataType.STRING, kind.id()));
        return item;
    }

    static boolean isOne(@Nullable ItemStack item) {
        return item != null && item.getPersistentDataContainer().has(KIND);
    }

    /** Empty for all other items, and for those this admin may not use. */
    Optional<AdminItem> of(@Nullable ItemStack item, Player admin) {
        if (!isOne(item)) return Optional.empty();
        String id = item.getPersistentDataContainer().get(KIND, PersistentDataType.STRING);
        return this.kinds.stream()
                .filter(kind -> kind.id().equals(id) && admin.hasPermission(kind.permission()))
                .findFirst();
    }
}
