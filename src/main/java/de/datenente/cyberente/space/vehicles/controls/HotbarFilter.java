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

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Sits in the connection of a driver and puts the pictures into every inventory on the way to them. The server sends the real
 * items after each click; without this they would flash up until the pictures come again.
 */
public final class HotbarFilter extends ChannelOutboundHandlerAdapter {

    /** In the connection of the player. */
    static final String NAME = "cyberente_hotbar";

    private final BiFunction<Object, List<Object>, Object> change;
    private volatile List<Object> pictures = List.of();

    /** @param change gives the packet with these items in the hotbar, or the same if it has none */
    public HotbarFilter(BiFunction<Object, List<Object>, Object> change) {
        this.change = change;
    }

    /** @param pictures items of the server, one for each covered slot */
    public void show(List<Object> pictures) {
        this.pictures = List.copyOf(pictures);
    }

    @Override
    public void write(ChannelHandlerContext context, Object packet, ChannelPromise promise) throws Exception {
        super.write(context, this.change.apply(packet, this.pictures), promise);
    }
}
