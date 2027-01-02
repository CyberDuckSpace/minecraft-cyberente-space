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
package de.datenente.cyberente.space.vehicles.backup;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.Fleet;
import de.datenente.cyberente.space.vehicles.Vehicle;
import de.datenente.cyberente.space.waiting.PlayerMarks;
import de.datenente.cyberente.space.waiting.WaitingItems;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * A vehicle that was just placed is saved with its chunk, minutes later; the player file without the item can be saved
 * earlier. So that a crash in between cannot take the vehicle away:
 *
 * <ol>
 *   <li>The database gets a backup: where it stands and the item ({@link VehicleBackup}).
 *   <li>Then, in one step on the player's thread: the root with the id of the backup, the item leaves the hand, the id goes
 *       into the player file, and the file is saved.
 *   <li>The backup is removed when the root has been loaded from the disk, when the vehicle leaves its chunk, or when it
 *       is packed or broken.
 * </ol>
 *
 * When the chunk of a backup from before the start loads without its root, the vehicle comes back, if the player file
 * says that the item is gone. On the region of the chunk or of the player, as noted.
 */
public final class VehicleBackups implements Listener {

    /** On the root: the id of its backup. */
    private static final NamespacedKey ROOT = SpaceKeys.of("vehicle_backup");

    /** In the player file: the backups of vehicles placed from his items. */
    private static final NamespacedKey PLACED = SpaceKeys.of("vehicle_backups");

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final BackupDatabase database;

    /** The data of a player as it is now: of the file if he is not here. */
    private final Function<UUID, PersistentDataContainerView> playerData;

    private final List<Fleet<?>> fleets = new CopyOnWriteArrayList<>();

    /** Of the roots in the worlds that may not be on the disk yet. */
    private final Map<UUID, VehicleBackup> byRoot = new ConcurrentHashMap<>();

    /** From before the start, by their chunk: their roots have not been seen yet. */
    private final Map<ChunkKey, List<VehicleBackup>> unseen = new ConcurrentHashMap<>();

    /** Who is placing a vehicle: the next click waits. */
    private final Set<UUID> placing = ConcurrentHashMap.newKeySet();

    private record ChunkKey(String world, int x, int z) {

        static ChunkKey of(VehicleBackup backup) {
            return new ChunkKey(backup.world(), backup.chunkX(), backup.chunkZ());
        }

        static ChunkKey of(Chunk chunk) {
            return new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
        }
    }

    public VehicleBackups(
            Logger logger,
            TaskScheduler scheduler,
            BackupDatabase database,
            Function<UUID, PersistentDataContainerView> playerData) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.database = database;
        this.playerData = playerData;
    }

    /** Online the live data, else what the file says. */
    public static PersistentDataContainerView dataOf(UUID player) {
        Player online = Bukkit.getPlayer(player);
        return online != null
                ? online.getPersistentDataContainer()
                : Bukkit.getOfflinePlayer(player).getPersistentDataContainer();
    }

    public void add(Fleet<?> fleet) {
        this.fleets.add(fleet);
    }

    // region Placing
    /**
     * Places a vehicle from an item that is used up. Without a database it is placed without a backup. On the player's
     * thread.
     *
     * @param place puts the vehicle there with this mark on its root and takes the item, on the player's thread; null if it
     *     does not, then the player knows why
     */
    public void place(
            Player player,
            ItemStack item,
            Location spot,
            Function<Consumer<PersistentDataContainer>, @Nullable Marker> place) {
        UUID uuid = player.getUniqueId();
        if (!this.placing.add(uuid)) return;
        VehicleBackup backup = VehicleBackup.of(UUID.randomUUID(), uuid, spot, item.serializeAsBytes());
        this.database.add(backup).whenComplete((done, error) -> {
            Runnable gone = () -> {
                this.placing.remove(uuid);
                if (error == null) this.database.remove(backup.id());
            };
            if (this.scheduler.runOn(player, () -> placed(player, backup, error, place), gone) == null) gone.run();
        });
    }

    private void placed(
            Player player,
            VehicleBackup backup,
            @Nullable Throwable error,
            Function<Consumer<PersistentDataContainer>, @Nullable Marker> place) {
        this.placing.remove(player.getUniqueId());
        if (error != null) {
            this.logger.warning("A vehicle of " + player.getName() + " has no backup: " + error.getMessage());
            place.apply(root -> {});
            return;
        }
        Marker root = place.apply(
                data -> data.set(ROOT, PersistentDataType.STRING, backup.id().toString()));
        if (root == null) {
            this.database.remove(backup.id());
            return;
        }
        marks(player.getPersistentDataContainer()).add(backup.id().toString());
        // The item is gone and the mark is there in the same save: a crash keeps both or neither
        WaitingItems.save(player);
        this.byRoot.put(root.getUniqueId(), backup);
    }

    private static PlayerMarks marks(PersistentDataContainer data) {
        return new PlayerMarks(data, PLACED);
    }
    // endregion

    // region Not needed any more
    /** Every tick of a vehicle: once it leaves its chunk, it is saved elsewhere. On its region. */
    public void tick(Vehicle vehicle) {
        Marker root = vehicle.root();
        VehicleBackup backup = this.byRoot.get(root.getUniqueId());
        if (backup != null && !backup.isIn(root.getLocation())) drop(root, backup);
    }

    /**
     * The vehicle became an item of this player. If it is his own, the mark leaves his file in the same save as the item
     * comes in: a crash keeps the vehicle or the item. On the region of the vehicle and the player.
     */
    public void packed(Player player, Marker root) {
        VehicleBackup backup = this.byRoot.get(root.getUniqueId());
        if (backup == null) return;
        if (backup.owner().equals(player.getUniqueId())) {
            marks(player.getPersistentDataContainer()).remove(backup.id().toString());
            WaitingItems.save(player);
        }
        drop(root, backup);
    }

    /** It lies there as an item, or is gone otherwise. On its region. */
    public void broken(Marker root) {
        VehicleBackup backup = this.byRoot.get(root.getUniqueId());
        if (backup != null) drop(root, backup);
    }

    private void drop(Marker root, VehicleBackup backup) {
        this.byRoot.remove(root.getUniqueId(), backup);
        root.getPersistentDataContainer().remove(ROOT);
        forget(backup);
    }

    private void forget(VehicleBackup backup) {
        this.database.remove(backup.id()).thenRun(() -> {
            Player owner = Bukkit.getPlayer(backup.owner());
            if (owner == null) return;
            this.scheduler.runOn(
                    owner,
                    () -> marks(owner.getPersistentDataContainer())
                            .remove(backup.id().toString()),
                    null);
        });
    }

    /** Marks whose backups are gone stay after a crash: they go when the player comes. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        List<String> marks = marks(player.getPersistentDataContainer()).all();
        if (marks.isEmpty()) return;
        this.database
                .existing(marks)
                .thenAccept(existing -> this.scheduler.runOn(
                        player, () -> marks(player.getPersistentDataContainer()).keepOnly(existing), null));
    }
    // endregion

    // region After a crash
    /** Looks for the roots of the backups from before. After the worlds are loaded. */
    public void start() {
        this.database.all().whenComplete((backups, error) -> {
            if (error != null) {
                this.logger.warning("The backups of the vehicles are read at the next start: " + error.getMessage());
                return;
            }
            backups.forEach(this::keepUnseen);
            for (VehicleBackup backup : backups) {
                World world = Bukkit.getWorld(backup.world());
                if (world == null) continue;
                Location place = backup.place(world);
                this.scheduler.runAt(place, () -> {
                    if (!world.isChunkLoaded(backup.chunkX(), backup.chunkZ())) return;
                    Chunk chunk = world.getChunkAt(backup.chunkX(), backup.chunkZ());
                    if (!chunk.isEntitiesLoaded() || !this.unseen.containsKey(ChunkKey.of(chunk))) return;
                    // Loaded before the backups were read; those placed since then are not from the disk
                    check(
                            chunk,
                            Arrays.stream(chunk.getEntities())
                                    .filter(entity -> !this.byRoot.containsKey(entity.getUniqueId()))
                                    .toList());
                });
            }
        });
    }

    private void keepUnseen(VehicleBackup backup) {
        this.unseen.merge(
                ChunkKey.of(backup),
                List.of(backup),
                (before, more) -> Stream.concat(before.stream(), more.stream()).toList());
    }

    /** Whatever comes from the disk with a mark was saved. On the region of the chunk. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        check(event.getChunk(), event.getEntities());
    }

    /** @param saved what has come from the disk */
    private void check(Chunk chunk, List<Entity> saved) {
        List<VehicleBackup> waiting = this.unseen.remove(ChunkKey.of(chunk));
        Set<String> found = new HashSet<>();
        for (Entity entity : saved) {
            String id = entity instanceof Marker
                    ? entity.getPersistentDataContainer().get(ROOT, PersistentDataType.STRING)
                    : null;
            if (id == null) continue;
            found.add(id);
            entity.getPersistentDataContainer().remove(ROOT);
            VehicleBackup backup = this.byRoot.remove(entity.getUniqueId());
            if (backup != null) forget(backup);
            // Else from before the start: below, or a mark that was not removed in time
            else if (waiting == null
                    || waiting.stream().noneMatch(old -> old.id().toString().equals(id))) {
                this.database.remove(UUID.fromString(id));
            }
        }
        if (waiting == null) return;
        for (VehicleBackup backup : waiting) {
            if (found.contains(backup.id().toString())) forget(backup);
            else bringBack(chunk.getWorld(), backup);
        }
    }

    /** The root is not on the disk. Only if the item left the player file, else the player still has it. */
    private void bringBack(World world, VehicleBackup backup) {
        if (!PlayerMarks.read(this.playerData.apply(backup.owner()), PLACED)
                .contains(backup.id().toString())) {
            forget(backup);
            return;
        }
        Location place = backup.place(world);
        ItemStack item = ItemStack.deserializeBytes(backup.item());
        Consumer<PersistentDataContainer> mark =
                data -> data.set(ROOT, PersistentDataType.STRING, backup.id().toString());
        Optional<Marker> root = this.fleets.stream()
                .map(fleet -> fleet.restore(place, item, backup.owner(), mark))
                .flatMap(Optional::stream)
                .findFirst();
        if (root.isEmpty()) {
            // Switched off: next time
            keepUnseen(backup);
            return;
        }
        this.byRoot.put(root.get().getUniqueId(), backup);
        this.logger.info("A vehicle placed right before a crash is back in " + backup.world() + " at "
                + Math.round(backup.x()) + " " + Math.round(backup.y()) + " " + Math.round(backup.z()));
    }
    // endregion

    public void close() {
        this.database.close();
    }
}
