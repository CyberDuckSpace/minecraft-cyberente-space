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
package de.datenente.cyberente.space.suit.improvements;

import de.datenente.cyberente.space.suit.SuitPiece;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;

/**
 * What gets better about a part of the suit itself, without taking a slot. How much a level brings is in {@code suit.json};
 * what it does is in {@code suit.effects}.
 */
public enum Improvement {
    /** In armor points. */
    PROTECTION(
            Set.of(SuitPiece.values()),
            Material.IRON_CHESTPLATE,
            "suit.improvement.protection.name",
            "suit.improvement.protection.effect"),
    /** Less damage of lasers, in percent; the parts add up. */
    LASER_PROTECTION(
            Set.of(SuitPiece.values()),
            Material.AMETHYST_SHARD,
            "suit.improvement.laser-protection.name",
            "suit.improvement.laser-protection.effect"),
    /** Not pushed away so far, in percent. */
    STEADINESS(
            Set.of(SuitPiece.CHESTPLATE),
            Material.ANVIL,
            "suit.improvement.steadiness.name",
            "suit.improvement.steadiness.effect"),
    /** In percent. */
    SPEED(Set.of(SuitPiece.LEGGINGS), Material.SUGAR, "suit.improvement.speed.name", "suit.improvement.speed.effect"),
    /** Strength of a jump, in percent. */
    JUMP(Set.of(SuitPiece.BOOTS), Material.RABBIT_FOOT, "suit.improvement.jump.name", "suit.improvement.jump.effect");

    /** The most a file can have. */
    public static final int MAX_LEVEL = 5;

    private final Set<SuitPiece> pieces;
    private final Material icon;
    private final String nameKey;

    /** With the value. */
    private final String effectKey;

    Improvement(Set<SuitPiece> pieces, Material icon, String nameKey, String effectKey) {
        this.pieces = pieces;
        this.icon = icon;
        this.nameKey = nameKey;
        this.effectKey = effectKey;
    }

    /** In files and items. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static List<Improvement> of(SuitPiece piece) {
        return Arrays.stream(values())
                .filter(improvement -> improvement.pieces.contains(piece))
                .toList();
    }

    public Material icon() {
        return this.icon;
    }

    public String nameKey() {
        return this.nameKey;
    }

    public String effectKey() {
        return this.effectKey;
    }
}
