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
package de.datenente.cyberente.space.build;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.bases.BaseAdmin;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /bases admin setup}, also {@code build}: builds like {@code /build}, with the items that set up a base. */
public final class SetupAdmin implements BaseAdmin {

    private static final List<String> WORDS = List.of("setup", "build");

    private final BuildThings things;
    private final Messages messages;

    public SetupAdmin(BuildThings things, Messages messages) {
        this.things = things;
        this.messages = messages;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> arguments(Nodes nodes) {
        return WORDS.stream()
                .map(word -> nodes.literal(word, BuildMode.PERMISSION))
                .toList();
    }

    @Override
    public boolean run(CommandSender sender, List<String> words) {
        if (words.isEmpty() || !WORDS.contains(words.getFirst())) return false;
        if (!sender.hasPermission(BuildMode.PERMISSION)) this.messages.send(sender, "common.no-permission");
        else if (sender instanceof Player player) this.things.toggle(player, true);
        else this.messages.send(sender, "common.player-only");
        return true;
    }
}
