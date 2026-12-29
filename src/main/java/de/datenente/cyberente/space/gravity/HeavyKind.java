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
package de.datenente.cyberente.space.gravity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.joml.Vector3f;

/** What is too heavy for the body: only gravity lasers move it. */
public enum HeavyKind {
    CONTAINER(
            "gravity.kind.container",
            1.6,
            1.5,
            1,
            List.of(
                    part(Material.WHITE_CONCRETE, 0, 0.75, 0, 1.4f, 1.3f, 1.4f),
                    part(Material.ORANGE_CONCRETE, 0, 0.75, 0, 1.44f, 0.3f, 1.44f),
                    part(Material.GRAY_CONCRETE, 0, 0.1, 0, 1.6f, 0.2f, 1.6f),
                    part(Material.GRAY_CONCRETE, 0, 1.4, 0, 1.6f, 0.2f, 1.6f))),
    ENGINE(
            "gravity.kind.engine",
            2,
            1.6,
            2,
            List.of(
                    part(Material.LIGHT_GRAY_CONCRETE, 0, 0.8, 0.3, 1.2f, 1.2f, 1.2f),
                    part(Material.IRON_BLOCK, 0, 0.8, 0.95, 0.8f, 0.8f, 0.2f),
                    part(Material.GRAY_CONCRETE, 0, 0.8, -0.65, 1.5f, 1.5f, 0.7f),
                    part(Material.SHROOMLIGHT, 0, 0.8, -1, 0.9f, 0.9f, 0.06f),
                    part(Material.POLISHED_BLACKSTONE, 0, 0.1, 0.1, 1.6f, 0.2f, 1.6f))),
    SATELLITE(
            "gravity.kind.satellite",
            2.6,
            1.9,
            3,
            List.of(
                    part(Material.GOLD_BLOCK, 0, 0.85, 0, 1, 1.1f, 1),
                    part(Material.BLUE_CONCRETE, 0.95, 0.85, 0, 0.8f, 1, 0.1f),
                    part(Material.BLUE_CONCRETE, -0.95, 0.85, 0, 0.8f, 1, 0.1f),
                    part(Material.WHITE_CONCRETE, 0, 1.55, 0, 0.9f, 0.15f, 0.9f),
                    part(Material.GRAY_CONCRETE, 0, 0.15, 0, 0.7f, 0.3f, 0.7f))),
    /** Belongs to a player, see the package {@code cargo}. */
    CARGO_BOX_SMALL(
            "gravity.kind.cargo-box-small",
            1.1,
            1,
            1,
            List.of(
                    part(Material.LIGHT_BLUE_CONCRETE, 0, 0.5, 0, 0.96f, 0.9f, 0.96f),
                    part(Material.WHITE_CONCRETE, 0, 0.5, 0, 0.99f, 0.2f, 0.99f),
                    part(Material.GRAY_CONCRETE, 0, 0.07, 0, 1.1f, 0.14f, 1.1f),
                    part(Material.GRAY_CONCRETE, 0, 0.93, 0, 1.1f, 0.14f, 1.1f))),
    CARGO_BOX_LARGE(
            "gravity.kind.cargo-box-large",
            1.6,
            1.5,
            1,
            List.of(
                    part(Material.LIGHT_BLUE_CONCRETE, 0, 0.75, 0, 1.4f, 1.3f, 1.4f),
                    part(Material.WHITE_CONCRETE, 0, 0.75, 0, 1.44f, 0.3f, 1.44f),
                    part(Material.GRAY_CONCRETE, 0, 0.1, 0, 1.6f, 0.2f, 1.6f),
                    part(Material.GRAY_CONCRETE, 0, 1.4, 0, 1.6f, 0.2f, 1.6f)));

    /** Blocks per tick that enough lasers move something. */
    static final double FULL_SPEED = 0.5;

    /** A box of the look without resource pack: its middle above the ground and its size. */
    record Part(Material block, Vector3f middle, Vector3f size) {}

    private final String nameKey;
    private final double width;
    private final double height;
    private final int lasers;
    private final List<Part> parts;

    HeavyKind(String nameKey, double width, double height, int lasers, List<Part> parts) {
        this.nameKey = nameKey;
        this.width = width;
        this.height = height;
        this.lasers = lasers;
        this.parts = parts;
    }

    private static Part part(Material block, double x, double y, double z, float width, float height, float depth) {
        return new Part(block, new Vector3f((float) x, (float) y, (float) z), new Vector3f(width, height, depth));
    }

    /** The name in {@code missions.json}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether a player owns it: missions have none of these. */
    private boolean isBox() {
        return this == CARGO_BOX_SMALL || this == CARGO_BOX_LARGE;
    }

    /** For missions. */
    public static Optional<HeavyKind> byId(String id) {
        return Arrays.stream(values())
                .filter(kind -> !kind.isBox() && kind.id().equals(id))
                .findFirst();
    }

    public String nameKey() {
        return this.nameKey;
    }

    /** In the resource pack. */
    String itemModel() {
        return "cyberente:heavy_" + id();
    }

    /** Of its square ground (blocks). */
    public double width() {
        return this.width;
    }

    public double height() {
        return this.height;
    }

    /** With this many it is as fast as it gets; one alone moves it as well. */
    public int lasers() {
        return this.lasers;
    }

    /** Blocks per tick with this many lasers; better ones count for more. */
    double speed(double count) {
        return FULL_SPEED * Math.min(count, this.lasers) / this.lasers;
    }

    List<Part> parts() {
        return this.parts;
    }
}
