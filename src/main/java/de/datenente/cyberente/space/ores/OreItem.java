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
package de.datenente.cyberente.space.ores;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.PaperItem;
import de.datenente.cyberente.space.missions.Planet;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/** What a {@link PlanetOre} drops. */
public final class OreItem extends PaperItem {

    private final PlanetOre ore;

    /** @param available whether its planet is switched on */
    public OreItem(Messages messages, PlanetOre ore, BooleanSupplier available) {
        // The model has the same name as the mark
        super(
                messages,
                SpaceKeys.of(ore.id()),
                new Look(SpaceKeys.of(ore.id()), ore.nameKey(), ore.loreKey()),
                available);
        this.ore = ore;
    }

    /** In {@code missions.json}. */
    public static String keyOf(PlanetOre ore) {
        return SpaceKeys.of(ore.id()).asString();
    }

    @Override
    public Optional<Planet> planet() {
        return Planet.of(this.ore.planet());
    }
}
