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
import java.util.Set;

/**
 * Things that are sold or bought together.
 *
 * @param stations where; only counts while every station has its own goods
 */
record ShopGroup(String name, String icon, List<ShopOffer> offers, Set<ShopStation> stations) {

    static final Set<ShopStation> EVERYWHERE = Set.of(ShopStation.EVERYWHERE);

    /**
     * What there is at a station. A side base has its own goods as soon as one of the groups names it, else those of its
     * planet.
     */
    static List<ShopGroup> at(List<ShopGroup> groups, ShopStation station) {
        if (station.equals(ShopStation.EVERYWHERE)) return groups;
        boolean hasOwn = groups.stream().anyMatch(group -> group.stations.contains(station));
        ShopStation shown = hasOwn ? station : station.planet().orElse(station);
        return groups.stream().filter(group -> group.isAt(shown)).toList();
    }

    private boolean isAt(ShopStation station) {
        return this.stations.contains(station) || this.stations.contains(ShopStation.EVERYWHERE);
    }
}
