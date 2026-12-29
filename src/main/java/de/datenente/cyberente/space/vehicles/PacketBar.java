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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.compass.Needle;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tells the client about other items than the inventory has. Paper has no method for a single slot, so this looks for the
 * packet by its name; if a version has another one, drivers get the names of the tools as text.
 */
final class PacketBar implements VehicleBar {

    /** (player, slot, item) */
    private final @Nullable MethodHandle send;

    private final Logger logger;
    private volatile boolean broken;

    PacketBar(Logger logger) {
        this.logger = logger;
        MethodHandle found = null;
        try {
            found = find();
        } catch (ReflectiveOperationException | LinkageError e) {
            logger.log(
                    Level.WARNING, "No pictures in the hotbar of drivers: this server version has another packet", e);
        }
        this.send = found;
        this.broken = found == null;
    }

    private static MethodHandle find() throws ReflectiveOperationException {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        String craft = org.bukkit.Bukkit.getServer().getClass().getPackageName();
        Class<?> craftPlayer = Class.forName(craft + ".entity.CraftPlayer");
        Class<?> craftItem = Class.forName(craft + ".inventory.CraftItemStack");
        Class<?> item = Class.forName("net.minecraft.world.item.ItemStack");
        Class<?> serverPlayer = Class.forName("net.minecraft.server.level.ServerPlayer");
        Class<?> packet = Class.forName("net.minecraft.network.protocol.Packet");
        Class<?> slotPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket");
        Class<?> connection = Class.forName("net.minecraft.server.network.ServerGamePacketListenerImpl");

        MethodHandle handle = lookup.findVirtual(craftPlayer, "getHandle", MethodType.methodType(serverPlayer));
        MethodHandle connectionOf = lookup.findGetter(serverPlayer, "connection", connection);
        MethodHandle send = lookup.findVirtual(connection, "send", MethodType.methodType(void.class, packet));
        MethodHandle create = lookup.findConstructor(slotPacket, MethodType.methodType(void.class, int.class, item));
        MethodHandle copy = lookup.findStatic(craftItem, "asNMSCopy", MethodType.methodType(item, ItemStack.class));

        MethodHandle toPlayer =
                MethodHandles.filterArguments(send, 0, MethodHandles.filterReturnValue(handle, connectionOf));
        MethodHandle packetOf = MethodHandles.filterArguments(create, 1, copy);
        MethodHandle all = MethodHandles.collectArguments(
                toPlayer, 1, packetOf.asType(packetOf.type().changeReturnType(packet)));
        return all.asType(MethodType.methodType(void.class, Player.class, int.class, ItemStack.class));
    }

    @Override
    public boolean show(Player driver, List<@Nullable Picture> pictures, boolean bedrock) {
        if (this.broken) return false;
        // Another window, for example the hold: there the driver needs their own items
        if (!isOwn(driver.getOpenInventory().getType())) return true;
        for (int slot = 0; slot < SLOTS; slot++) {
            Picture picture = slot < pictures.size() ? pictures.get(slot) : null;
            if (!send(driver, slot, picture == null ? ItemStack.empty() : item(picture, bedrock))) return false;
        }
        return true;
    }

    static boolean isOwn(InventoryType window) {
        return window == InventoryType.CRAFTING || window == InventoryType.CREATIVE;
    }

    /** On Java only paper that looks like it: a client would place a block or draw a bow. Bedrock needs the real item. */
    private static ItemStack item(Picture picture, boolean bedrock) {
        ItemStack item = ItemStack.of(bedrock ? picture.icon() : Material.PAPER);
        item.editMeta(meta -> {
            meta.itemName(picture.name());
            meta.customName(picture.name().decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            if (!bedrock) meta.setItemModel(picture.icon().getKey());
        });
        if (picture.needle() != null) Needle.point(item, picture.needle());
        return item;
    }

    private boolean send(Player driver, int slot, ItemStack item) {
        try {
            this.send.invokeExact(driver, slot, item);
            return true;
        } catch (Throwable e) {
            this.broken = true;
            this.logger.log(Level.WARNING, "No pictures in the hotbar of drivers", e);
            return false;
        }
    }

    @Override
    public void click(Player driver) {
        driver.playSound(driver, Sound.UI_BUTTON_CLICK, 0.3f, 1.8f);
    }

    @Override
    public void hide(Player driver) {
        driver.updateInventory();
    }
}
