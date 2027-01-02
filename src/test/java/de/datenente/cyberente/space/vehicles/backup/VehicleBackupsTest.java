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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.vehicles.Fleet;
import de.datenente.cyberente.space.vehicles.Vehicle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** A vehicle placed right before a crash is still there afterwards, or its item is: never both, never neither. */
class VehicleBackupsTest {

    private static final UUID OWNER = new UUID(5, 6);
    private static final NamespacedKey PLACED = SpaceKeys.of("vehicle_backups");
    private static final NamespacedKey ROOT = SpaceKeys.of("vehicle_backup");

    private final TaskScheduler scheduler = mock();
    private final BackupDatabase database = mock();
    private final Fleet<?> fleet = mock();
    private final Player player = mock();
    private final World world = mock();
    private final Chunk chunk = mock();
    private final MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
    private final MockedStatic<ItemStack> items = mockStatic(ItemStack.class);

    private final Map<NamespacedKey, Object> playerData = new HashMap<>();
    private Map<NamespacedKey, Object> playerFile = Map.of();
    private final VehicleBackups backups;

    /** False while the player is gone. */
    private final AtomicBoolean online = new AtomicBoolean(true);

    private final List<VehicleBackup> saved = new ArrayList<>();
    private final List<UUID> removed = new ArrayList<>();

    VehicleBackupsTest() {
        this.backups = new VehicleBackups(
                Logger.getAnonymousLogger(), this.scheduler, this.database, owner -> container(this.playerFile));
        this.backups.add(this.fleet);
    }

    @BeforeEach
    void prepare() {
        when(this.player.getUniqueId()).thenReturn(OWNER);
        when(this.player.getName()).thenReturn("Tester");
        PersistentDataContainer live = container(this.playerData);
        when(this.player.getPersistentDataContainer()).thenReturn(live);
        ItemStack cursor = mock();
        when(cursor.isEmpty()).thenReturn(true);
        when(this.player.getItemOnCursor()).thenReturn(cursor);
        doAnswer(call -> this.playerFile = Map.copyOf(this.playerData))
                .when(this.player)
                .saveData();
        when(this.scheduler.runOn(any(), any(Runnable.class), any())).thenAnswer(call -> {
            if (!this.online.get()) return null;
            call.getArgument(1, Runnable.class).run();
            return mock(TaskHandle.class);
        });
        when(this.database.add(any())).thenAnswer(call -> {
            this.saved.add(call.getArgument(0));
            return CompletableFuture.completedFuture(null);
        });
        when(this.database.remove(any())).thenAnswer(call -> {
            this.removed.add(call.getArgument(0));
            return CompletableFuture.completedFuture(null);
        });
        when(this.world.getName()).thenReturn("moon");
        when(this.chunk.getWorld()).thenReturn(this.world);
        this.items.when(() -> ItemStack.deserializeBytes(any())).thenReturn(mock(ItemStack.class));
    }

    @AfterEach
    void close() {
        this.bukkit.close();
        this.items.close();
    }

    @SuppressWarnings("unchecked")
    private static PersistentDataContainer container(Map<NamespacedKey, Object> data) {
        PersistentDataContainer container = mock();
        when(container.get(any(), any())).thenAnswer(call -> data.get(call.<NamespacedKey>getArgument(0)));
        when(container.has(any())).thenAnswer(call -> data.containsKey(call.<NamespacedKey>getArgument(0)));
        doAnswer(call -> data.put(call.getArgument(0), call.getArgument(2)))
                .when(container)
                .set(any(), any(), any());
        doAnswer(call -> data.remove(call.<NamespacedKey>getArgument(0)))
                .when(container)
                .remove(any());
        return container;
    }

    private Location place(double x) {
        return new Location(this.world, x, 64, 8);
    }

    private Marker root(Location place) {
        Marker root = mock();
        PersistentDataContainer data = container(new HashMap<>());
        when(root.getPersistentDataContainer()).thenReturn(data);
        when(root.getUniqueId()).thenReturn(UUID.randomUUID());
        when(root.getLocation()).thenReturn(place);
        return root;
    }

    /** Places at x = 8 and gives the root, as the fleet would. */
    private @Nullable Marker placesOne(boolean isPlaced) {
        Marker[] placed = new Marker[1];
        this.backups.place(this.player, mock(), place(8), mark -> {
            if (!isPlaced) return null;
            placed[0] = root(place(8));
            mark.accept(placed[0].getPersistentDataContainer());
            this.playerData.put(SpaceKeys.of("hand"), "empty");
            return placed[0];
        });
        return placed[0];
    }

    private List<?> marks(Map<NamespacedKey, Object> data) {
        Object marks = data.get(PLACED);
        return marks == null ? List.of() : (List<?>) marks;
    }

    @Test
    void theItemAndTheMarkLeaveTheFileTogether() {
        Marker root = placesOne(true);
        assertEquals(1, this.saved.size());
        String id = this.saved.getFirst().id().toString();
        assertEquals(id, root.getPersistentDataContainer().get(ROOT, null));
        assertEquals("empty", this.playerFile.get(SpaceKeys.of("hand")));
        assertEquals(List.of(id), marks(this.playerFile));
        assertTrue(this.removed.isEmpty());
    }

    @Test
    void noBackupIsLeftWhenNothingWasPlaced() {
        placesOne(false);
        assertEquals(List.of(this.saved.getFirst().id()), this.removed);
        assertTrue(marks(this.playerData).isEmpty());

        this.online.set(false);
        placesOne(true);
        assertEquals(2, this.removed.size());
    }

    @Test
    void withoutADatabaseItIsPlacedAnyway() {
        when(this.database.add(any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        assertTrue(placesOne(true) != null);
        assertTrue(marks(this.playerData).isEmpty());
    }

    @Test
    void leavingTheChunkEndsTheBackup() {
        Marker root = placesOne(true);
        Vehicle vehicle = mock();
        when(vehicle.root()).thenReturn(root);
        this.backups.tick(vehicle);
        assertTrue(this.removed.isEmpty());
        when(root.getLocation()).thenReturn(place(40));
        this.backups.tick(vehicle);
        assertEquals(List.of(this.saved.getFirst().id()), this.removed);
    }

    @Test
    void packedByTheOwnerTheMarkGoesWithTheSameSave() {
        Marker root = placesOne(true);
        this.backups.packed(this.player, root);
        assertTrue(marks(this.playerFile).isEmpty());
        assertEquals(List.of(this.saved.getFirst().id()), this.removed);
    }

    /** As after a restart: the backups of the database, and the chunk loads. */
    private void restartsAndLoads(VehicleBackup backup, List<Entity> entities) {
        when(this.database.all()).thenReturn(CompletableFuture.completedFuture(List.of(backup)));
        this.backups.start();
        when(this.chunk.getX()).thenReturn(0);
        when(this.chunk.getZ()).thenReturn(0);
        this.backups.onEntitiesLoad(new EntitiesLoadEvent(this.chunk, entities));
    }

    private VehicleBackup backup() {
        return VehicleBackup.of(UUID.randomUUID(), OWNER, place(8), new byte[] {1});
    }

    @Test
    void aVehicleWhoseRootWasNotSavedComesBack() {
        VehicleBackup backup = backup();
        this.playerFile = Map.of(PLACED, List.of(backup.id().toString()));
        Marker restored = root(place(8));
        when(this.fleet.restore(any(), any(), any(), any())).thenReturn(Optional.of(restored));
        restartsAndLoads(backup, List.of());
        verify(this.fleet).restore(any(), any(), any(), any());
        assertTrue(this.removed.isEmpty());
    }

    @Test
    void ifTheItemIsStillInTheFileNothingComesBack() {
        VehicleBackup backup = backup();
        restartsAndLoads(backup, List.of());
        verify(this.fleet, never()).restore(any(), any(), any(), any());
        assertEquals(List.of(backup.id()), this.removed);
    }

    @Test
    void aSavedRootEndsItsBackup() {
        VehicleBackup backup = backup();
        this.playerFile = Map.of(PLACED, List.of(backup.id().toString()));
        Marker root = root(place(8));
        root.getPersistentDataContainer().set(ROOT, null, backup.id().toString());
        restartsAndLoads(backup, List.of(root));
        verify(this.fleet, never()).restore(any(), any(), any(), any());
        assertEquals(List.of(backup.id()), this.removed);
        assertFalse(root.getPersistentDataContainer().has(ROOT));
    }
}
