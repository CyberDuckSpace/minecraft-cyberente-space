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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.CyberEnteSpace;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Logger;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * A vehicle placed right before a crash: its root never reached the disk. After the start it is there again, if the item
 * left the player file. What it calls is not public in the plugin: so by its name.
 */
final class BackupChecks {

    private static final NamespacedKey ROOT = new NamespacedKey("cyberente", "vehicle_backup");
    private static final NamespacedKey PLACED = new NamespacedKey("cyberente", "vehicle_backups");

    private final SpaceServerTest server;
    private final Location place;

    BackupChecks(SpaceServerTest server) {
        this.server = server;
        this.place = new Location(server.getServer().getWorlds().getFirst(), 104.5, 230, 8.5, 30, 0);
    }

    void run() {
        this.server.check("a vehicle placed right before a crash is there again", this::comesBack);
    }

    private void comesBack() throws Exception {
        eventually(() -> SpaceServerTest.extraItems().create("vehicle").isPresent(), "cars are off");
        Object backups = field(field(JavaPlugin.getPlugin(CyberEnteSpace.class), "vehicles"), "backups");
        this.server.onServer(() -> {
            this.place.getWorld().setChunkForceLoaded(this.place.getBlockX() >> 4, this.place.getBlockZ() >> 4, true);
            return true;
        });
        Survivor player = this.server.at(this.place, () -> new Survivor(this.place));
        // Placed, as a player does: the item is used up
        this.server.at(this.place, () -> {
            Block floor = this.place.getBlock().getRelative(BlockFace.DOWN);
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) floor.getRelative(x, 0, z).setType(Material.STONE);
            }
            return FlagChecks.rightClick(player.proxy, player.hand[0], floor, BlockFace.UP);
        });
        eventually(() -> this.server.at(this.place, () -> roots().size() == 1), "not placed");
        String id = this.server.at(
                this.place,
                () -> roots().getFirst().getPersistentDataContainer().get(ROOT, PersistentDataType.STRING));
        isTrue(id != null, "the root has no backup");
        isTrue(player.hand[0].isEmpty(), "the item is still there");
        isTrue(marks(player.data).equals(List.of(id)), "not in the player file: " + marks(player.data));

        // The crash: the root is gone without a word, and the plugin starts anew
        this.server.at(this.place, () -> {
            roots().forEach(Marker::remove);
            return true;
        });
        restart(backups, owner -> player.data);
        eventually(() -> this.server.at(this.place, () -> roots().size() == 1), "it did not come back");
        Marker back = this.server.at(this.place, () -> roots().getFirst());
        isTrue(
                this.server.at(
                        this.place,
                        () -> back.getPersistentDataContainer().getKeys().stream()
                                .filter(key -> key.getKey().endsWith("_owner"))
                                .anyMatch(key -> player.proxy
                                        .getUniqueId()
                                        .toString()
                                        .equals(back.getPersistentDataContainer()
                                                .get(key, PersistentDataType.STRING)))),
                "it is not the player's");

        // Again, but the item is still in the player file: nothing comes back, and the backup is gone
        this.server.at(this.place, () -> {
            roots().forEach(Marker::remove);
            return true;
        });
        player.data.remove(PLACED);
        restart(backups, owner -> player.data);
        eventually(() -> !backupIds(backups).contains(id), "the backup is still there");
        isTrue(this.server.at(this.place, () -> roots().isEmpty()), "it came back twice");
        this.server.at(this.place, () -> {
            player.standIn.remove();
            return true;
        });
    }

    private List<Marker> roots() {
        return this.place.getWorld().getNearbyEntitiesByType(Marker.class, this.place, 6).stream()
                .filter(marker -> marker.getPersistentDataContainer().getKeys().stream()
                        .anyMatch(key -> key.getKey().endsWith("_owner")))
                .toList();
    }

    private static List<String> marks(PersistentDataContainerView data) {
        List<String> marks = data.get(PLACED, PersistentDataType.LIST.strings());
        return marks == null ? List.of() : marks;
    }

    /** A new instance reads the backups of the database, as after a start. */
    private void restart(Object running, Function<UUID, PersistentDataContainerView> files) throws Exception {
        Constructor<?> constructor = running.getClass().getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        Object fresh = constructor.newInstance(
                Logger.getLogger("BackupChecks"), field(running, "scheduler"), field(running, "database"), files);
        for (Object fleet : (List<?>) field(running, "fleets")) call(fresh, "add", fleet);
        call(fresh, "start");
    }

    private List<String> backupIds(Object backups) throws Exception {
        @SuppressWarnings("unchecked")
        CompletableFuture<List<?>> all = (CompletableFuture<List<?>>) call(field(backups, "database"), "all");
        List<String> ids = new ArrayList<>();
        for (Object backup : await(all)) ids.add(call(backup, "id").toString());
        return ids;
    }

    // region Not public
    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static @Nullable Object call(Object target, String name, Object... values) throws Exception {
        Method method = Arrays.stream(target.getClass().getDeclaredMethods())
                .filter(found -> found.getName().equals(name) && found.getParameterCount() == values.length)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no method " + name));
        method.setAccessible(true);
        return method.invoke(target, values);
    }
    // endregion

    /**
     * Somebody in survival mode with an item and a file: the file is his data container. The scheduler of a marker
     * nearby stands in for his own.
     */
    private static final class Survivor {

        final ItemStack[] hand = {SpaceServerTest.extraItems().create("vehicle").orElseThrow()};
        final PersistentDataContainer data;
        final Player proxy;
        final Marker standIn;

        Survivor(Location place) {
            this.data = this.hand[0]
                    .getItemMeta()
                    .getPersistentDataContainer()
                    .getAdapterContext()
                    .newPersistentDataContainer();
            this.standIn = place.getWorld().spawn(place.clone().add(0, 3, 0), Marker.class);
            Marker standIn = this.standIn;
            UUID id = UUID.randomUUID();
            PlayerInventory inventory = (PlayerInventory) Proxy.newProxyInstance(
                    BackupChecks.class.getClassLoader(),
                    new Class<?>[] {PlayerInventory.class},
                    (proxy, method, args) -> method.getName().equals("getItem") && args[0] instanceof EquipmentSlot
                            ? this.hand[0]
                            : nothing(method));
            this.proxy = (Player) Proxy.newProxyInstance(
                    BackupChecks.class.getClassLoader(),
                    new Class<?>[] {Player.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getUniqueId" -> id;
                        case "getName", "toString" -> "Survivor";
                        case "hashCode" -> id.hashCode();
                        case "equals" -> args[0] == proxy;
                        case "getGameMode" -> GameMode.SURVIVAL;
                        case "hasPermission", "isOnline" -> true;
                        case "getWorld" -> place.getWorld();
                        case "getLocation" -> place.clone();
                        case "getYaw" -> place.getYaw();
                        case "getInventory" -> inventory;
                        case "getPersistentDataContainer" -> this.data;
                        case "getItemOnCursor" -> ItemStack.empty();
                        case "getScheduler" -> standIn.getScheduler();
                        default -> nothing(method);
                    });
        }

        private static @Nullable Object nothing(Method method) {
            Class<?> type = method.getReturnType();
            if (type == boolean.class) return false;
            if (type == float.class) return 0f;
            if (type == double.class) return 0d;
            if (type == long.class) return 0L;
            return type.isPrimitive() && type != void.class ? 0 : null;
        }
    }
}
