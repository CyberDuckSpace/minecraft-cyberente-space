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

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.CyberEnteSpace;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

/** The mode of {@code /build}: above all, whoever uses it gets his own things back exactly once, however it ends. */
final class BuildModeChecks {

    private static final String NAME = "Builder";
    private static final String BUILD = "cyberente.build";
    private static final String BASES = "cyberente.bases.admin";
    private static final NamespacedKey ADMIN_ITEM = new NamespacedKey("cyberente", "admin_item");
    private static final NamespacedKey PUT_AWAY = new NamespacedKey("cyberente", "put_away");

    private static final String GROUP = "build_test";
    private static final int LEVEL = 7;
    private static final float PROGRESS = 0.5f;
    private static final int HELD = 3;

    private final SpaceServerTest server;
    private final World lobby;
    private final World moon;

    BuildModeChecks(SpaceServerTest server, World lobby, World moon) {
        this.server = server;
        this.lobby = lobby;
        this.moon = moon;
    }

    void run() {
        this.server.check(
                "/build puts the own things away and brings them back once",
                () -> with(admin -> {
                    hasKit(admin);
                    runs(admin, "build");
                    hasOwn(admin);
                    // Not a second time
                    admin.quit();
                    admin.join();
                    hasOwn(admin);
                }));
        this.server.check(
                "whoever leaves with /build on has the own things in his file",
                () -> with(admin -> {
                    admin.quit();
                    admin.join();
                    hasOwn(admin);
                }));
        this.server.check(
                "a bar shows /build as long as it is on",
                () -> with(admin -> {
                    isShown(admin, true);
                    runs(admin, "build");
                    isShown(admin, false);
                    runs(admin, "build admin");
                    isShown(admin, true);
                    admin.quit();
                    admin.join();
                    isShown(admin, false);
                }));
        this.server.check(
                "/build alone has no items for admins, they can come later",
                () -> with(admin -> {
                    runs(admin, "build");
                    runs(admin, "build");
                    admin.act(() -> {
                        isTrue(isPutAway(admin.player()), "nothing is put away");
                        isTrue(stacks(admin.player().getInventory()) == 0, "there are items");
                        admin.player().getInventory().setItem(0, ItemStack.of(Material.STONE));
                        return true;
                    });
                    runs(admin, "bases admin build");
                    admin.act(() -> {
                        PlayerInventory inventory = admin.player().getInventory();
                        isTrue(inventory.getItem(0).getType() == Material.STONE, "the block is gone");
                        isTrue(isAdminItem(inventory.getItem(1)), "no items for admins");
                        return true;
                    });
                    runs(admin, "bases admin setup");
                    hasOwn(admin);
                }));
        this.server.check("after a crash the own things are back with the next join", () -> with(this::crashes));
        this.server.check("a death with /build on costs nothing and drops nothing", () -> with(this::dies));
        this.server.check("another world ends /build, with the things of each world group", () -> with(this::changes));
        this.server.check("nothing gets into the inventory of /build or out of it", () -> with(this::isClosed));
        this.server.check(
                "without the permission /build ends by itself",
                () -> with(admin -> {
                    admin.act(() -> admin.player().addAttachment(this.server, BUILD, false));
                    eventually(() -> admin.act(() -> !isPutAway(admin.player())), "it goes on");
                    hasOwn(admin);
                }));
        this.server.check("the items of /build do nothing without it and are gone", () -> with(this::isUseless));
        if (!SpaceServerTest.FOLIA) this.server.check("a stop of the server ends /build", () -> with(this::stops));
    }

    // region Own things
    private interface Visit {
        void with(TestPlayer admin) throws Exception;
    }

    /** An admin with things of his own who has just switched it on. */
    private void with(Visit visit) throws Exception {
        // One more of the items: most parts are off here
        this.server.space("enable battery");
        this.server.space("enable bases");
        try (TestPlayer admin = TestPlayer.joined(this.server, NAME)) {
            admin.teleport(floor());
            admin.act(() -> {
                Player player = admin.player();
                player.addAttachment(this.server, BUILD, true);
                player.addAttachment(this.server, BASES, true);
                player.setGameMode(GameMode.SURVIVAL);
                player.getInventory().clear();
                own(player.getInventory());
                player.setLevel(LEVEL);
                player.setExp(PROGRESS);
                return true;
            });
            runs(admin, "bases admin setup");
            visit.with(admin);
        } finally {
            this.server.space("disable bases");
            this.server.space("disable battery");
            this.server.at(floor(), () -> {
                floor().getNearbyEntitiesByType(Item.class, 8).forEach(Item::remove);
                return true;
            });
        }
    }

    /** In the middle of the lobby, where nothing else is. */
    private Location floor() {
        return this.lobby.getSpawnLocation();
    }

    private static void own(PlayerInventory inventory) {
        inventory.setItem(0, ItemStack.of(Material.DIAMOND, 5));
        inventory.setItem(30, ItemStack.of(Material.EMERALD, 64));
        inventory.setItem(EquipmentSlot.CHEST, ItemStack.of(Material.IRON_CHESTPLATE));
        inventory.setItem(EquipmentSlot.OFF_HAND, ItemStack.of(Material.SHIELD));
        inventory.setHeldItemSlot(HELD);
    }

    private static boolean isPutAway(Player player) {
        return player.getPersistentDataContainer().has(PUT_AWAY);
    }

    private static void isShown(TestPlayer admin, boolean isOn) throws Exception {
        List<String> bars = isOn ? List.of("Admin-Modus") : List.of();
        eventually(
                () -> admin.act(() -> {
                    List<String> shown = new ArrayList<>();
                    for (BossBar bar : admin.player().activeBossBars()) {
                        String name = PlainTextComponentSerializer.plainText().serialize(bar.name());
                        // There is also the one of day and night
                        if (name.contains("Admin")) shown.add(name);
                    }
                    return shown.equals(bars);
                }),
                "the bar: " + bars);
    }

    private static void hasOwn(TestPlayer admin) throws Exception {
        admin.act(() -> {
            Player player = admin.player();
            PlayerInventory inventory = player.getInventory();
            String all = Arrays.toString(inventory.getContents());
            isTrue(!isPutAway(player), "still put away");
            isTrue(ItemStack.of(Material.DIAMOND, 5).equals(inventory.getItem(0)), all);
            isTrue(ItemStack.of(Material.EMERALD, 64).equals(inventory.getItem(30)), all);
            isTrue(inventory.getItem(EquipmentSlot.CHEST).getType() == Material.IRON_CHESTPLATE, all);
            isTrue(inventory.getItem(EquipmentSlot.OFF_HAND).getType() == Material.SHIELD, all);
            isTrue(stacks(inventory) == 4, all);
            isTrue(inventory.getHeldItemSlot() == HELD, "slot " + inventory.getHeldItemSlot());
            isTrue(player.getLevel() == LEVEL, "level " + player.getLevel());
            isTrue(Math.abs(player.getExp() - PROGRESS) < 0.01, "progress " + player.getExp());
            isTrue(player.getGameMode() == GameMode.SURVIVAL, "he is in " + player.getGameMode());
            return true;
        });
    }

    private static long stacks(Inventory inventory) {
        return Arrays.stream(inventory.getContents())
                .filter(item -> item != null && !item.isEmpty())
                .count();
    }

    private static void hasKit(TestPlayer admin) throws Exception {
        admin.act(() -> {
            Player player = admin.player();
            String all = Arrays.toString(player.getInventory().getContents());
            isTrue(isPutAway(player), "nothing is put away");
            isTrue(player.getGameMode() == GameMode.CREATIVE, "he is in " + player.getGameMode());
            isTrue(stacks(player.getInventory()) > 0, "no items for admins");
            for (ItemStack item : player.getInventory().getContents()) {
                isTrue(item == null || item.isEmpty() || isAdminItem(item), all);
            }
            isTrue(player.getLevel() == 0, "level " + player.getLevel());
            return true;
        });
    }

    private static boolean isAdminItem(ItemStack item) {
        return item.getPersistentDataContainer().has(ADMIN_ITEM);
    }

    static String runs(TestPlayer admin, String command) throws Exception {
        admin.act(() -> {
            admin.forgetPackets();
            return admin.player().performCommand(command);
        });
        eventually(() -> !admin.act(admin::chat).isEmpty(), "no answer to " + command);
        return admin.act(admin::chat);
    }
    // endregion

    // region Ends
    /** The file is the one from the moment he switched it on. */
    private void crashes(TestPlayer admin) throws Exception {
        Path file = file(admin.id());
        Path copy = Files.createTempFile("build-mode", ".dat");
        Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
        admin.quit();
        Files.copy(copy, file, StandardCopyOption.REPLACE_EXISTING);
        Files.delete(copy);
        admin.join();
        hasOwn(admin);
    }

    private static Path file(UUID player) throws Exception {
        try (var files = Files.walk(Path.of("."))) {
            return files.filter(path -> path.endsWith(player + ".dat"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("no file of the player"));
        }
    }

    private void dies(TestPlayer admin) throws Exception {
        admin.die();
        isTrue(
                admin.act(() -> admin.player()
                        .getLocation()
                        .getNearbyEntitiesByType(Item.class, 8)
                        .isEmpty()),
                "something lies there");
        admin.respawn();
        eventually(() -> admin.act(() -> !isPutAway(admin.player())), "still put away");
        hasOwn(admin);
    }

    private static WorldsConfig worlds() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getWorldsConfig();
    }

    private void changes(TestPlayer admin) throws Exception {
        Location there = this.server.onServer(() -> {
            worlds().addWorldGroup(GROUP, this.moon.getName());
            return this.moon.getSpawnLocation().add(0, 5, 0);
        });
        try {
            admin.teleport(there);
            eventually(
                    () -> admin.act(() -> stacks(admin.player().getInventory()) == 0),
                    "things of one world are in the other");
            isTrue(admin.act(() -> !isPutAway(admin.player())), "it goes on in the other world");
            isTrue(
                    admin.act(() -> admin.player().getGameMode() == GameMode.SURVIVAL),
                    "the creative mode goes on in the other world");
            admin.teleport(floor());
            eventually(() -> admin.act(() -> stacks(admin.player().getInventory()) > 0), "nothing came back");
            hasOwn(admin);
        } finally {
            this.server.onServer(() -> {
                worlds().removeWorldGroup(GROUP, this.moon.getName());
                return true;
            });
        }
    }

    private void stops(TestPlayer admin) throws Exception {
        this.server.onServer(() -> {
            Object things = field(JavaPlugin.getPlugin(CyberEnteSpace.class), "buildThings");
            Method close = things.getClass().getMethod("close");
            return close.invoke(things);
        });
        hasOwn(admin);
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
    // endregion

    // region In between
    private void isClosed(TestPlayer admin) throws Exception {
        admin.act(() -> {
            Player player = admin.player();
            player.getInventory().setItem(20, ItemStack.of(Material.GOLD_BLOCK, 3));
            player.getInventory().setHeldItemSlot(0);
            player.dropItem(true);
            isTrue(
                    player.getLocation().getNearbyEntitiesByType(Item.class, 8).isEmpty(),
                    "an item for admins lies on the floor");
            player.openInventory(Bukkit.createInventory(null, 27));
            isTrue(admin.window().getSize() != 27, "a chest opens");
            player.openWorkbench(null, true);
            return true;
        });
        Location place = admin.act(() -> admin.player().getLocation());
        Item lying = this.server.at(place, () -> {
            Item item = place.getWorld().dropItem(place, ItemStack.of(Material.NETHER_STAR));
            item.setPickupDelay(0);
            return item;
        });
        Thread.sleep(1_500);
        isTrue(this.server.at(place, lying::isValid), "he has picked something up");
        isTrue(
                admin.act(() -> !admin.player().getInventory().contains(Material.NETHER_STAR)),
                "it is in the inventory");
        // Before the end of the mode: then he may pick it up again
        this.server.at(place, () -> {
            lying.remove();
            return true;
        });
        runs(admin, "build");
        hasOwn(admin);
    }

    private void isUseless(TestPlayer admin) throws Exception {
        ItemStack item = admin.act(() -> {
            ItemStack first = admin.player().getInventory().getItem(0);
            isTrue(first != null && isAdminItem(first), "no item for admins");
            return first.clone();
        });
        runs(admin, "build");
        admin.act(() -> {
            Player player = admin.player();
            player.getInventory().setHeldItemSlot(HELD);
            player.getInventory().setItemInMainHand(item);
            Block floor = player.getLocation().getBlock().getRelative(BlockFace.DOWN);
            Block above = floor.getRelative(BlockFace.UP);
            BlockPlaceEvent placing =
                    new BlockPlaceEvent(above, above.getState(), floor, item, player, true, EquipmentSlot.HAND);
            isTrue(!placing.callEvent(), "it can be placed");
            admin.rightClick(floor);
            isTrue(above.isEmpty(), "it was placed");
            isTrue(player.getInventory().getItemInMainHand().isEmpty(), "it is still there");
            return true;
        });
    }
    // endregion
}
