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
package de.datenente.cyberente.space.upgrades;

import com.google.gson.JsonParseException;
import de.datenente.cyberente.utils.configuration.JsonPart;

/**
 * What a level costs at the suit bench.
 *
 * @param coins not asked for while the server has no money
 * @param crystals moon crystals
 * @param ore Mars ore
 * @param resin glow resin of Verdania
 * @param scutes of armadillos and the animals of Mars
 */
public record Price(long coins, int crystals, int ore, int resin, int scutes) {

    private static final long MAX_COINS = 1_000_000;

    /** As many as fit into an inventory. */
    private static final int MAX_ITEMS = 36 * 64;

    /** One without scutes. */
    public Price(long coins, int crystals, int ore, int resin) {
        this(coins, crystals, ore, resin, 0);
    }

    /** One without glow resin. */
    public Price(long coins, int crystals, int ore) {
        this(coins, crystals, ore, 0);
    }

    /**
     * An entry of a list; what is left out is not asked for.
     *
     * @throws JsonParseException for a wrong number
     */
    public static Price read(JsonPart entry) {
        return new Price(
                entry.has("coins") ? entry.number("coins", 0, (int) MAX_COINS) : 0,
                entry.has("crystals") ? entry.number("crystals", 0, MAX_ITEMS) : 0,
                entry.has("ore") ? entry.number("ore", 0, MAX_ITEMS) : 0,
                entry.has("resin") ? entry.number("resin", 0, MAX_ITEMS) : 0,
                entry.has("scutes") ? entry.number("scutes", 0, MAX_ITEMS) : 0);
    }

    public boolean isValid() {
        return this.coins >= 0
                && this.coins <= MAX_COINS
                && this.crystals >= 0
                && this.crystals <= MAX_ITEMS
                && this.ore >= 0
                && this.ore <= MAX_ITEMS
                && this.resin >= 0
                && this.resin <= MAX_ITEMS
                && this.scutes >= 0
                && this.scutes <= MAX_ITEMS;
    }
}
