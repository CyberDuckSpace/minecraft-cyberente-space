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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * The own things of a player while he has others, those of {@code /build} or of a round with empty hands: inventory with armor and
 * offhand, level, experience and game mode. They are saved on the player, next to the inventory, so a save of the game always
 * has both or neither and a crash loses and doubles nothing.
 *
 * <p>They belong to the group of worlds his inventory is from. In another group they wait until he is back. On the player's
 * thread.
 */
public final class PutAway {

    /** The hotbar of who builds a camera flight with CyberEnte lies there: one after the other. */
    private static final NamespacedKey CAMERA = new NamespacedKey("cyberente", "camera_put_away");

    private static final NamespacedKey THINGS = SpaceKeys.of("put_away");

    /** What for; only whoever has put them away gives them back. */
    public enum Reason {
        BUILD,
        ROUND
    }

    /** Missing in what was put away before there were rounds. */
    private static final NamespacedKey REASON = SpaceKeys.of("reason");

    private static final NamespacedKey GROUP = SpaceKeys.of("group");
    private static final NamespacedKey ITEMS = SpaceKeys.of("items");
    private static final NamespacedKey HELD = SpaceKeys.of("held");
    private static final NamespacedKey LEVEL = SpaceKeys.of("level");
    private static final NamespacedKey PROGRESS = SpaceKeys.of("progress");
    private static final NamespacedKey EXPERIENCE = SpaceKeys.of("experience");
    private static final NamespacedKey GAME_MODE = SpaceKeys.of("game_mode");
    private static final NamespacedKey EMPTIED = SpaceKeys.of("emptied");

    /** When Core has emptied the inventories of a player for good the last time. */
    private static final NamespacedKey LAST_EMPTIED = new NamespacedKey("cyberente", "inventory_wiped");

    /** The items with money of Core: each one is real money, no matter how somebody got it. */
    private static final NamespacedKey COIN = new NamespacedKey("cyberente", "space_coin");

    private PutAway() {}

    /** Whether the player has other things in his inventory now. Only reads, so other threads may ask as well. */
    public static boolean isOn(Player player) {
        return things(player)
                .filter(things -> WaitingItems.inventoryGroup(player).equals(groupOf(things)))
                .isPresent();
    }

    /** The same, if they were put away for this. */
    public static boolean isOn(Player player, Reason reason) {
        return isOn(player)
                && things(player).filter(things -> reason == reasonOf(things)).isPresent();
    }

    private static Reason reasonOf(PersistentDataContainer things) {
        return Reason.valueOf(things.getOrDefault(REASON, PersistentDataType.STRING, Reason.BUILD.name()));
    }

    /** Whether there is something, also of other worlds. */
    public static boolean isSomewhere(Player player) {
        return things(player).isPresent();
    }

    private static Optional<PersistentDataContainer> things(Player player) {
        return Optional.ofNullable(player.getPersistentDataContainer().get(THINGS, PersistentDataType.TAG_CONTAINER));
    }

    private static @Nullable String groupOf(PersistentDataContainer things) {
        return things.get(GROUP, PersistentDataType.STRING);
    }

    /**
     * Takes everything from the player.
     *
     * @return false if it is not possible now: something is put away already and would be gone, he builds a camera flight, or Core does not know yet to
     *     which worlds his inventory belongs
     */
    public static boolean start(Player player, Reason reason) {
        if (player.getPersistentDataContainer().has(CAMERA)) return false;
        if (isSomewhere(player) || WaitingItems.inventoryGroup(player).equals(GroupItems.NO_GROUP)) return false;
        // Brings back what he holds with the mouse and what lies in the crafting grid or a window of ours
        player.closeInventory();
        PlayerInventory inventory = player.getInventory();
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer things = data.getAdapterContext().newPersistentDataContainer();
        things.set(REASON, PersistentDataType.STRING, reason.name());
        things.set(GROUP, PersistentDataType.STRING, WaitingItems.inventoryGroup(player));
        things.set(ITEMS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(inventory.getContents()));
        things.set(HELD, PersistentDataType.INTEGER, inventory.getHeldItemSlot());
        things.set(LEVEL, PersistentDataType.INTEGER, player.getLevel());
        things.set(PROGRESS, PersistentDataType.FLOAT, player.getExp());
        things.set(EXPERIENCE, PersistentDataType.INTEGER, player.getTotalExperience());
        things.set(GAME_MODE, PersistentDataType.STRING, player.getGameMode().name());
        things.set(EMPTIED, PersistentDataType.LONG, lastEmptied(data));
        // Last: nothing above may fail once the inventory is empty
        data.set(THINGS, PersistentDataType.TAG_CONTAINER, things);
        fill(player, new ItemStack[0], 0, 0, 0);
        return true;
    }

    private static long lastEmptied(PersistentDataContainer data) {
        return data.getOrDefault(LAST_EMPTIED, PersistentDataType.LONG, 0L);
    }

    /**
     * Gives everything back as it was. What he has in the inventory now is gone, except for money.
     *
     * @return false if nothing is put away for this, or only in other worlds
     */
    public static boolean end(Player player, Reason reason) {
        PersistentDataContainer things = things(player).orElse(null);
        if (things == null || !isOn(player, reason)) return false;
        player.closeInventory();
        PersistentDataContainer data = player.getPersistentDataContainer();
        // Before anything changes: what cannot be read must stay where it is
        byte[] saved = things.get(ITEMS, PersistentDataType.BYTE_ARRAY);
        ItemStack[] own = ItemStack.deserializeItemsFromBytes(saved);
        List<ItemStack> money = Arrays.stream(player.getInventory().getContents())
                .filter(PutAway::isMoney)
                .map(ItemStack::clone)
                .toList();
        player.setItemOnCursor(null);
        if (things.getOrDefault(EMPTIED, PersistentDataType.LONG, 0L) < lastEmptied(data)) {
            fill(player, new ItemStack[0], 0, 0, 0);
        } else {
            fill(
                    player,
                    own,
                    things.getOrDefault(LEVEL, PersistentDataType.INTEGER, 0),
                    things.getOrDefault(PROGRESS, PersistentDataType.FLOAT, 0f),
                    things.getOrDefault(EXPERIENCE, PersistentDataType.INTEGER, 0));
            player.getInventory().setHeldItemSlot(things.getOrDefault(HELD, PersistentDataType.INTEGER, 0));
        }
        data.remove(THINGS);
        player.setGameMode(
                GameMode.valueOf(things.getOrDefault(GAME_MODE, PersistentDataType.STRING, GameMode.SURVIVAL.name())));
        new WaitingItems(player, () -> {}).keep(WaitingItems.inventoryGroup(player), money);
        return true;
    }

    /** For the death of somebody who has other things: nothing of them gets into the world. */
    public static void dropNothing(PlayerDeathEvent event) {
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setKeepInventory(true);
        event.setKeepLevel(true);
    }

    private static boolean isMoney(@Nullable ItemStack item) {
        return item != null && item.getPersistentDataContainer().has(COIN);
    }

    private static void fill(Player player, ItemStack[] items, int level, float progress, int experience) {
        // Slots beyond the given ones become empty
        player.getInventory().setContents(items);
        player.setLevel(level);
        player.setExp(progress);
        player.setTotalExperience(experience);
    }
}
