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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.space.npc.PackPictures.Picture;
import de.datenente.cyberente.updater.Version;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Material;

/**
 * Stands for a kind of goods in front of a group, and is none of the goods: {@code symbol:tools} as the icon in
 * {@code shop.json}, {@code cyberente:symbol/tools} in the resource pack.
 */
enum GroupSymbol {
    /** A backpack. */
    BASICS(Material.BUNDLE, "Grundausstattung", "bread"),
    /** Somebody in a suit. */
    SPACE_SUIT(Material.ARMOR_STAND, "Raumanzug", "suit_helmet"),
    /** A steering wheel. */
    VEHICLES(Material.MINECART, "Autos und Boote", "vehicle:classic"),
    /** The hook of a crane. */
    CARGO(Material.CHEST, "Frachtboxen", "cargo_box_large"),
    /** A planet. */
    SPACESHIPS(Material.ENDER_EYE, "Raumschiffe und Raumauto", "ship_scout"),
    /** A paper plane. */
    PLANES(Material.ELYTRA, "Flugzeuge", "plane_sport"),
    /** A gear. */
    TOOLS(Material.CRAFTING_TABLE, "Werkzeug", "iron_pickaxe"),
    /** A mountain with a tunnel. */
    MINING(Material.COBBLESTONE, "Mining", "mining_drill"),
    /** A target. */
    COMBAT(Material.TARGET, "Kampf", "laser_gun"),
    /** A bolt of lightning. */
    POWER(Material.LIGHTNING_ROD, "Strom", "energy_cell"),
    /** The head of a duck. */
    DUCK_MARKET(Material.LILY_PAD, "Entenmarkt", "water_lily_tea");

    /** In front of their names in the file. */
    private static final String PREFIX = "symbol:";

    private static final Version SINCE = Version.of(7, 2, 0);

    private final Material otherwise;
    private final String group;
    private final String formerIcon;

    /**
     * @param group the bundled group that has it
     * @param formerIcon what that group showed in files from before the symbols
     */
    GroupSymbol(Material otherwise, String group, String formerIcon) {
        this.otherwise = otherwise;
        this.group = group;
        this.formerIcon = formerIcon;
    }

    private String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    Picture picture() {
        return new Picture("symbol/" + word(), SINCE, this.otherwise);
    }

    /** As in the file. */
    String id() {
        return PREFIX + word();
    }

    /** Empty for the name of an item. */
    static Optional<GroupSymbol> of(String icon) {
        return all().filter(symbol -> symbol.id().equals(icon)).findFirst();
    }

    /** For a bundled group that still has the icon it once had. */
    static Optional<GroupSymbol> after(String group, String icon) {
        return all().filter(symbol -> symbol.group.equals(group) && symbol.formerIcon.equals(icon))
                .findFirst();
    }

    private static Stream<GroupSymbol> all() {
        return Arrays.stream(values());
    }
}
