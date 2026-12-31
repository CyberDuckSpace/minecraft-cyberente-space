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

import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import org.bukkit.block.BlockFace;

/**
 * How a {@link BenchBlock} looks. Each station has its own, and each look is a state of the block: a mushroom block with skin on
 * one side or on two opposite ones, which does not grow in nature. The side says nothing about where the bench looks. The one with skin on top is the
 * glow resin. The resource pack has the same list in {@code generate_suit_modules.py}.
 */
public enum BenchLook {
    /** Of the moon, and the only one that older packs know. */
    NORMAL,
    EARTH(BlockFace.NORTH),
    MARS(BlockFace.EAST),
    NETHER(BlockFace.SOUTH),
    END(BlockFace.WEST),
    VERDANIA(BlockFace.DOWN),

    /** Of the workshop in Quakenburg; younger than the others, see {@link BenchPack}. */
    TOWN(BlockFace.NORTH, BlockFace.SOUTH);

    private final Set<BlockFace> skin;

    BenchLook(BlockFace... skin) {
        this.skin = Set.of(skin);
    }

    /** The sides of the block that have skin. */
    Set<BlockFace> skin() {
        return this.skin;
    }

    /** Empty if this is no bench. */
    static Optional<BenchLook> of(Set<BlockFace> skin) {
        return Arrays.stream(values()).filter(look -> look.skin.equals(skin)).findFirst();
    }

    /** The one for the main station of a planet. */
    static BenchLook on(Planet planet) {
        return switch (planet) {
            case MOON -> NORMAL;
            case MARS -> MARS;
            case EARTH -> EARTH;
            case NETHER -> NETHER;
            case END -> END;
            case VERDANIA -> VERDANIA;
        };
    }
}
