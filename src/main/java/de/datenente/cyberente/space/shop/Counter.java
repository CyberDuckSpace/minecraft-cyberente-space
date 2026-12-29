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
package de.datenente.cyberente.space.shop;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * Where a player deals with the shop. Windows stay open for long, so every click asks again whether he is still there.
 *
 * @param station null if every station has the same goods
 * @param place where he stood when he began; null if it does not matter
 * @param sells false if he can only look at the goods
 */
record Counter(@Nullable ShopStation station, @Nullable Location place, boolean sells) {

    /** Every station has the same, and it can be bought from anywhere. */
    static final Counter ANYWHERE = new Counter(null, null, true);

    /** Every station has its own goods, and he is at none. */
    static final Counter NOWHERE = new Counter(null, null, false);

    /** In front of somebody of the shop. On the player's thread. */
    static Counter at(Player player, @Nullable ShopStation station) {
        return new Counter(station, player.getLocation(), true);
    }

    /** Only for a look at the goods of a station, from anywhere. */
    static Counter lookAt(ShopStation station) {
        return new Counter(station, null, false);
    }

    /** From there, in blocks. */
    private static final double REACH = 8;

    /** What of all groups there is here. */
    List<ShopGroup> of(List<ShopGroup> groups) {
        return this.station == null ? groups : ShopGroup.at(groups, this.station);
    }

    /** On the player's thread. */
    boolean isNear(Player player) {
        return this.place == null
                || this.place.getWorld().equals(player.getWorld())
                        && this.place.distanceSquared(player.getLocation()) <= REACH * REACH;
    }
}
