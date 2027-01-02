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
package de.datenente.cyberente.space.texts;

import java.util.Arrays;
import java.util.Locale;
import net.kyori.adventure.text.format.NamedTextColor;

/** The colors a player can choose for a floating text: those one can read everywhere. */
enum TextColor {
    WHITE(NamedTextColor.WHITE, "floating-text.color.white"),
    YELLOW(NamedTextColor.YELLOW, "floating-text.color.yellow"),
    GOLD(NamedTextColor.GOLD, "floating-text.color.gold"),
    GREEN(NamedTextColor.GREEN, "floating-text.color.green"),
    AQUA(NamedTextColor.AQUA, "floating-text.color.aqua"),
    BLUE(NamedTextColor.BLUE, "floating-text.color.blue"),
    PINK(NamedTextColor.LIGHT_PURPLE, "floating-text.color.pink"),
    RED(NamedTextColor.RED, "floating-text.color.red");

    private final NamedTextColor color;
    private final String nameKey;

    TextColor(NamedTextColor color, String nameKey) {
        this.color = color;
        this.nameKey = nameKey;
    }

    /** White for one that does not exist. */
    static TextColor of(String id) {
        return Arrays.stream(values())
                .filter(color -> color.id().equals(id))
                .findFirst()
                .orElse(WHITE);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    NamedTextColor color() {
        return this.color;
    }

    String nameKey() {
        return this.nameKey;
    }
}
