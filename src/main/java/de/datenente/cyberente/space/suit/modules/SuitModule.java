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
package de.datenente.cyberente.space.suit.modules;

import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.updater.Version;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;

/** What can be built into a space suit, each in the levels 1 to {@link #MAX_LEVEL}. What they do: {@code suit.effects}. */
public enum SuitModule {
    NIGHT_VISION(
            SuitPiece.HELMET, Material.ENDER_EYE, "suit.module.night-vision.name", "suit.module.night-vision.stages"),
    SCANNER(SuitPiece.HELMET, Material.SPYGLASS, "suit.module.scanner.name", "suit.module.scanner.levels"),
    AIR(SuitPiece.HELMET, Material.GLASS_BOTTLE, "suit.module.air.name", "suit.module.air.levels"),
    BACKPACK(SuitPiece.CHESTPLATE, Material.BUNDLE, "suit.module.backpack.name", "suit.module.backpack.levels"),
    JETPACK(SuitPiece.CHESTPLATE, Material.FIREWORK_ROCKET, "suit.module.jetpack.name", "suit.module.jetpack.levels"),
    SHIELD(SuitPiece.CHESTPLATE, Material.SHIELD, "suit.module.shield.name", "suit.module.shield.levels"),
    SPEED(SuitPiece.LEGGINGS, Material.SUGAR, "suit.module.speed.name", "suit.module.speed.levels"),
    MINING(SuitPiece.LEGGINGS, Material.DIAMOND_PICKAXE, "suit.module.mining.name", "suit.module.mining.levels"),
    SWIMMING(SuitPiece.LEGGINGS, Material.HEART_OF_THE_SEA, "suit.module.swimming.name", "suit.module.swimming.levels"),
    JUMP_JETS(SuitPiece.BOOTS, Material.RABBIT_FOOT, "suit.module.jump-jets.name", "suit.module.jump-jets.levels"),
    SOFT_LANDING(SuitPiece.BOOTS, Material.FEATHER, "suit.module.soft-landing.name", "suit.module.soft-landing.levels"),
    MAGNET(SuitPiece.BOOTS, Material.LODESTONE, "suit.module.magnet.name", "suit.module.magnet.levels");

    public static final int MAX_LEVEL = 3;

    /** There are not more for any part. */
    public static final int MAX_SLOTS = 3;

    private static final List<String> NUMERALS = List.of("I", "II", "III");

    private final SuitPiece piece;

    /** In menus. */
    private final Material icon;

    private final String nameKey;

    /** One line for each level. */
    private final String levelsKey;

    SuitModule(SuitPiece piece, Material icon, String nameKey, String levelsKey) {
        this.piece = piece;
        this.icon = icon;
        this.nameKey = nameKey;
        this.levelsKey = levelsKey;
    }

    /** In files, commands and items. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<SuitModule> find(String id) {
        return Arrays.stream(values())
                .filter(module -> module.id().equalsIgnoreCase(id))
                .findFirst();
    }

    public static List<SuitModule> of(SuitPiece piece) {
        return Arrays.stream(values()).filter(module -> module.piece == piece).toList();
    }

    public SuitPiece piece() {
        return this.piece;
    }

    public Material icon() {
        return this.icon;
    }

    public String nameKey() {
        return this.nameKey;
    }

    public String levelsKey() {
        return this.levelsKey;
    }

    /** The first resource pack with its picture; empty for those that came with the modules. */
    public Optional<Version> since() {
        return this == SWIMMING ? Optional.of(Version.of(7, 2, 0)) : Optional.empty();
    }

    public static String numeral(int level) {
        return NUMERALS.get(level - 1);
    }

    /** A backpack holds things and the scanner waits to be used: only the others can be switched off. */
    public boolean isSwitchable() {
        return this != BACKPACK && this != SCANNER;
    }
}
