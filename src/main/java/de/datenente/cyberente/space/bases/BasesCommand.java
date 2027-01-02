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
package de.datenente.cyberente.space.bases;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** {@code /bases}: where the official bases are, and everything about one of them; see {@link BaseActions}. */
public final class BasesCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.bases";

    public static final String ADMIN_PERMISSION = "cyberente.bases.admin";

    /** No base is called like that. */
    static final String ADMIN = "admin";

    static final String NAME = "bases";
    private static final String SHORT_NAME = "base";
    private static final String BASE = "base";

    private final BaseActions actions;
    private final List<BaseAdmin> admins;
    private final Messages messages;

    BasesCommand(BaseActions actions, List<BaseAdmin> admins, Messages messages) {
        super(NAME, messages.raw("command.bases.about"), messages.raw("command.bases.menu.usage"), List.of(SHORT_NAME));
        this.setPermission(PERMISSION);
        this.actions = actions;
        this.admins = List.copyOf(admins);
        this.messages = messages;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (args.length == 0) {
            this.actions.list(sender);
            return true;
        }
        List<String> words = List.of(args);
        String base = words.getFirst();
        List<String> more = words.subList(1, words.size());
        if (!base.equals(ADMIN)) this.actions.run(sender, base, more);
        else if (!sender.hasPermission(ADMIN_PERMISSION)) this.messages.send(sender, "common.no-permission");
        else if (this.admins.stream().noneMatch(admin -> admin.run(sender, more))) {
            this.messages.send(sender, "base.own.usage");
            this.messages.send(sender, "storage.chest.usage");
            this.messages.send(sender, "build.usage");
        }
        return true;
    }

    /** For players one text, as the words depend on the base before them. */
    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        LiteralArgumentBuilder<CommandSourceStack> admin = nodes.literal(ADMIN, ADMIN_PERMISSION);
        this.admins.forEach(each -> each.arguments(nodes).forEach(admin::then));
        root.then(admin);
        root.then(nodes.text(BASE, this.actions::suggestions));
    }
}
