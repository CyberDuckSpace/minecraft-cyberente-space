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
package de.datenente.cyberente.space.recipes;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.commands.brigadier.TreeCommand;
import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.rounds.RoundsEntrance;
import de.datenente.cyberente.utils.Message;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

/**
 * {@code /game recipes}: to the world with random recipes, {@code list}: what the player has found out there. Below {@code admin} OPs
 * switch random recipes on and off. {@code /recipes} from before shows the list at once and knows the words of the admins without
 * {@code admin}.
 */
public final class RecipesCommand extends Command implements TreeCommand {

    public static final String PERMISSION = "cyberente.recipes";

    public static final String ADMIN_PERMISSION = "cyberente.recipes.admin";

    private static final String NAME = "recipes";
    private static final String LIST = "list";
    private static final String ADMIN = "admin";
    static final String RESHUFFLE = "reshuffle";
    static final String DISABLE = "disable";

    static final int ENTRIES_PER_PAGE = 10;

    /** Highest page number the client accepts; a page beyond the last shows the last. */
    static final int MAX_PAGE = 1000;

    /**
     * What only {@code /game recipes} has.
     *
     * @param enter brings a player there
     */
    record Entrance(Consumer<Player> enter, RoundsEntrance rounds) {}

    private final RandomRecipes recipes;
    private final RecipeDiscoveries discoveries;
    private final RecipeShuffle shuffle;
    private final Messages messages;

    /** What the command does without a word; null for the one from before. */
    private final @Nullable Entrance entrance;

    private RecipesCommand(
            RandomRecipes recipes,
            RecipeDiscoveries discoveries,
            RecipeShuffle shuffle,
            Messages messages,
            @Nullable Entrance entrance) {
        super(
                NAME,
                messages.raw("command.game-recipes.description"),
                messages.raw("command.game-recipes.words"),
                List.of());
        this.setPermission(PERMISSION);
        this.recipes = recipes;
        this.discoveries = discoveries;
        this.shuffle = shuffle;
        this.messages = messages;
        this.entrance = entrance;
    }

    /** {@code /game recipes}. */
    static RecipesCommand of(
            RandomRecipes recipes,
            RecipeDiscoveries discoveries,
            RecipeShuffle shuffle,
            Messages messages,
            Entrance entrance) {
        return new RecipesCommand(recipes, discoveries, shuffle, messages, entrance);
    }

    /** {@code /recipes}. */
    RecipesCommand fromBefore() {
        return new RecipesCommand(this.recipes, this.discoveries, this.shuffle, this.messages, null);
    }

    /** Nobody sees the command while random recipes are switched off. */
    @Override
    public boolean testPermissionSilent(@NotNull CommandSender target) {
        return this.recipes.isEnabled() && super.testPermissionSilent(target);
    }

    @Override
    public boolean execute(
            @NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!this.recipes.isEnabled()) {
            this.messages.send(sender, "recipes.switched-off");
            return true;
        }
        if (!this.testPermission(sender)) return true;
        String word = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (this.entrance == null) {
            if (!admin(sender, args)) list(sender, word.isEmpty() ? "1" : word);
        } else if (word.isEmpty()) {
            enter(sender, this.entrance);
        } else if (word.equals(LIST)) {
            list(sender, args.length == 1 ? "1" : args[1]);
        } else if (!openRounds(sender, this.entrance, args) && (!word.equals(ADMIN) || !admin(sender, rest(args)))) {
            usage(sender);
        }
        return true;
    }

    private void enter(CommandSender sender, Entrance entrance) {
        if (sender instanceof Player player) entrance.enter().accept(player);
        else this.messages.send(sender, "common.player-only");
    }

    private static boolean openRounds(CommandSender sender, Entrance entrance, String[] args) {
        return sender instanceof Player player && entrance.rounds().open(player, args);
    }

    /** @return false if it is no word of the admins */
    private boolean admin(CommandSender sender, String[] args) {
        String word = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (word) {
            case RESHUFFLE -> reshuffle(sender, args);
            case DISABLE -> disable(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static String[] rest(String[] args) {
        return Arrays.copyOfRange(args, 1, args.length);
    }

    private void usage(CommandSender sender) {
        this.messages.send(sender, "common.usage", this.getUsage());
    }

    // region Discoveries
    private void list(CommandSender sender, String pageText) {
        if (!(sender instanceof Player player)) {
            this.messages.send(sender, "common.player-only");
            return;
        }
        OptionalLong wanted = number(pageText);
        if (wanted.isEmpty()) {
            usage(sender);
            return;
        }
        RandomRecipeMapping mapping = this.recipes.mapping(player.getWorld()).orElse(null);
        if (mapping == null) {
            this.messages.send(player, "recipes.normal-world");
            return;
        }
        String world = player.getWorld().getName();
        List<RecipeDiscoveries.Discovery> found = this.discoveries.of(player, world, mapping);
        if (found.isEmpty()) {
            this.messages.send(player, "recipes.none");
            return;
        }
        int pages = pages(found.size());
        int page = (int) Math.clamp(wanted.getAsLong(), 1, pages);
        player.sendMessage(new ChatList(this.messages)
                .title(this.messages.text("recipes.header", found.size(), mapping.size(), page, pages)));
        found.stream()
                .skip((long) (page - 1) * ENTRIES_PER_PAGE)
                .limit(ENTRIES_PER_PAGE)
                .forEach(discovery -> {
                    Component original =
                            Component.translatable(discovery.original().translationKey());
                    Component result = Component.translatable(discovery.result().translationKey());
                    this.messages.send(player, "recipes.entry", original, result);
                });
        if (page < pages) this.messages.send(player, "recipes.more-list", page + 1);
    }

    static int pages(int entries) {
        return Math.max(1, Math.ceilDiv(entries, ENTRIES_PER_PAGE));
    }

    static OptionalLong number(String text) {
        try {
            return OptionalLong.of(Long.parseLong(text));
        } catch (NumberFormatException ex) {
            return OptionalLong.empty();
        }
    }
    // endregion

    // region Admin
    private void reshuffle(CommandSender sender, String[] args) {
        if (denyAdmin(sender)) return;
        if (args.length < 2 || args.length > 3) {
            this.messages.send(sender, "common.usage", this.messages.raw("command.game-recipes.usage-admin"));
            return;
        }
        String world = args[1].toLowerCase(Locale.ROOT);
        OptionalLong seed = args.length == 3
                ? number(args[2])
                : OptionalLong.of(ThreadLocalRandom.current().nextLong());
        if (seed.isEmpty()) {
            this.messages.send(sender, "common.usage", this.messages.raw("command.game-recipes.usage-admin"));
            return;
        }
        String key = switch (this.shuffle.shuffle(world, seed.getAsLong())) {
            case DONE -> "recipes.shuffled";
            case UNKNOWN_WORLD -> "recipes.no-such-world";
            case TAKEN_WORLD -> "recipes.taken-world";
            case NOT_SEPARATE -> "recipes.not-separate";
        };
        this.messages.send(sender, key, world);
    }

    private void disable(CommandSender sender, String[] args) {
        if (denyAdmin(sender)) return;
        if (args.length != 2) {
            this.messages.send(sender, "common.usage", this.messages.raw("command.game-recipes.usage-admin"));
            return;
        }
        String world = args[1].toLowerCase(Locale.ROOT);
        boolean isDone = this.shuffle.disable(world) == RecipeShuffle.Result.DONE;
        String key = isDone ? "recipes.disabled" : "recipes.no-such-world";
        this.messages.send(sender, key, world);
    }

    private boolean denyAdmin(CommandSender sender) {
        if (sender.hasPermission(ADMIN_PERMISSION)) return false;
        this.messages.send(sender, "common.no-permission");
        return true;
    }
    // endregion

    @Override
    public @NotNull List<String> tabComplete(
            @NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        // Everything else is suggested word by word; the world is the last one
        boolean isBelowAdmin = args.length > 0 && args[0].equalsIgnoreCase(ADMIN);
        String[] words = isBelowAdmin ? rest(args) : args;
        if (words.length != 2 || !sender.hasPermission(ADMIN_PERMISSION)) return List.of();
        return Message.filter(this.recipes.worlds(), words[1]);
    }

    @Override
    public void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        if (this.entrance == null) {
            root.then(nodes.integer("seite", 1, MAX_PAGE));
            addAdmin(root, nodes);
            return;
        }
        root.then(nodes.literal(LIST).then(nodes.integer("seite", 1, MAX_PAGE)));
        LiteralArgumentBuilder<CommandSourceStack> admin = nodes.literal(ADMIN, ADMIN_PERMISSION);
        addAdmin(admin, nodes);
        root.then(admin);
        this.entrance.rounds().addTo(root, nodes);
    }

    private static void addAdmin(LiteralArgumentBuilder<CommandSourceStack> parent, Nodes nodes) {
        parent.then(nodes.literal(RESHUFFLE, ADMIN_PERMISSION).then(nodes.rest("argumente")));
        parent.then(nodes.literal(DISABLE, ADMIN_PERMISSION).then(nodes.rest("welt")));
    }
}
