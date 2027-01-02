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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.bases.BaseAdmin;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.PlacedThings;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.PackPictures;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the storage of the stations together. */
public final class StorageModule {

    private final PluginDatabase connection;
    private final StorageDatabase database;
    private final StorageDesk desk;
    private final StorageChests chests;
    private final String server;
    private final Deliveries deliveries;
    private final CrateStorage crates;
    private final ChestAdmin chestAdmin;
    private final List<AdminItem> adminItems;
    private final RewardStorage rewards;

    /**
     * Opens the database, blocks until connected or failed.
     *
     * @param enderChests where a station from before can have its ender chest
     * @param things what admins have added to bases
     * @param others entities of parts that move items into the storage or out of it: with {@link #connection} they do it in
     *     one transaction
     */
    public StorageModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            StationBases bases,
            StorageConfig config,
            Function<World, List<Block>> enderChests,
            PlacedThings things,
            List<Class<?>> others,
            PackPictures pictures) {
        Logger logger = plugin.getLogger();
        BooleanSupplier enabled = features.when(Feature.STORAGE);
        this.server = core.getCoreConfig().getServerId();
        String scope = core.getCoreConfig().getDataScopes().key(DataKind.SPACE);
        this.deliveries = new Deliveries(scope);
        this.crates = new CrateStorage(scope, this.deliveries);
        this.connection = core.getDatabases()
                .openFor(
                        plugin,
                        Stream.concat(Stream.of(StorageDatabase.ENTITIES), others.stream())
                                .toArray(Class<?>[]::new));
        this.database = new StorageDatabase(this.connection, this.server, scope, this.deliveries);
        this.rewards = new RewardStorage(bases, this.deliveries, this.database, enabled);
        this.desk = new StorageDesk(logger, scheduler, messages, this.database, enabled);
        Windows windows = new Windows(scheduler, messages, SpaceMenus.trade(core, messages));
        StorageTill till = new StorageTill(
                logger,
                scheduler,
                messages,
                this.database,
                config.own(),
                SpaceMode.of(core)::money,
                CreativeFree.of(features));
        StorageMenu menu =
                new StorageMenu(scheduler, messages, windows, this.database, bases, till, this.desk, pictures);
        listen(plugin, new StorageListener(messages, new ChestClicks(messages, bases), menu, this.desk, enabled));
        // Also while it is off: they stay what they are
        this.chests = new StorageChests(bases);
        new BuiltChests(scheduler, bases, this.chests, enderChests).start();
        listen(plugin, new ChestGuard(bases, this.chests));
        this.chestAdmin = new ChestAdmin(messages, bases, this.chests);
        this.adminItems = List.of(
                new StorageChestItem(enabled, this.chestAdmin),
                new StationChestItem(features.when(Feature.STATION_CHEST), this.chestAdmin, things));
        // Also while it is off: something may be left from before
        StorageRecovery recovery = new StorageRecovery(scheduler, this.database, this.desk);
        listen(plugin, recovery);
        recovery.start();
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** For other parts that have items for a player. */
    public StorageService service() {
        return this.database;
    }

    /** For what players have earned outside. */
    public RewardStorage rewards() {
        return this.rewards;
    }

    /** Whether a chest opens the own storage, while the storage is on. On the region of the block. */
    public boolean opensStorage(Block block) {
        return this.chests.isAssigned(block);
    }

    /** Says which chests open the storage. */
    public BaseAdmin chestAdmin() {
        return this.chestAdmin;
    }

    /** Places such chests. */
    public List<AdminItem> adminItems() {
        return this.adminItems;
    }

    /** With the entities of the storage and the others. */
    public PluginDatabase connection() {
        return this.connection;
    }

    /** Items for the storage within a transaction of another part, see {@link Deliveries}. */
    public Deliveries deliveries() {
        return this.deliveries;
    }

    /** The loading crates and boxes in the storage, see {@link CrateStorage}. */
    public CrateStorage crates() {
        return this.crates;
    }

    /** The id of this server in the database, from Core: it marks the locks and what this server cares for. */
    public String server() {
        return this.server;
    }

    /**
     * Shows a player what is in their loading crate, see {@link CrateStorage}. Only while the storage is switched on. On the
     * player's thread.
     *
     * @param place of the crate; whoever goes away from it cannot reach into it any more
     */
    public void openCrate(Player owner, UUID crate, Component title, Location place) {
        this.desk.open(owner, StorageVisit.chest(CrateStorage.compartment(owner.getUniqueId(), crate), title, place));
    }

    /**
     * Shows a player what is in a cargo box, see {@link CrateStorage}. One at a time looks into it. On the player's thread.
     *
     * @param reach whether the player can still use it; asked every tick
     * @param accepts what may be put in
     * @param buttons in a row of their own
     */
    public void openBox(
            Player player,
            UUID owner,
            UUID crate,
            Component title,
            Predicate<Player> reach,
            Predicate<ItemStack> accepts,
            List<StorageButton> buttons) {
        this.desk.open(
                player,
                new StorageVisit(
                        CrateStorage.compartment(owner, crate), title, player.getLocation(), reach, accepts, buttons));
    }

    /** After the scheduler: closes what is open and lets the work finish. */
    public void close() {
        this.desk.shutdown();
        this.connection.close();
    }
}
