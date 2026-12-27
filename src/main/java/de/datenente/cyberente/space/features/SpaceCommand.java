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
package de.datenente.cyberente.space.features;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.switches.SwitchCommands;
import de.datenente.cyberente.switches.SwitchLinks;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** {@code /space}: lists the features and switches them on and off while the server runs. */
public final class SpaceCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.space.features";

    /** Section of its texts in {@code messages.json}. */
    public static final String TEXTS = "space";

    static final String NAME = "space";

    private final SwitchCommands<Feature> switches;

    /** @param links the list of CyberEnte points here and this one there */
    public SpaceCommand(
            Features features, TaskScheduler scheduler, Messages messages, Logger logger, SwitchLinks links) {
        super(NAME, messages.raw("command.space.description"), messages.raw("command.space.usage"), List.of());
        this.setPermission(PERMISSION);
        this.switches = new SwitchCommands<>(
                features, scheduler, messages, logger, TEXTS, links, new SwitchLinks.Link(NAME, PERMISSION, "Space"));
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (this.testPermission(sender)) this.switches.execute(sender, List.of(args));
        return true;
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        this.switches.arguments(root, nodes);
    }
}
