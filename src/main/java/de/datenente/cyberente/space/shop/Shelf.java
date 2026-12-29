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

import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What one window of the shop shows: a group, or of its suits only those of one material.
 *
 * @param material null for the whole group
 */
record Shelf(ShopGroup group, @Nullable SuitMaterial material) {

    static Shelf of(ShopGroup group) {
        return new Shelf(group, null);
    }

    Shelf of(SuitMaterial only) {
        return new Shelf(this.group, only);
    }

    /** The suits a player chooses from first, the weakest in front; empty if there is nothing to choose. */
    List<SuitMaterial> materials(List<Goods> goods) {
        if (this.material != null) return List.of();
        List<SuitMaterial> materials = goods.stream()
                .flatMap(one -> materialOf(one).stream())
                .distinct()
                .sorted()
                .toList();
        return materials.size() > 1 ? materials : List.of();
    }

    /** What stands here itself, without what is behind {@link #materials}. */
    List<Goods> goods(List<Goods> goods) {
        if (this.material != null) return only(goods, this.material);
        return materials(goods).isEmpty()
                ? goods
                : goods.stream().filter(one -> materialOf(one).isEmpty()).toList();
    }

    static List<Goods> only(List<Goods> goods, SuitMaterial material) {
        return goods.stream()
                .filter(one -> materialOf(one).filter(material::equals).isPresent())
                .toList();
    }

    private static Optional<SuitMaterial> materialOf(Goods goods) {
        return SuitItems.materialOf(goods.item());
    }
}
