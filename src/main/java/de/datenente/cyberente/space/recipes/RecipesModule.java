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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.games.Game;
import de.datenente.cyberente.space.games.GamesModule;
import de.datenente.cyberente.space.modes.MinigameJourney;
import de.datenente.cyberente.space.modes.MinigameMode;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.rounds.MinigameRounds;
import de.datenente.cyberente.space.rounds.RoundsEntrance;
import de.datenente.cyberente.space.worlds.FoliaRespawns;
import de.datenente.cyberente.travel.TravelFade;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the worlds with random recipes together: their mode, the recipes of the week and the way there. */
public final class RecipesModule {

    /** The first tick comes after the start: all plugins have added their recipes, and the worlds are there. */
    private static final long START_DELAY_TICKS = 2;

    /** Tilda stands in front of the panel with the splashes of paint. */
    private static final int PLACE = 1;

    /**
     * @param isInPack whether the players get a pack with the skin of Tilda
     * @param home where players go who leave, asked on the global region
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            TravelFade fade,
            GamesModule games,
            BooleanSupplier isInPack,
            Supplier<Location> home) {}

    private final Command command;

    public RecipesModule(Services services) {
        JavaPlugin plugin = services.plugin();
        CyberEnteCore core = services.core();
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        BooleanSupplier enabled = services.features().when(Feature.RECIPES);
        RecipeMode mode = new RecipeMode(
                plugin.getLogger(), core.getPlayModes(), core.getWorldsConfig(), messages.raw("recipes.mode"));
        mode.start();
        RecipeCalendar calendar = new RecipeCalendar(Clock.systemDefaultZone());
        RandomRecipes recipes =
                new RandomRecipes(plugin.getLogger(), core.getWorldsConfig(), mode.worlds()::isIn, calendar, enabled);
        RecipeDiscoveries discoveries = new RecipeDiscoveries();
        RecipeNews news = new RecipeNews(recipes, discoveries, mode.worlds(), messages);
        RecipeRounds goals = new RecipeRounds(scheduler, messages, recipes, discoveries);
        RecipeStay stay = new RecipeStay(scheduler, mode.worlds());
        List.of(mode.worlds(), new RandomRecipeListener(recipes, discoveries, news, goals), news, stay)
                .forEach(listener -> listen(plugin, listener));
        if (core.getPlatform().isFolia()) listen(plugin, new FoliaRespawns(scheduler, stay::follow));
        scheduler.runGlobalLater(
                () -> {
                    mode.worlds().addLoaded();
                    recipes.load(plugin.getServer().recipeIterator());
                },
                START_DELAY_TICKS);
        RecipeShuffle shuffle = new RecipeShuffle(
                plugin.getLogger(), scheduler, core.getWorldsConfig(), mode, calendar, recipes, news::changed);
        shuffle.start();
        MinigameJourney journey = new MinigameJourney(
                scheduler,
                messages,
                services.fade(),
                services.home(),
                new Destination(messages.text("recipes.name"), recipes, mode.worlds(), stay));
        RoundsEntrance rounds = services.games()
                .rounds()
                .add(new MinigameRounds(
                        messages.text("recipes.name"),
                        RecipesCommand.PERMISSION,
                        mode.worlds(),
                        journey,
                        goals.goals(),
                        false));
        RecipesCommand own = RecipesCommand.of(
                recipes, discoveries, shuffle, messages, new RecipesCommand.Entrance(journey::enter, rounds));
        this.command = new SwitchedCommand(own.fromBefore(), enabled);
        add(services, new SwitchedCommand(own, enabled), journey);
    }

    /** With Tilda, who leads to it. */
    private static void add(Services services, Command command, MinigameJourney journey) {
        Messages messages = services.messages();
        Game game = new Game(
                command,
                messages.text("recipes.name"),
                messages.text("recipes.hint"),
                Material.CRAFTING_TABLE,
                journey::isOpen,
                journey::enter,
                journey::leave);
        NpcPerson tilda = new NpcPerson(
                NpcSkin.TILDA,
                NpcMarker.RECIPES,
                messages.text("recipes.npc.name"),
                messages.text("recipes.npc.description"),
                player -> messages.text("recipes.npc.greeting", player.getName()),
                services.isInPack());
        services.games().add(game, tilda, PLACE);
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** The world where somebody was last, otherwise the first one. */
    private record Destination(Component name, RandomRecipes recipes, MinigameMode mode, RecipeStay stay)
            implements MinigameJourney.Destination {

        @Override
        public boolean isHere(World world) {
            return this.mode.isIn(world);
        }

        @Override
        public Optional<World> world() {
            return Bukkit.getWorlds().stream()
                    .filter(world -> this.recipes.isRandom(world.getName()))
                    .findFirst();
        }

        @Override
        public CompletableFuture<Location> arrival(Player player, World world) {
            return this.stay.arrival(player, world);
        }
    }

    /** {@code /recipes}, as it was before there was {@code /game recipes}. */
    public Command command() {
        return this.command;
    }
}
