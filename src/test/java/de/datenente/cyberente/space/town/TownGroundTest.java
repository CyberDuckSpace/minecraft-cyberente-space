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
package de.datenente.cyberente.space.town;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TownGroundTest {

    @ParameterizedTest
    @EnumSource(
            value = Material.class,
            names = {
                "GRASS_BLOCK",
                "DIRT",
                "SAND",
                "GRAVEL",
                "STONE",
                "COAL_ORE",
                "OAK_LOG",
                "BIRCH_LEAVES",
                "SHORT_GRASS",
                "SUNFLOWER",
                "WATER",
                "SNOW",
                "SUGAR_CANE",
                "BEE_NEST",
                "CAVE_AIR",
                "CLAY"
            })
    void theLandscapeIsUntouched(Material type) {
        assertTrue(TownGround.isUntouched(type));
    }

    @ParameterizedTest
    @EnumSource(
            value = Material.class,
            names = {
                "COBBLESTONE",
                "OAK_PLANKS",
                "STRIPPED_BIRCH_LOG",
                "OAK_WOOD",
                "CHEST",
                "HOPPER",
                "LADDER",
                "OAK_SIGN",
                "BLACK_BANNER",
                "SCAFFOLDING",
                "COPPER_BLOCK",
                "GOLD_BLOCK",
                "WHITE_WOOL",
                "GLASS",
                "NETHER_PORTAL",
                "OBSIDIAN",
                "DEEPSLATE_BRICKS",
                "CARROTS",
                "OAK_SAPLING",
                "PLAYER_HEAD",
                "WHITE_CONCRETE",
                "SPAWNER"
            })
    void whatSomebodyMadeIsNot(Material type) {
        assertFalse(TownGround.isUntouched(type));
    }

    /** Another town or its rest is never the ground of one. */
    @Test
    void theTownItselfIsBuilt() {
        Set<Material> town = TownBlueprint.create().blocks().values().stream()
                .map(block -> Material.matchMaterial(block.split("\\[")[0]))
                .collect(Collectors.toSet());
        assertTrue(town.stream().filter(type -> !TownGround.isUntouched(type)).count() > 80);
    }
}
