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
package de.datenente.cyberente.space.race.track;

/** What a course is made of. It changes nothing about how it drives. */
public enum TrackTheme {
    CITY(
            "race.theme.city",
            "smooth_stone",
            "smooth_stone_slab",
            "red_concrete",
            "white_concrete",
            "light_gray_concrete",
            Scenery::city),
    DESERT(
            "race.theme.desert",
            "smooth_sandstone",
            "smooth_sandstone_slab",
            "orange_terracotta",
            "white_terracotta",
            "sandstone",
            Scenery::desert),
    MOON(
            "race.theme.moon",
            "polished_deepslate",
            "polished_deepslate_slab",
            "light_blue_concrete",
            "white_concrete",
            "end_stone",
            Scenery::moon),
    FOREST(
            "race.theme.forest",
            "mud_bricks",
            "mud_brick_slab",
            "yellow_concrete",
            "brown_concrete",
            "moss_block",
            Scenery::forest);

    private final String messageKey;
    private final String road;
    private final String slab;
    private final String kerb;
    private final String otherKerb;
    private final String ground;
    private final Scenery scenery;

    TrackTheme(
            String messageKey,
            String road,
            String slab,
            String kerb,
            String otherKerb,
            String ground,
            Scenery scenery) {
        this.messageKey = messageKey;
        this.road = road;
        this.slab = slab;
        this.kerb = kerb;
        this.otherKerb = otherKerb;
        this.ground = ground;
        this.scenery = scenery;
    }

    public String messageKey() {
        return this.messageKey;
    }

    String road() {
        return this.road;
    }

    /** The same as {@link #road}, half as high. */
    String slab() {
        return this.slab;
    }

    /** Both colors take turns. */
    String kerb(boolean isOther) {
        return isOther ? this.otherKerb : this.kerb;
    }

    /** Beside and below the road. */
    String ground() {
        return this.ground;
    }

    Scenery scenery() {
        return this.scenery;
    }
}
