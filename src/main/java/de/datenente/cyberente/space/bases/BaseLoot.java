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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.money.CoinItems;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.TileState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;
import org.bukkit.loot.Lootable;
import org.bukkit.persistence.PersistentDataType;

/**
 * What lies in the chests of small bases: a loot table of the datapack, filled in when somebody opens the chest for the first
 * time. One chest of a broken base also has a Space Coin. A loot table cannot make one, so it is added at that moment: money
 * only comes into being when somebody finds it.
 */
final class BaseLoot implements Listener {

    private static final NamespacedKey COINS = SpaceKeys.of("loot_coins");
    private static final Map<BaseKind, NamespacedKey> TABLES = new EnumMap<>(Map.of(
            BaseKind.SIDE, SpaceKeys.of("chests/side_base"), BaseKind.BROKEN, SpaceKeys.of("chests/broken_base")));

    /** For the list of all coins. */
    private static final String REASON = "loot broken_base";

    static final int MIN_COINS = 30;
    static final int MAX_COINS = 120;
    private static final int STEP = 10;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Supplier<Optional<CoinItems>> coins;

    /** @param coins empty while coins are switched off */
    BaseLoot(Logger logger, TaskScheduler scheduler, Supplier<Optional<CoinItems>> coins) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.coins = coins;
    }

    /** Round numbers from {@link #MIN_COINS} to {@link #MAX_COINS}. */
    static int amount(long seed) {
        return new SplittableRandom(seed).nextInt(MIN_COINS / STEP, MAX_COINS / STEP + 1) * STEP;
    }

    /** On the region of the block. */
    void put(Block block, BaseKind kind, long seed, boolean hasCoins) {
        BlockState state = block.getState();
        if (!(state instanceof TileState tile) || !(state instanceof Lootable lootable)) return;
        LootTable table = Bukkit.getLootTable(TABLES.get(kind));
        if (table == null) {
            this.logger.warning("There is no loot table " + TABLES.get(kind) + ": a chest stays empty");
        } else {
            lootable.setLootTable(table, seed);
        }
        if (hasCoins) tile.getPersistentDataContainer().set(COINS, PersistentDataType.INTEGER, amount(seed));
        state.update();
    }

    /** Opened, broken or emptied by a hopper: always only once. On the region of the chest. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLoot(LootGenerateEvent event) {
        InventoryHolder holder = event.getInventoryHolder();
        if (!(holder instanceof TileState chest)) return;
        Integer amount = chest.getPersistentDataContainer().get(COINS, PersistentDataType.INTEGER);
        if (amount == null) return;
        Location place = chest.getLocation();
        this.coins
                .get()
                .ifPresent(items -> items.issue(amount, REASON, key(place))
                        .thenAccept(coin -> coin.ifPresent(item -> this.scheduler.runAt(place, () -> add(place, item))))
                        .exceptionally(error -> {
                            this.logger.log(Level.WARNING, "A chest of a broken base gave no Space Coin", error);
                            return null;
                        }));
    }

    /** One for each chest, whatever happens to it. */
    private static String key(Location place) {
        return "space:loot:" + place.getWorld().getUID() + ":" + place.getBlockX() + ":" + place.getBlockY() + ":"
                + place.getBlockZ();
    }

    /** Beside it if the chest is full or gone. */
    private static void add(Location place, ItemStack coin) {
        if (place.getBlock().getState(false) instanceof Container chest
                && chest.getInventory().addItem(coin).isEmpty()) return;
        place.getWorld().dropItemNaturally(place.toCenterLocation(), coin);
    }
}
