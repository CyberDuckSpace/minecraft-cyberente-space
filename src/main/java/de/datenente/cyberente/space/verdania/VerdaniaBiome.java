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
package de.datenente.cyberente.space.verdania;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;

/** The biomes of Verdania. Sky, fog and water come from the datapack in {@code src/main/resources/moon-datapack}. */
enum VerdaniaBiome {
    /** High trees with lights in their crowns. */
    JUNGLE("verdania_jungle", Material.GRASS_BLOCK),
    /** Moss and giant glowing mushrooms in the mist. */
    GROVE("verdania_grove", Material.MOSS_BLOCK);

    private final NamespacedKey key;
    private final Material surface;

    VerdaniaBiome(String key, Material surface) {
        this.key = new NamespacedKey("cyberente", key);
        this.surface = surface;
    }

    NamespacedKey key() {
        return this.key;
    }

    /** The topmost block of dry ground. */
    Material surface() {
        return this.surface;
    }

    /** The registered biome; without the datapack one of the game that is as green. */
    Biome biome() {
        Biome biome =
                RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(this.key);
        return biome == null ? Biome.LUSH_CAVES : biome;
    }
}
