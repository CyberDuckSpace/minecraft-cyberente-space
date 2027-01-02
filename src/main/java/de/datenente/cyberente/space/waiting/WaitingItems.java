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
package de.datenente.cyberente.space.waiting;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Items that belong to a player but have no room in the inventory, or are from other worlds. They are saved on the player,
 * next to the inventory, so there is no moment in which a crash would lose or double one. On the player's thread.
 */
public final class WaitingItems {

    /** Called so since only Vega had some. */
    private static final NamespacedKey KEPT = SpaceKeys.of("sell_kept");

    /**
     * Core marks each player with the group of worlds his inventory is from ({@code GroupInventories}). The world he is in
     * may already be another one.
     */
    private static final NamespacedKey INVENTORY_GROUP = new NamespacedKey("cyberente", "inventory_group");

    /** While they are there, the windows of storage and sale have saved what the player holds with the mouse. */
    private static final List<NamespacedKey> WINDOWS =
            List.of(SpaceKeys.of("storage_change"), SpaceKeys.of("sell_tray"));

    private final Player player;
    private final Runnable onWaiting;

    /** @param onWaiting called when something is still waiting after {@link #handBack} */
    WaitingItems(Player player, Runnable onWaiting) {
        this.player = player;
        this.onWaiting = onWaiting;
    }

    /**
     * Writes the file of the player now. The game leaves out what he holds with the mouse, a crash would lose it: in the file
     * it is waiting for him.
     */
    public static void save(Player player) {
        ItemStack held = player.getItemOnCursor();
        PersistentDataContainer data = player.getPersistentDataContainer();
        // While his own things are put away it is none of them
        if (held.isEmpty() || PutAway.isOn(player) || WINDOWS.stream().anyMatch(data::has)) {
            player.saveData();
            return;
        }
        WaitingItems items = new WaitingItems(player, () -> {});
        List<GroupItems> before = items.kept();
        items.keep(items.group(), List.of(held.clone()));
        try {
            player.saveData();
        } finally {
            items.setKept(before);
        }
    }

    /** The worlds that share the inventory the player has now: items must not get into another one. */
    public String group() {
        return inventoryGroup(this.player);
    }

    static String inventoryGroup(Player player) {
        return player.getPersistentDataContainer()
                .getOrDefault(INVENTORY_GROUP, PersistentDataType.STRING, GroupItems.NO_GROUP);
    }

    private PersistentDataContainer data() {
        return this.player.getPersistentDataContainer();
    }

    /** These are waiting for the player from now on, until {@link #handBack}. */
    public void keep(String group, List<ItemStack> items) {
        if (items.isEmpty()) return;
        List<GroupItems> kept = new ArrayList<>(kept());
        kept.add(new GroupItems(group, List.copyOf(items)));
        setKept(kept);
    }

    /**
     * Puts what is waiting into the inventory it belongs to, as far as there is room. Of the dead the inventory is gone, so
     * they get it later, and so does whoever has {@link PutAway} his own things.
     *
     * @return how many items there was no room for; those of other worlds do not count
     */
    public int handBack() {
        List<GroupItems> kept = kept();
        if (kept.isEmpty() || PutAway.isOn(this.player)) return 0;
        String here = group();
        // While changing the world, isDead() is true for the living as well
        boolean isDead = this.player.getHealth() <= 0;
        List<GroupItems> left = new ArrayList<>();
        int waiting = 0;
        for (GroupItems items : kept) {
            if (!items.fits(here)) {
                left.add(items);
                continue;
            }
            List<ItemStack> rest = isDead ? items.items() : addTo(this.player, items.items());
            if (rest.isEmpty()) continue;
            left.add(new GroupItems(items.group(), rest));
            waiting += rest.stream().mapToInt(ItemStack::getAmount).sum();
        }
        setKept(left);
        if (!left.isEmpty()) this.onWaiting.run();
        return waiting;
    }

    /**
     * For his own inventory: while that is {@link PutAway} they are waiting for him.
     *
     * @return what there is no room for
     */
    public static List<ItemStack> addTo(Player player, List<ItemStack> items) {
        if (items.isEmpty()) return List.of();
        if (PutAway.isOn(player)) {
            WaitingItems waiting = new WaitingItems(player, () -> {});
            waiting.keep(waiting.group(), items.stream().map(ItemStack::clone).toList());
            return List.of();
        }
        return List.copyOf(player.getInventory()
                .addItem(items.stream().map(ItemStack::clone).toArray(ItemStack[]::new))
                .values());
    }

    private List<GroupItems> kept() {
        List<PersistentDataContainer> kept = data().get(KEPT, PersistentDataType.LIST.dataContainers());
        if (kept == null) return List.of();
        List<GroupItems> all = new ArrayList<>();
        for (PersistentDataContainer saved : kept) {
            GroupItems items = GroupItems.of(saved);
            if (items == null)
                throw new IllegalStateException("Unknown items are waiting for " + this.player.getName());
            all.add(items);
        }
        return all;
    }

    private void setKept(List<GroupItems> kept) {
        if (kept.isEmpty()) {
            data().remove(KEPT);
            return;
        }
        List<PersistentDataContainer> saved =
                kept.stream().map(items -> items.saved(data())).toList();
        data().set(KEPT, PersistentDataType.LIST.dataContainers(), saved);
    }
}
