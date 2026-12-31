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

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.datenente.cyberente.space.missions.Planet;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class BenchLookTest {

    @Test
    void eachPlanetHasItsOwn() {
        assertEquals(
                EnumSet.complementOf(EnumSet.of(BenchLook.TOWN)),
                Arrays.stream(Planet.values()).map(BenchLook::on).collect(Collectors.toSet()));
    }

    @Test
    void theStateOfTheBlockSaysWhichOneItIs() {
        for (BenchLook look : BenchLook.values()) assertEquals(Optional.of(look), BenchLook.of(look.skin()));
    }

    @Test
    void glowResinAndMushroomsAreNoBenches() {
        assertEquals(Optional.empty(), BenchLook.of(Set.of(BlockFace.UP)));
        assertEquals(Optional.empty(), BenchLook.of(Set.of(BlockFace.UP, BlockFace.NORTH)));
        assertEquals(Optional.empty(), BenchLook.of(Set.of(BlockFace.NORTH, BlockFace.EAST)));
    }
}
