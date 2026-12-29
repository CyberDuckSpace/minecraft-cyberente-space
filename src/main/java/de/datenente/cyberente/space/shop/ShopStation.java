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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.MoonRules;
import de.datenente.cyberente.space.moon.station.LandingPads;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.bukkit.World;

/** Where goods can be sold and bought, as in {@code shop.json}. */
enum ShopStation {
    LOBBY("warp.lobby"),
    MOON("warp.moon-station"),
    MARS("warp.mars-station"),
    /** Any other world with a shopkeeper that an admin has placed. */
    OTHER("shop.station.other");

    static final Set<ShopStation> ALL = Set.copyOf(EnumSet.allOf(ShopStation.class));

    private final String nameKey;

    ShopStation(String nameKey) {
        this.nameKey = nameKey;
    }

    String nameKey() {
        return this.nameKey;
    }

    /** In the file. */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<ShopStation> byId(String id) {
        return Arrays.stream(values())
                .filter(station -> station.id().equals(id))
                .findFirst();
    }

    static ShopStation of(World world) {
        if (LobbyGenerator.isLobby(world)) return LOBBY;
        if (MoonRules.isMoon(world)) return MOON;
        return LandingPads.isMars(world) ? MARS : OTHER;
    }
}
