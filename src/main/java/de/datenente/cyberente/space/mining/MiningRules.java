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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.space.battery.charging.ChargingPad;
import de.datenente.cyberente.space.combat.SpawnProtection;
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** What the mining tools leave alone. Protected places are up to those who protect them: they cancel the event of each block. */
final class MiningRules {

    private MiningRules() {}

    /** Nothing unbreakable, nothing with a content, and no devices of this plugin. On the region of the block. */
    static boolean allows(Block block) {
        Material type = block.getType();
        if (type.isAir() || block.isLiquid() || type.getHardness() < 0) return false;
        return !(block.getState(false) instanceof TileState)
                && !AirBlock.isDuct(block)
                && !BenchBlock.isBench(block)
                && !ChargingPad.isPad(block);
    }

    /** What the game checks before a player mines by hand; it does not when a plugin breaks a block for them. */
    static boolean isReachable(Player player, Block block) {
        Location place = block.getLocation();
        return block.getWorld().getWorldBorder().isInside(place.toCenterLocation())
                && (player.isOp() || !SpawnProtection.covers(place));
    }

    /**
     * Whether it is mined together with the block that was hit: stone and earth that drop something, nothing somebody would
     * miss, like glass or lamps.
     */
    static boolean isMinedAlong(Block block, double hardest, ItemStack tool) {
        if (!allows(block)) return false;
        BlockData mined = PlanetOre.mined(block);
        Material type = mined.getMaterial();
        return type.getHardness() <= hardest
                && (Tag.MINEABLE_PICKAXE.isTagged(type) || Tag.MINEABLE_SHOVEL.isTagged(type))
                && (!mined.requiresCorrectToolForDrops() || mined.isPreferredTool(tool));
    }

    /** The ores of the planets are as hard as others, although their blocks are soft. */
    static double hardness(Block block) {
        return PlanetOre.mined(block).getMaterial().getHardness();
    }
}
