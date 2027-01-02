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
package de.datenente.cyberente.space.games;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** {@code /game}: all games, {@code /game <game> …}: one of them, {@code /game leave}: out of the one he is in. */
final class GameCommand extends Command implements TreeCommand {

    static final String PERMISSION = "cyberente.game";

    private static final String LEAVE = "leave";

    private final Messages messages;
    private final List<Game> games;
    private final GameMenu menu;
    private final Predicate<Player> waiting;

    /**
     * @param games more can be added until the commands are registered
     * @param waiting takes a player out of a round he waits for; false if he does not
     */
    GameCommand(Messages messages, List<Game> games, GameMenu menu, Predicate<Player> waiting) {
        super("game", messages.raw("command.game.description"), messages.raw("command.game.usage"), List.of());
        this.setPermission(PERMISSION);
        this.messages = messages;
        this.games = games;
        this.menu = menu;
        this.waiting = waiting;
    }

    /** Nobody sees it while all games are switched off. */
    @Override
    public boolean testPermissionSilent(@NotNull CommandSender target) {
        return super.testPermissionSilent(target)
                && this.games.stream().anyMatch(game -> game.command().testPermissionSilent(target));
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.testPermission(sender)) return true;
        Optional<Game> game = game(args);
        if (game.isPresent()) {
            return game.get().command().execute(sender, commandLabel + " " + args[0], rest(args));
        }
        if (!(sender instanceof Player player)) this.messages.send(sender, "common.player-only");
        else if (args.length == 0) this.menu.open(player);
        else if (args[0].equalsIgnoreCase(LEAVE)) leave(player);
        else this.messages.send(player, "common.usage", this.getUsage());
        return true;
    }

    private void leave(Player player) {
        if (this.waiting.test(player)) return;
        if (this.games.stream().noneMatch(game -> game.exit().test(player))) {
            this.messages.send(player, "game.not-in-one");
        }
    }

    private Optional<Game> game(String[] args) {
        if (args.length == 0) return Optional.empty();
        return this.games.stream()
                .filter(game -> game.word().equalsIgnoreCase(args[0]))
                .findFirst();
    }

    private static String[] rest(String[] args) {
        return Arrays.copyOfRange(args, 1, args.length);
    }

    @Override
    public @NotNull List<String> tabComplete(
            @NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        return game(args)
                .map(game -> game.command().tabComplete(sender, game.word(), rest(args)))
                .orElse(List.of());
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (Game game : this.games) {
            LiteralArgumentBuilder<CommandSourceStack> word = nodes.literal(game.word())
                    .requires(source -> game.command().testPermissionSilent(source.getSender()));
            if (game.command() instanceof TreeCommand tree) tree.arguments(word, nodes);
            root.then(word);
        }
        root.then(nodes.literal(LEAVE));
    }
}
