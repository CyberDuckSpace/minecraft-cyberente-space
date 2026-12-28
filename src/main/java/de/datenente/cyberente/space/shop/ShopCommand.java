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

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /shop} opens the shop, {@code /shop npc create|remove} places more shopkeepers. */
public final class ShopCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.shop";
    public static final String NPC_PERMISSION = "cyberente.shop.npc";

    private static final String NPC = "npc";
    private static final String CREATE = "create";
    private static final String REMOVE = "remove";

    private final ShopMenu menu;
    private final Shopkeeper keeper;
    private final Messages messages;

    ShopCommand(ShopMenu menu, Shopkeeper keeper, Messages messages) {
        super("shop", messages.raw("command.shop.description"), messages.raw("command.shop.usage"), List.of());
        this.setPermission(PERMISSION);
        this.menu = menu;
        this.keeper = keeper;
        this.messages = messages;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
        } else if (args.length == 0) {
            this.menu.open(player);
        } else if (args.length == 2 && args[0].equalsIgnoreCase(NPC)) {
            npc(player, args[1]);
        } else {
            this.messages.send(player, "common.usage", this.getUsage());
        }
        return true;
    }

    private void npc(Player player, String action) {
        if (!player.hasPermission(NPC_PERMISSION)) {
            this.messages.send(player, "common.no-permission");
        } else if (action.equalsIgnoreCase(CREATE)) {
            this.keeper.place(player);
            this.messages.send(player, "shop.npc.created");
        } else if (action.equalsIgnoreCase(REMOVE)) {
            this.messages.send(player, this.keeper.remove(player) ? "shop.npc.removed" : "shop.npc.not-found");
        } else {
            this.messages.send(player, "common.usage", this.messages.raw("command.shop.usage-npc"));
        }
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(NPC, NPC_PERMISSION).then(nodes.literal(CREATE)).then(nodes.literal(REMOVE)));
    }
}
