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
package de.datenente.cyberente.space.suit.bench;

import de.datenente.cyberente.messages.Messages;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/** The colors for accents and visor of a combat suit; none is the usual look. */
final class BenchColors {

    private BenchColors() {}

    static List<Optional<DyeColor>> all() {
        List<Optional<DyeColor>> all = new ArrayList<>();
        all.add(Optional.empty());
        Arrays.stream(DyeColor.values()).map(Optional::of).forEach(all::add);
        return all;
    }

    /** @param step 1 for the next one, -1 for the one before */
    static Optional<DyeColor> beside(Optional<DyeColor> color, int step) {
        List<Optional<DyeColor>> all = all();
        return all.get(Math.floorMod(all.indexOf(color) + step, all.size()));
    }

    static Component name(Messages messages, @Nullable DyeColor color) {
        return messages.text(
                color == null
                        ? "suit.color.usual"
                        : "menu.color." + color.name().toLowerCase(Locale.ROOT));
    }

    static Component label(Messages messages, @Nullable DyeColor color) {
        return messages.text("suit.color.label", name(messages, color));
    }

    static Material icon(@Nullable DyeColor color) {
        return color == null ? Material.WATER_BUCKET : Material.valueOf(color.name() + "_DYE");
    }
}
