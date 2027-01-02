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
package de.datenente.cyberente.space.town.cable;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.joml.Vector3f;

/**
 * What the gondola looks like: boxes of Minecraft blocks, so nobody needs the resource pack. Relative to the middle of its floor, x
 * along the cables, in blocks. It is as high above the pond as the platforms, and hangs on both cables.
 */
final class GondolaModel {

    /** A box of one block, stretched to its size. */
    record Part(Material block, Vector3f from, Vector3f to) {

        Vector3f size() {
            return new Vector3f(this.to).sub(this.from);
        }
    }

    /** Where somebody sits: two and two, looking at each other. */
    record Seat(double x, double z, float yaw) {}

    static final List<Seat> SEATS = List.of(
            new Seat(-0.7, -0.5, -90), new Seat(-0.7, 0.5, -90), new Seat(0.7, -0.5, 90), new Seat(0.7, 0.5, 90));

    /** On the floor in front of the knees: for a duck or a pet, one for each seat. */
    private static final double COMPANION = 0.35;

    /** Where what follows a rider stays during the ride. It looks where they look. */
    static Seat companion(Seat seat) {
        return new Seat(Math.copySign(COMPANION, seat.x()), seat.z(), seat.yaw());
    }

    /** Of the cabin, from the middle (blocks). */
    static final float HALF_LENGTH = 1.4f;

    static final float HALF_WIDTH = 1.15f;

    /** Up to the top of the roof. */
    static final float HEIGHT = 2.6f;

    private static final float WALL = 0.95f;
    private static final float THICK = 0.1f;
    private static final float EAVES = 2.35f;

    /** Above the floor. */
    private static final float CABLE = 4.5f;

    /** From the middle to each of the two cables. */
    private static final float TO_CABLE = 1f;

    static final List<Part> PARTS = parts();

    private GondolaModel() {}

    private static List<Part> parts() {
        List<Part> parts = new ArrayList<>();
        parts.add(box(Material.SPRUCE_PLANKS, -HALF_LENGTH, -THICK, -HALF_WIDTH, HALF_LENGTH, 0, HALF_WIDTH));
        for (int side : new int[] {-1, 1}) {
            float end = side * (HALF_LENGTH - THICK / 2);
            float flank = side * (HALF_WIDTH - THICK / 2);
            parts.add(around(Material.RED_CONCRETE, end, 0, THICK, HALF_WIDTH * 2, 0, WALL));
            parts.add(around(Material.RED_CONCRETE, 0, flank, (HALF_LENGTH - THICK) * 2, THICK, 0, WALL));
            parts.add(around(Material.WHITE_CONCRETE, 0, flank, HALF_LENGTH * 2.02f, THICK * 1.3f, WALL, WALL + THICK));
            for (int other : new int[] {-1, 1}) {
                float corner = other * (HALF_WIDTH - THICK / 2);
                parts.add(around(Material.WHITE_CONCRETE, end, corner, THICK, THICK, WALL, EAVES));
            }
            parts.add(around(Material.SPRUCE_PLANKS, side * 1.02f, 0, 0.5f, HALF_WIDTH * 1.8f, 0, 0.5f));
            // On its cable
            parts.add(around(Material.COPPER_BLOCK, 0, side * TO_CABLE, 0.7f, 0.22f, CABLE - 0.2f, CABLE + 0.2f));
        }
        parts.add(around(Material.RED_CONCRETE, 0, 0, HALF_LENGTH * 2.15f, HALF_WIDTH * 2.2f, EAVES, EAVES + 0.12f));
        parts.add(around(Material.WHITE_CONCRETE, 0, 0, HALF_LENGTH * 1.5f, HALF_WIDTH * 1.5f, EAVES + 0.12f, HEIGHT));
        parts.add(around(Material.IRON_BLOCK, 0, 0, 0.14f, 0.14f, HEIGHT, CABLE));
        parts.add(around(Material.IRON_BLOCK, 0, 0, 0.16f, TO_CABLE * 2, CABLE - 0.08f, CABLE + 0.08f));
        return List.copyOf(parts);
    }

    private static Part around(Material block, float x, float z, float length, float width, float bottom, float top) {
        return box(block, x - length / 2, bottom, z - width / 2, x + length / 2, top, z + width / 2);
    }

    private static Part box(Material block, float x, float y, float z, float toX, float toY, float toZ) {
        return new Part(block, new Vector3f(x, y, z), new Vector3f(toX, toY, toZ));
    }
}
