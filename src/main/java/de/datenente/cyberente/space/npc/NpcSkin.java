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
package de.datenente.cyberente.space.npc;

import java.util.Locale;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;

/** The skins in the resource pack ({@code scripts/generate_npcs.py} there), and the clothes for players without it. */
public enum NpcSkin {
    /** Moon station: white space suit. */
    LUNA(0xBFE6FF),
    /** Mars station: red armor. */
    ARES(0x9C3B26),
    /** Earth station: yellow rain jacket. */
    GAIA(0xD9A93A),
    /** Verdania: dark green with a hat and a glowing flower. */
    SILVA(0x1F6E5A),
    /** Pilot in the main station: dark blue with stars. */
    ORION(0x1D2B5C),
    /** Shop: green with an orange apron. */
    NOVA(0x3FA648),
    /** Buys from players: violet. */
    VEGA(0x8A4FD0),
    /** Sells flags: light blue jacket with flag badges (pack 5.2.0 and later). */
    IRIS(0x3F9BD8),
    /** Leads to the Lucky Block islands: yellow vest and a hat with a clover (pack 7.0.0 and later). */
    FELIX(0xF2C230),
    /** Leads to the random recipes: a blue work shirt with splashes of paint and a tool belt (pack 7.0.0 and later). */
    TILDA(0x4F7FB8),
    /** Leads to the races: a red racing suit with a checkered stripe (pack 7.0.0 and later). */
    TURBO(0xC8302B),
    /** Torn orange clothes. */
    PRISONER(0xEB7B1B);

    private static final String FOLDER = "entity/npc/";

    private final Color clothes;

    NpcSkin(int clothes) {
        this.clothes = Color.fromRGB(clothes);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The client looks for it in {@code assets/cyberente/textures/<path>.png}. */
    Key texture() {
        return Key.key("cyberente", FOLDER + id());
    }

    /** The color of the figure of the game. */
    Color clothes() {
        return this.clothes;
    }
}
