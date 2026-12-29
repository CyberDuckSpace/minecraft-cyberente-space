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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/** A {@link Seller} on this server. What waits for him is in the data of the player, next to the inventory. */
final class PlayerSeller implements Seller {

    private static final NamespacedKey ORDER = SpaceKeys.of("sell_order");
    private static final NamespacedKey TRAY = SpaceKeys.of("sell_tray");
    private static final NamespacedKey KEPT = SpaceKeys.of("sell_kept");

    private static final NamespacedKey ID = SpaceKeys.of("id");
    private static final NamespacedKey DAY = SpaceKeys.of("day");
    private static final NamespacedKey PRICE = SpaceKeys.of("price");
    private static final NamespacedKey GROUP = SpaceKeys.of("group");
    private static final NamespacedKey ITEMS = SpaceKeys.of("items");

    /**
     * Core marks each player with the group of worlds his inventory is from ({@code GroupInventories}). The world he is in
     * may already be another one.
     */
    private static final NamespacedKey INVENTORY_GROUP = new NamespacedKey("cyberente", "inventory_group");

    /** All worlds share one inventory. */
    private static final String NO_GROUP = "";

    private final Player player;
    private final Runnable onWaiting;

    /** @param onWaiting called when something is still waiting after {@link #handBack} */
    PlayerSeller(Player player, Runnable onWaiting) {
        this.player = player;
        this.onWaiting = onWaiting;
    }

    @Override
    public UUID id() {
        return this.player.getUniqueId();
    }

    @Override
    public String group() {
        return data().getOrDefault(INVENTORY_GROUP, PersistentDataType.STRING, NO_GROUP);
    }

    private PersistentDataContainer data() {
        return this.player.getPersistentDataContainer();
    }

    // region Order
    @Override
    public @Nullable SaleOrder order() {
        PersistentDataContainer order = data().get(ORDER, PersistentDataType.TAG_CONTAINER);
        if (order == null) return null;
        String id = order.get(ID, PersistentDataType.STRING);
        String day = order.get(DAY, PersistentDataType.STRING);
        Long price = order.get(PRICE, PersistentDataType.LONG);
        Items items = Items.of(order);
        if (id == null || day == null || price == null || items == null) return null;
        return new SaleOrder(UUID.fromString(id), LocalDate.parse(day), price, items.group(), items.items());
    }

    @Override
    public void setOrder(@Nullable SaleOrder order) {
        if (order == null) {
            data().remove(ORDER);
            return;
        }
        PersistentDataContainer saved = new Items(order.group(), order.items()).saved(data());
        saved.set(ID, PersistentDataType.STRING, order.id().toString());
        saved.set(DAY, PersistentDataType.STRING, order.day().toString());
        saved.set(PRICE, PersistentDataType.LONG, order.price());
        data().set(ORDER, PersistentDataType.TAG_CONTAINER, saved);
    }
    // endregion

    // region Tray
    /** What lies in the open window right now, and what the player holds with the mouse there. */
    void setTray(String group, List<ItemStack> items) {
        if (items.isEmpty()) data().remove(TRAY);
        else data().set(TRAY, PersistentDataType.TAG_CONTAINER, new Items(group, items).saved(data()));
    }

    /** The server has crashed or stopped while the window was open: the items wait for the player now. */
    void keepTray() {
        PersistentDataContainer tray = data().get(TRAY, PersistentDataType.TAG_CONTAINER);
        Items items = tray == null ? null : Items.of(tray);
        if (items == null) return;
        keep(items.group(), items.items());
        data().remove(TRAY);
    }
    // endregion

    // region Waiting items
    @Override
    public void keep(String group, List<ItemStack> items) {
        if (items.isEmpty()) return;
        List<Items> kept = new ArrayList<>(kept());
        kept.add(new Items(group, List.copyOf(items)));
        setKept(kept);
    }

    /** Of the dead the inventory is gone, so they get it later. */
    @Override
    public int handBack() {
        List<Items> kept = kept();
        if (kept.isEmpty()) return 0;
        String here = group();
        // While changing the world, isDead() is true for the living as well
        boolean isDead = this.player.getHealth() <= 0;
        List<Items> left = new ArrayList<>();
        int waiting = 0;
        for (Items items : kept) {
            if (!items.fits(here)) {
                left.add(items);
                continue;
            }
            List<ItemStack> rest = isDead ? items.items() : addTo(this.player, items.items());
            if (rest.isEmpty()) continue;
            left.add(new Items(items.group(), rest));
            waiting += rest.stream().mapToInt(ItemStack::getAmount).sum();
        }
        setKept(left);
        if (!left.isEmpty()) this.onWaiting.run();
        return waiting;
    }

    /** @return what there is no room for */
    static List<ItemStack> addTo(Player player, List<ItemStack> items) {
        if (items.isEmpty()) return List.of();
        return List.copyOf(player.getInventory()
                .addItem(items.stream().map(ItemStack::clone).toArray(ItemStack[]::new))
                .values());
    }

    private List<Items> kept() {
        List<PersistentDataContainer> kept = data().get(KEPT, PersistentDataType.LIST.dataContainers());
        if (kept == null) return List.of();
        List<Items> all = new ArrayList<>();
        for (PersistentDataContainer saved : kept) {
            Items items = Items.of(saved);
            if (items == null)
                throw new IllegalStateException("Unknown items are waiting for " + this.player.getName());
            all.add(items);
        }
        return all;
    }

    private void setKept(List<Items> kept) {
        if (kept.isEmpty()) {
            data().remove(KEPT);
            return;
        }
        List<PersistentDataContainer> saved =
                kept.stream().map(items -> items.saved(data())).toList();
        data().set(KEPT, PersistentDataType.LIST.dataContainers(), saved);
    }
    // endregion

    @Override
    public void save() {
        this.player.saveData();
    }

    @Override
    public void tell(Component text) {
        this.player.sendMessage(text);
    }

    /** Items with the worlds they are from. */
    private record Items(String group, List<ItemStack> items) {

        static @Nullable Items of(PersistentDataContainerView saved) {
            String group = saved.get(GROUP, PersistentDataType.STRING);
            byte[] items = saved.get(ITEMS, PersistentDataType.BYTE_ARRAY);
            if (group == null || items == null) return null;
            return new Items(group, List.of(ItemStack.deserializeItemsFromBytes(items)));
        }

        boolean fits(String inventory) {
            return this.group.equals(inventory) || this.group.equals(NO_GROUP) || inventory.equals(NO_GROUP);
        }

        PersistentDataContainer saved(PersistentDataContainer player) {
            PersistentDataContainer saved = player.getAdapterContext().newPersistentDataContainer();
            saved.set(GROUP, PersistentDataType.STRING, this.group);
            saved.set(ITEMS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(this.items));
            return saved;
        }
    }
}
