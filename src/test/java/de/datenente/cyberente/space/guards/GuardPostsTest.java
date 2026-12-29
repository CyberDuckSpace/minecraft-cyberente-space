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
package de.datenente.cyberente.space.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class GuardPostsTest {

    /** From the top down: # is a block, everything else is air. The last one is at height 0. */
    private static OptionalInt feet(String blocks, int from) {
        return GuardPosts.feet(
                new GuardPosts.Column() {
                    @Override
                    public boolean isGround(int y) {
                        int index = blocks.length() - 1 - y;
                        return index >= 0 && index < blocks.length() && blocks.charAt(index) == '#';
                    }

                    @Override
                    public boolean isFree(int y) {
                        return !isGround(y);
                    }
                },
                from);
    }

    @Test
    void standsOnTheGround() {
        assertEquals(OptionalInt.of(2), feet("...##", 4));
        assertEquals(OptionalInt.of(1), feet("....#", 20), "below one that flies");
    }

    @Test
    void needsRoomForAGolem() {
        assertEquals(OptionalInt.of(1), feet("#..#...#", 6));
        assertEquals(OptionalInt.empty(), feet("#..#..#", 5));
    }

    @Test
    void doesNotSearchForever() {
        assertEquals(OptionalInt.of(1), feet("#", 1 + GuardPosts.BELOW));
        assertEquals(OptionalInt.empty(), feet("#", 2 + GuardPosts.BELOW));
    }
}
