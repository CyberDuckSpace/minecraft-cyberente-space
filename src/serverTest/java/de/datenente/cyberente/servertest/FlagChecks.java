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

import static de.datenente.cyberente.servertest.ServerTestPlugin.DATABASE;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.SpaceServerTest.nearby;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.flags.FlagModule;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** {@code /flag} and a flag in the world; beside a CyberEnte that still has the flags only that they are left to it. */
final class FlagChecks {

    /** As in the items players have from CyberEnte. */
    private static final NamespacedKey DESIGN = new NamespacedKey("cyberente", "flag_design");

    private static final Path SETTINGS = Path.of("plugins", "CyberEnte-Space", "flag-settings.json");

    private final SpaceServerTest server;

    FlagChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run() {
        if (FlagModule.isInCyberEnte()) {
            this.server.check("the flags are left to CyberEnte", () -> {
                isTrue(this.server.isUsable("flag designs"), "/flag is gone");
                isTrue(Files.notExists(SETTINGS), "taken over too early");
            });
            return;
        }
        this.server.check("/flag is off", () -> {
            isTrue(!this.server.isUsable("flag designs"), "usable");
            isTrue(Files.exists(SETTINGS), "no " + SETTINGS);
        });
        this.server.check("/flag is switched on", () -> {
            this.server.space("enable flags");
            eventually(() -> this.server.isUsable("flag designs"), "still off");
            isTrue(this.server.answer("flag designs").contains("Deutschland"), "no designs");
            isTrue(this.server.answer("cyberente help flags").contains("Fahnenmast"), "no help");
        });
        this.server.check("a flag item has the data of before", () -> {
            ItemStack item = this.server.onServer(FlagChecks::item);
            isTrue(item.getType().name().endsWith("_BANNER"), "is " + item);
            String design = item.getItemMeta().getPersistentDataContainer().get(DESIGN, PersistentDataType.STRING);
            isTrue("de".equals(design), "the design is " + design);
        });
        if (DATABASE) {
            placed();
            new FlagWindChecks(this.server).run();
        }
        this.server.check("/flag is switched off", () -> {
            this.server.space("disable flags");
            eventually(() -> !this.server.isUsable("flag designs"), "still on");
        });
    }

    static ItemStack item() {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getExtraItems()
                .create("flag", Map.of("design", "de"))
                .orElseThrow();
    }

    /** A flag on a fence: placed, hidden with the switch and taken down with its mast. */
    private void placed() {
        Location mast = new Location(this.server.getServer().getWorlds().getFirst(), 40, 210, 40);
        Player player = player(mast);
        this.server.check("a flag is placed and saved", () -> {
            this.server.onServer(() -> {
                mast.getWorld().setChunkForceLoaded(mast.getBlockX() >> 4, mast.getBlockZ() >> 4, true);
                return true;
            });
            this.server.at(mast, () -> {
                mast.getBlock().setType(Material.OAK_FENCE);
                return true;
            });
            // The flags are loaded in the background
            eventually(
                    () -> {
                        this.server.at(mast, () -> rightClick(player, item(), mast.getBlock(), BlockFace.UP));
                        return count(1);
                    },
                    "not placed");
            isTrue(parts(mast) > 0, "nothing to see");
        });
        this.server.check("a placed flag is hidden while flags are off and comes back", () -> {
            this.server.space("disable flags");
            eventually(() -> parts(mast) == 0, "still there");
            this.server.space("enable flags");
            eventually(() -> parts(mast) > 0, "not back");
        });
        this.server.check("a flag goes with its mast", () -> {
            this.server.at(mast, () -> new BlockBreakEvent(mast.getBlock(), player).callEvent());
            eventually(() -> parts(mast) == 0 && count(0), "still there");
        });
    }

    private boolean count(int flags) throws Exception {
        return this.server.answer("flag list").contains("Flaggen: " + flags);
    }

    private int parts(Location mast) throws Exception {
        return this.server.at(
                mast,
                () -> nearby(mast, BlockDisplay.class).size()
                        + nearby(mast, Interaction.class).size());
    }

    static boolean rightClick(Player player, ItemStack item, Block block, BlockFace face) {
        return new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, item, block, face, EquipmentSlot.HAND)
                .callEvent();
    }

    /** Somebody in creative mode who may do everything; knows only what the listeners of a click ask. */
    static Player player(Location place) {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(
                FlagChecks.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName", "toString" -> "Fake";
                    case "hashCode" -> id.hashCode();
                    case "equals" -> args[0] == proxy;
                    case "getGameMode" -> GameMode.CREATIVE;
                    case "hasPermission", "isOnline" -> true;
                    case "getWorld" -> place.getWorld();
                    case "getLocation" -> place.clone();
                    case "getYaw" -> place.getYaw();
                    case "getInventory" -> emptyHands();
                    default -> nothing(method);
                });
    }

    private static PlayerInventory emptyHands() {
        return (PlayerInventory) Proxy.newProxyInstance(
                FlagChecks.class.getClassLoader(),
                new Class<?>[] {PlayerInventory.class},
                (proxy, method, args) ->
                        method.getReturnType() == ItemStack.class ? ItemStack.empty() : nothing(method));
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
