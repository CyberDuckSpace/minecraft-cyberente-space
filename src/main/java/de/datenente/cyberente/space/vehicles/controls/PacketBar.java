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
package de.datenente.cyberente.space.vehicles.controls;

import de.datenente.cyberente.space.compass.Needle;
import io.netty.channel.ChannelPipeline;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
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
 * Tells the client about other items than the inventory has, with {@link HotbarPackets}. If a version of the server has other
 * packets, drivers get the names of the tools as text.
 */
public final class PacketBar implements VehicleBar {

    /** The part of the connection that takes the packets of the game. */
    private static final String GAME_HANDLER = "packet_handler";

    private final @Nullable HotbarPackets packets;
    private final Logger logger;
    private volatile boolean broken;

    public PacketBar(Logger logger) {
        this.logger = logger;
        HotbarPackets found = null;
        try {
            found = new HotbarPackets();
        } catch (ReflectiveOperationException | LinkageError e) {
            logger.log(
                    Level.WARNING, "No pictures in the hotbar of drivers: this server version has another packet", e);
        }
        this.packets = found;
        this.broken = found == null;
    }

    @Override
    public boolean show(Player driver, List<@Nullable Picture> pictures, boolean bedrock) {
        if (this.broken) return false;
        try {
            List<Object> items = new ArrayList<>();
            for (int slot = 0; slot < SLOTS; slot++) {
                Picture picture = slot < pictures.size() ? pictures.get(slot) : null;
                items.add(this.packets.copy(picture == null ? ItemStack.empty() : item(picture, bedrock)));
            }
            filter(driver).show(items);
            // Another window, for example the hold: there the driver needs their own items
            if (!isOwn(driver.getOpenInventory().getType())) return true;
            for (int slot = 0; slot < SLOTS; slot++) this.packets.send(driver, slot, items.get(slot));
            return true;
        } catch (Throwable e) {
            fail(e);
            return false;
        }
    }

    /** The one in the connection of the driver, from now on until {@link #hide}. */
    private HotbarFilter filter(Player driver) throws Throwable {
        ChannelPipeline pipeline = this.packets.channel(driver).pipeline();
        if (pipeline.get(HotbarFilter.NAME) instanceof HotbarFilter filter) return filter;
        HotbarFilter filter = new HotbarFilter(this::withPictures);
        pipeline.addBefore(GAME_HANDLER, HotbarFilter.NAME, filter);
        return filter;
    }

    /** On a thread of the network. */
    private Object withPictures(Object packet, List<Object> pictures) {
        if (this.broken) return packet;
        try {
            return this.packets.withPictures(packet, pictures);
        } catch (Throwable e) {
            fail(e);
            return packet;
        }
    }

    private void fail(Throwable problem) {
        this.broken = true;
        this.logger.log(Level.WARNING, "No pictures in the hotbar of drivers", problem);
    }

    public static boolean isOwn(InventoryType window) {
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

    @Override
    public void click(Player driver) {
        driver.playSound(driver, Sound.UI_BUTTON_CLICK, 0.3f, 1.8f);
    }

    @Override
    public void hide(Player driver) {
        removeFilter(driver);
        driver.updateInventory();
    }

    private void removeFilter(Player driver) {
        if (this.packets == null) return;
        try {
            ChannelPipeline pipeline = this.packets.channel(driver).pipeline();
            if (pipeline.get(HotbarFilter.NAME) != null) pipeline.remove(HotbarFilter.NAME);
        } catch (NoSuchElementException e) {
            // The connection has just been closed
        } catch (Throwable e) {
            fail(e);
        }
    }
}
