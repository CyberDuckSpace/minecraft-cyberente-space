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

import de.datenente.cyberente.space.combat.RegionRay;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Effect;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.util.BlockVector;
import org.bukkit.util.BoundingBox;

/**
 * Breaks blocks as if the player did it by hand: each one has its own {@code BlockBreakEvent}, and what cancels that keeps the
 * block. Everything on the region of the player.
 */
final class BlockMiner {

    /** The block a player has started with, and its side. */
    private record Aim(Block block, BlockFace face) {}

    private final Map<UUID, Aim> aims = new ConcurrentHashMap<>();

    /** Who is mining the blocks around one right now: these do not take others with them. */
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    void aim(Player player, Block block, BlockFace face) {
        this.aims.put(player.getUniqueId(), new Aim(block, face));
    }

    void forget(Player player) {
        this.aims.remove(player.getUniqueId());
    }

    /**
     * For what mines from far away.
     *
     * @return false if it stays
     */
    boolean mine(Player player, Block block, BlockFace face) {
        aim(player, block, face);
        boolean isBroken = MiningRules.isReachable(player, block) && breakVisibly(player, block);
        forget(player);
        return isBroken;
    }

    /** Whether the blocks that break right now are those around another one. */
    boolean isTakingAlong(Player player) {
        return this.busy.contains(player.getUniqueId());
    }

    /**
     * While this block breaks and nobody is against it.
     *
     * @param blocks how many break together
     */
    void takeAlong(Player player, Block block, int blocks) {
        UUID id = player.getUniqueId();
        if (this.busy.contains(id)) return;
        Aim aim = this.aims.remove(id);
        if (aim == null || !aim.block().equals(block) || player.isSneaking()) return;
        double hardest = MiningRules.hardness(block);
        this.busy.add(id);
        try {
            for (BlockVector step : MiningArea.around(aim.face(), blocks)) {
                Block other = block.getRelative(step.getBlockX(), step.getBlockY(), step.getBlockZ());
                if (RegionRay.isHere(other.getWorld(), BoundingBox.of(other))
                        && MiningRules.isReachable(player, other)
                        && MiningRules.isMinedAlong(
                                other, hardest, player.getInventory().getItemInMainHand())) {
                    breakVisibly(player, other);
                }
            }
        } finally {
            this.busy.remove(id);
        }
    }

    /** The game shows it to everybody else: it expects that the client of the player did it. */
    private static boolean breakVisibly(Player player, Block block) {
        Material type = block.getType();
        if (!player.breakBlock(block)) return false;
        player.playEffect(block.getLocation(), Effect.STEP_SOUND, type);
        return true;
    }
}
