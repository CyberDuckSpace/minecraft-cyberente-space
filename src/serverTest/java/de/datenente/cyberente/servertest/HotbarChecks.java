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

import de.datenente.cyberente.space.vehicles.HotbarFilter;
import de.datenente.cyberente.space.vehicles.HotbarPackets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** The hotbar of drivers with the real packets of the server, without a player. */
final class HotbarChecks {

    private static final int SLOTS = 46;
    private static final int HOTBAR = 36;

    private final SpaceServerTest test;

    HotbarChecks(SpaceServerTest test) {
        this.test = test;
    }

    void keepsThePictures() throws Exception {
        this.test.onServer(() -> {
            try {
                HotbarPackets packets = new HotbarPackets();
                Object picture = packets.copy(ItemStack.of(Material.PAPER));
                Object real = packets.copy(ItemStack.of(Material.DIAMOND));
                HotbarFilter filter = new HotbarFilter((packet, pictures) -> {
                    try {
                        return packets.withPictures(packet, pictures);
                    } catch (Throwable problem) {
                        throw new AssertionError(problem);
                    }
                });
                filter.show(List.of(picture, picture));
                EmbeddedChannel player = new EmbeddedChannel(filter);

                List<?> own = items(through(player, content(0, real)));
                ServerTestPlugin.isTrue(own.get(HOTBAR) == picture && own.get(HOTBAR + 1) == picture, "real items");
                ServerTestPlugin.isTrue(
                        own.get(HOTBAR + 2) == real && own.get(HOTBAR - 1) == real, "too many pictures");
                Object chest = content(1, real);
                ServerTestPlugin.isTrue(through(player, chest) == chest, "a chest has pictures");
                ServerTestPlugin.isTrue(
                        isPaper(through(player, slot(HOTBAR + 1, real))), "real item in a slot");
                ServerTestPlugin.isTrue(!isPaper(through(player, slot(HOTBAR + 2, real))), "own slot is covered");
                return null;
            } catch (Throwable problem) {
                throw new AssertionError(problem);
            }
        });
    }

    private static Object through(EmbeddedChannel player, Object packet) {
        player.writeOutbound(packet);
        return player.readOutbound();
    }

    private static Object content(int window, Object item) throws ReflectiveOperationException {
        List<Object> items = new ArrayList<>(Collections.nCopies(SLOTS, item));
        return game("ClientboundContainerSetContentPacket").getConstructors()[0].newInstance(window, 1, items, item);
    }

    private static Object slot(int number, Object item) throws ReflectiveOperationException {
        return game("ClientboundContainerSetSlotPacket")
                .getConstructor(int.class, int.class, int.class, Class.forName("net.minecraft.world.item.ItemStack"))
                .newInstance(0, 1, number, item);
    }

    private static List<?> items(Object packet) throws ReflectiveOperationException {
        return (List<?>) packet.getClass().getMethod("items").invoke(packet);
    }

    /** This packet has a copy of its item. */
    private static boolean isPaper(Object packet) throws ReflectiveOperationException {
        return packet.getClass().getMethod("getItem").invoke(packet).toString().contains("paper");
    }

    private static Class<?> game(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft.network.protocol.game." + name);
    }
}
