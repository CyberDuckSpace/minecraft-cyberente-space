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
package de.datenente.cyberente.space.suit;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /suit}: what the worn space suit can do, as menu and directly. */
public final class SuitCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.suit";

    private static final String BACKPACK = "backpack";
    private static final String SCAN = "scan";
    private static final String TOGGLE = "toggle";

    private final SuitMenu menu;
    private final Messages messages;

    SuitCommand(SuitMenu menu, Messages messages) {
        super("suit", messages.raw("command.suit.description"), messages.raw("command.suit.usage"), List.of());
        this.setPermission(PERMISSION);
        this.menu = menu;
        this.messages = messages;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "" -> this.menu.open(player);
            case BACKPACK -> this.menu.openBackpack(player);
            case SCAN -> this.menu.scan(player);
            case TOGGLE -> toggle(player, args.length < 2 ? "" : args[1]);
            default -> this.messages.send(player, "common.usage", this.getUsage());
        }
        return true;
    }

    private void toggle(Player player, String id) {
        Optional<SuitModule> module = SuitModule.find(id);
        if (module.isPresent()) this.menu.toggle(player, module.get());
        else this.messages.send(player, "common.usage", this.getUsage());
    }

    private List<String> modules(CommandSender sender) {
        return sender instanceof Player player ? this.menu.switchable(player) : List.of();
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(BACKPACK))
                .then(nodes.literal(SCAN))
                .then(nodes.literal(TOGGLE).then(nodes.text("module", (sender, args) -> modules(sender))));
    }
}
