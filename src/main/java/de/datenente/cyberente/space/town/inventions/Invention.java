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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.space.town.goods.TownGood;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/** What Professor Zahnrad builds, and what he needs for it. The sums are in {@code docs/economy.md}. */
public enum Invention {
    FEATHER_UMBRELLA(
            Material.PHANTOM_MEMBRANE,
            good(TownGood.PILLOW, 6),
            good(TownGood.COPPER_SPRING, 6),
            good(TownGood.CLOCKWORK, 4),
            plain(Material.FEATHER, 16)),
    POND_BOOTS(
            Material.LEATHER_BOOTS,
            good(TownGood.BRASS_GEAR, 8),
            good(TownGood.COPPER_SPRING, 8),
            good(TownGood.CLOCKWORK, 2),
            plain(Material.LEATHER_BOOTS, 1),
            plain(Material.LILY_PAD, 8)),
    WIND_UP_DUCKLING(
            Material.FEATHER,
            good(TownGood.CLOCKWORK, 3),
            good(TownGood.BRASS_GEAR, 4),
            good(TownGood.COPPER_SPRING, 2),
            good(TownGood.PILLOW, 1),
            plain(Material.YELLOW_WOOL, 2)),
    QUACKOPHONE(
            Material.GOAT_HORN,
            good(TownGood.CLOCKWORK, 2),
            good(TownGood.BRASS_GEAR, 4),
            good(TownGood.COPPER_SPRING, 2),
            plain(Material.COPPER_INGOT, 8));

    private final Material material;
    private final List<Ingredient> ingredients;

    Invention(Material material, Ingredient... ingredients) {
        this.material = material;
        this.ingredients = List.of(ingredients);
    }

    /**
     * Something to bring: one of the goods of the town, or an item of Minecraft.
     *
     * @param material null for goods
     */
    public record Ingredient(
            @Nullable TownGood good, @Nullable Material material, int amount) {}

    private static Ingredient good(TownGood good, int amount) {
        return new Ingredient(good, null, amount);
    }

    private static Ingredient plain(Material material, int amount) {
        return new Ingredient(null, material, amount);
    }

    /** What it is without the resource pack. */
    Material material() {
        return this.material;
    }

    public List<Ingredient> ingredients() {
        return this.ingredients;
    }

    /** Never change it: the resource pack and the items of the players have it. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String nameKey() {
        return "town.invention." + textId() + ".name";
    }

    public String loreKey() {
        return "town.invention." + textId() + ".lore";
    }

    private String textId() {
        return id().replace('_', '-');
    }
}
