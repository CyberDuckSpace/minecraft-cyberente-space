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
package de.datenente.cyberente.space.storage;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseAdmin;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /bases admin chest}: says which base the chest an admin looks at belongs to. */
final class ChestAdmin implements BaseAdmin {

    private static final String CHEST = "chest";
    private static final String ASSIGN = "assign";
    private static final String RELEASE = "release";

    /** How far away the chest can be, in blocks. */
    private static final int REACH = 6;

    private final Messages messages;
    private final StationBases bases;
    private final StorageChests chests;

    ChestAdmin(Messages messages, StationBases bases, StorageChests chests) {
        this.messages = messages;
        this.bases = bases;
        this.chests = chests;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> arguments(Nodes nodes) {
        return List.of(nodes.literal(CHEST)
                .then(nodes.literal(ASSIGN).then(nodes.word("base", sender -> this.bases.names())))
                .then(nodes.literal(RELEASE)));
    }

    @Override
    public boolean run(CommandSender sender, List<String> words) {
        if (words.isEmpty() || !words.getFirst().equals(CHEST)) return false;
        boolean isAssigning = words.size() == 3 && words.subList(0, 2).equals(List.of(CHEST, ASSIGN));
        if (!isAssigning && !words.equals(List.of(CHEST, RELEASE))) {
            this.messages.send(sender, "storage.chest.usage");
        } else if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
        } else {
            Block chest = player.getTargetBlockExact(REACH);
            if (chest == null || !StorageChests.isPossible(chest)) this.messages.send(player, "storage.chest.none");
            else if (isAssigning) assign(player, chest, words.getLast());
            else release(player, chest);
        }
        return true;
    }

    private void assign(Player player, Block block, String name) {
        this.bases
                .named(name, player.getWorld())
                .ifPresentOrElse(
                        base -> assign(player, block, base), () -> this.messages.send(player, "base.unknown", name));
    }

    void assign(Player player, Block block, StationBase base) {
        if (block.getState(false) instanceof Chest chest
                && !chest.getInventory().isEmpty()) {
            this.messages.send(player, "storage.chest.not-empty");
            return;
        }
        this.chests.assign(block, base);
        if (block.getType() == Material.ENDER_CHEST) this.messages.send(player, "storage.chest.assigned-all");
        else this.messages.send(player, "storage.chest.assigned", base.name());
    }

    /** For the base around it, or an ordinary chest again. */
    void toggle(Player player, Block block) {
        if (this.chests.isAssigned(block)) release(player, block);
        else baseAround(player, block).ifPresent(base -> assign(player, block, base));
    }

    /** The admin hears if there is none. */
    Optional<StationBase> baseAround(Player player, Block block) {
        Optional<StationBase> base = this.bases.around(block);
        if (base.isEmpty()) this.messages.send(player, "build.no-base");
        return base;
    }

    private void release(Player player, Block block) {
        if (!this.chests.isAssigned(block)) {
            this.messages.send(player, "storage.chest.not-assigned");
            return;
        }
        this.chests.release(block);
        this.messages.send(player, "storage.chest.released");
    }
}
