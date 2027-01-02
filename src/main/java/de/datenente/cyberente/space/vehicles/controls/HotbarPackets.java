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

import io.netty.channel.Channel;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The packets of the game with the items of a player. Paper has no methods for them, so this looks for them by name. */
public final class HotbarPackets {

    private static final String GAME = "net.minecraft.network.protocol.game.";

    /** The id of the own inventory, and where the hotbar starts in it. */
    private static final int OWN = 0;

    static final int HOTBAR = 36;

    private final Class<?> content;
    private final Class<?> slot;

    private final MethodHandle copy;
    private final MethodHandle channel;
    private final MethodHandle send;
    private final MethodHandle picture;

    private final MethodHandle contentId;
    private final MethodHandle contentState;
    private final MethodHandle contentItems;
    private final MethodHandle contentCarried;
    private final MethodHandle newContent;

    private final MethodHandle slotId;
    private final MethodHandle slotState;
    private final MethodHandle slotNumber;
    private final MethodHandle newSlot;

    /** @throws ReflectiveOperationException if this version of the server has other packets */
    public HotbarPackets() throws ReflectiveOperationException {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        String craft = Bukkit.getServer().getClass().getPackageName();
        Class<?> craftPlayer = Class.forName(craft + ".entity.CraftPlayer");
        Class<?> item = Class.forName("net.minecraft.world.item.ItemStack");
        Class<?> serverPlayer = Class.forName("net.minecraft.server.level.ServerPlayer");
        Class<?> packet = Class.forName("net.minecraft.network.protocol.Packet");
        Class<?> listener = Class.forName("net.minecraft.server.network.ServerGamePacketListenerImpl");
        Class<?> network = Class.forName("net.minecraft.network.Connection");

        MethodHandle listenerOf = MethodHandles.filterReturnValue(
                lookup.findVirtual(craftPlayer, "getHandle", MethodType.methodType(serverPlayer)),
                lookup.findGetter(serverPlayer, "connection", listener));
        this.copy = generic(lookup.findStatic(
                Class.forName(craft + ".inventory.CraftItemStack"),
                "asNMSCopy",
                MethodType.methodType(item, ItemStack.class)));
        this.channel = generic(MethodHandles.filterReturnValue(
                MethodHandles.filterReturnValue(listenerOf, lookup.findGetter(listener, "connection", network)),
                lookup.findGetter(network, "channel", Channel.class)));
        this.send = generic(MethodHandles.filterArguments(
                lookup.findVirtual(listener, "send", MethodType.methodType(void.class, packet)), 0, listenerOf));
        this.picture = generic(lookup.findConstructor(
                Class.forName(GAME + "ClientboundSetPlayerInventoryPacket"),
                MethodType.methodType(void.class, int.class, item)));

        this.content = Class.forName(GAME + "ClientboundContainerSetContentPacket");
        this.contentId = getter(lookup, this.content, "containerId", int.class);
        this.contentState = getter(lookup, this.content, "stateId", int.class);
        this.contentItems = getter(lookup, this.content, "items", List.class);
        this.contentCarried = getter(lookup, this.content, "carriedItem", item);
        this.newContent = generic(lookup.findConstructor(
                this.content, MethodType.methodType(void.class, int.class, int.class, List.class, item)));

        this.slot = Class.forName(GAME + "ClientboundContainerSetSlotPacket");
        this.slotId = getter(lookup, this.slot, "getContainerId", int.class);
        this.slotState = getter(lookup, this.slot, "getStateId", int.class);
        this.slotNumber = getter(lookup, this.slot, "getSlot", int.class);
        this.newSlot = generic(lookup.findConstructor(
                this.slot, MethodType.methodType(void.class, int.class, int.class, int.class, item)));
    }

    private static MethodHandle getter(MethodHandles.Lookup lookup, Class<?> packet, String name, Class<?> type)
            throws ReflectiveOperationException {
        return generic(lookup.findVirtual(packet, name, MethodType.methodType(type)));
    }

    private static MethodHandle generic(MethodHandle handle) {
        return handle.asType(handle.type().generic());
    }

    /** The item as the server has it. */
    public Object copy(ItemStack item) throws Throwable {
        return (Object) this.copy.invokeExact((Object) item);
    }

    Channel channel(Player player) throws Throwable {
        return (Channel) (Object) this.channel.invokeExact((Object) player);
    }

    /** @param slot of the hotbar, from 0 */
    void send(Player player, int slot, Object item) throws Throwable {
        Object packet = (Object) this.picture.invokeExact((Object) slot, item);
        Object nothing = (Object) this.send.invokeExact((Object) player, packet);
    }

    /** The packet with the pictures in the hotbar, or the same if it is about something else. */
    public Object withPictures(Object packet, List<Object> pictures) throws Throwable {
        if (this.content.isInstance(packet)) return content(packet, pictures);
        return this.slot.isInstance(packet) ? slot(packet, pictures) : packet;
    }

    private Object content(Object packet, List<Object> pictures) throws Throwable {
        if ((int) (Object) this.contentId.invokeExact(packet) != OWN) return packet;
        List<Object> items = new ArrayList<>((List<?>) (Object) this.contentItems.invokeExact(packet));
        for (int i = 0; i < pictures.size(); i++) items.set(HOTBAR + i, pictures.get(i));
        Object state = (Object) this.contentState.invokeExact(packet);
        Object carried = (Object) this.contentCarried.invokeExact(packet);
        return (Object) this.newContent.invokeExact((Object) OWN, state, (Object) items, carried);
    }

    private Object slot(Object packet, List<Object> pictures) throws Throwable {
        if ((int) (Object) this.slotId.invokeExact(packet) != OWN) return packet;
        Object number = (Object) this.slotNumber.invokeExact(packet);
        int covered = (int) number - HOTBAR;
        if (covered < 0 || covered >= pictures.size()) return packet;
        Object state = (Object) this.slotState.invokeExact(packet);
        return (Object) this.newSlot.invokeExact((Object) OWN, state, number, pictures.get(covered));
    }
}
