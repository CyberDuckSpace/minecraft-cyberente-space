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
package de.datenente.cyberente.space.modes;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.money.CoinItems;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.waiting.PutAway;
import java.util.Optional;
import java.util.function.Supplier;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The mode Space: the station, the planets and the races, for Core the main mode of the server. Which world and which player is in
 * which mode is only known by {@link PlayModes}; what this plugin has for Space alone asks here, and all its bookings take the
 * money from here. Minigames have inventories and money of their own, but none of this.
 */
public final class SpaceMode {

    private final PlayModes modes;
    private final Supplier<Optional<MoneyService>> money;
    private final Supplier<Optional<CoinItems>> coins;

    /**
     * @param money of the main mode, empty while the money is switched off
     * @param coins of the main mode, empty while there are no items with money
     */
    public SpaceMode(PlayModes modes, Supplier<Optional<MoneyService>> money, Supplier<Optional<CoinItems>> coins) {
        this.modes = modes;
        this.money = money;
        this.coins = coins;
    }

    public static SpaceMode of(CyberEnteCore core) {
        return new SpaceMode(
                core.getPlayModes(),
                () -> core.getMoney().map(service -> service.in(PlayMode.MAIN)),
                () -> core.getCoins().map(items -> items.in(PlayMode.MAIN)));
    }

    /**
     * Whether the player can trade: shops, auction house, storages, races and rewards of missions. They take and give items, so
     * it counts which inventory he carries, not in which world he is. That of {@code /build} is none of his. From any thread.
     */
    public boolean hasTrade(Player player) {
        return !isInMinigame(player) && !PutAway.isOn(player);
    }

    /** The key of the message that says why he cannot. */
    public String noTradeKey(Player player) {
        return isInMinigame(player) ? "mode.only-space" : "build.no-trade";
    }

    /** From any thread. */
    boolean isInMinigame(Player player) {
        return !this.modes.of(player).isMain();
    }

    /** Whether vehicles, portals and warps lead here, as into all worlds that are in no minigame. */
    public boolean hasTrade(World world) {
        return this.modes.of(world).isMain();
    }

    /** Whether the items of players go along from one world into the other. */
    boolean isSameMode(World one, World other) {
        return this.modes.of(one).equals(this.modes.of(other));
    }

    /** What players have in Space, also while they are in a minigame. Empty while the money is switched off. */
    public Optional<MoneyService> money() {
        return this.money.get();
    }

    /** Items with money of Space; they cannot be paid in anywhere else. */
    public Optional<CoinItems> coins() {
        return this.coins.get();
    }
}
