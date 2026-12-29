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
import de.datenente.cyberente.npc.Npcs;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /shop} opens the shop. {@code /shop npc}, as it was up to 0.2.10, says how shopkeepers are placed now. */
public final class ShopCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.shop";

    /** For the prices. */
    private static final String ADMIN_PERMISSION = "cyberente.shop.admin";

    private static final String RESET = "reset";
    private static final String CONFIRM = "confirm";
    private static final String NPC = "npc";
    private static final String CREATE = "create";
    private static final String REMOVE = "remove";

    private final ShopMenu menu;
    private final Consumer<CommandSender> reset;
    private final Messages messages;

    /** @param reset takes over the bundled {@code shop.json} and tells how it went */
    ShopCommand(ShopMenu menu, Consumer<CommandSender> reset, Messages messages) {
        super("shop", messages.raw("command.shop.description"), messages.raw("command.shop.usage"), List.of());
        this.setPermission(PERMISSION);
        this.menu = menu;
        this.reset = reset;
        this.messages = messages;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (args.length > 0 && args[0].equalsIgnoreCase(RESET) && sender.hasPermission(ADMIN_PERMISSION)) {
            reset(sender, args);
        } else if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
        } else if (args.length == 0) {
            this.menu.open(player);
        } else if (args[0].equalsIgnoreCase(NPC) && player.hasPermission(Npcs.PERMISSION)) {
            this.messages.send(player, "shop.npc.now-npc-command");
        } else {
            this.messages.send(player, "common.usage", this.getUsage());
        }
        return true;
    }

    /** Own prices are gone from the shop then, so it takes a second word. */
    private void reset(CommandSender sender, String[] args) {
        boolean isSure = args.length == 2 && args[1].equalsIgnoreCase(CONFIRM);
        if (isSure) this.reset.accept(sender);
        else this.messages.send(sender, "shop.reset.confirm");
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(NPC, Npcs.PERMISSION)
                        .then(nodes.literal(CREATE))
                        .then(nodes.literal(REMOVE)))
                .then(nodes.literal(RESET, ADMIN_PERMISSION).then(nodes.literal(CONFIRM)));
    }
}
