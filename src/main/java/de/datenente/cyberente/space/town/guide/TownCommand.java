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
package de.datenente.cyberente.space.town.guide;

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

/** {@code /town}: Fridolin's menu; {@code tour} starts the tour, {@code guide on|off} is about his greeting. */
final class TownCommand extends Command implements TreeCommand {

    private static final String PERMISSION = "cyberente.town";
    private static final String TOUR = "tour";
    private static final String GUIDE = "guide";
    private static final String ON = "on";
    private static final String OFF = "off";

    private final Messages messages;
    private final GuideMenu menu;
    private final TourGuide tours;

    TownCommand(Messages messages, GuideMenu menu, TourGuide tours) {
        super("town", messages.raw("command.town.description"), messages.raw("command.town.usage"), List.of());
        this.setPermission(PERMISSION);
        this.messages = messages;
        this.menu = menu;
        this.tours = tours;
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return true;
        }
        String part = args.length > 0 ? args[0] : "";
        String choice = args.length > 1 ? args[1] : "";
        if (part.equals(TOUR)) this.tours.start(player);
        else if (part.equals(GUIDE) && choice.equals(ON)) this.menu.choose(player, true);
        else if (part.equals(GUIDE) && choice.equals(OFF)) this.menu.choose(player, false);
        else this.menu.open(player);
        return true;
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(TOUR));
        root.then(nodes.choices(nodes.literal(GUIDE), List.of(ON, OFF), null));
    }
}
