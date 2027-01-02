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
package de.datenente.cyberente.space.race;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.race.room.RaceSettings;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.run.Races;
import de.datenente.cyberente.space.rooms.Room;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /game race [join <player>|leave|reset]}; {@code /race} from before does the same. */
final class RaceCommand extends Command implements TreeCommand {

    static final String PERMISSION = "cyberente.race";

    private static final String JOIN = "join";
    private static final String LEAVE = "leave";
    private static final String RESET = "reset";

    private final RaceMenu menu;
    private final WaitingRoom<RaceSettings> waiting;
    private final Races<RaceSettings> races;
    private final Messages messages;

    RaceCommand(RaceMenu menu, WaitingRoom<RaceSettings> waiting, Races<RaceSettings> races, Messages messages) {
        super("race", messages.raw("command.race.description"), messages.raw("command.game-race.usage"), List.of());
        this.setPermission(PERMISSION);
        this.menu = menu;
        this.waiting = waiting;
        this.races = races;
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
        if (args.length == 0) {
            this.menu.open(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case JOIN -> join(player, args);
            case LEAVE -> {
                if (!leave(player)) none(player);
            }
            case RESET -> {
                if (!this.races.reset(player)) none(player);
            }
            default -> this.messages.send(player, "common.usage", this.getUsage());
        }
        return true;
    }

    /** Out of the race or the waiting room; false if the player is in neither. On the player's thread. */
    boolean leave(Player player) {
        return this.races.leave(player) || this.waiting.leave(player);
    }

    private void none(Player player) {
        this.messages.send(player, "race.none");
    }

    private void join(Player player, String[] args) {
        if (args.length < 2) {
            this.menu.open(player);
            return;
        }
        Optional<Room<RaceSettings>> room = Optional.ofNullable(Bukkit.getPlayerExact(args[1]))
                .flatMap(host -> this.waiting.rooms().of(host.getUniqueId()));
        if (room.isEmpty()) this.messages.send(player, "race.room.gone");
        else if (this.waiting.join(player, room.get().id())) this.menu.open(player);
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        root.then(nodes.literal(JOIN).then(nodes.player("player")))
                .then(nodes.literal(LEAVE))
                .then(nodes.literal(RESET));
    }
}
