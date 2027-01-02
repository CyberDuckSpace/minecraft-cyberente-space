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
package de.datenente.cyberente.space.lucky;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedCommand;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.games.EnterCommand;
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
import de.datenente.cyberente.space.worlds.SpawnReturn;
import de.datenente.cyberente.travel.TravelFade;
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
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the Lucky Block islands together. The type of their world is registered with the other worlds. */
public final class LuckyModule {

    /** The worlds of {@code worlds.json} are there by then; those that come later are noticed anyway. */
    private static final long MODE_DELAY_TICKS = 2;

    /**
     * @param look of the blocks, the same as in the generator
     * @param isInPack whether the players get a pack with the skin of Felix
     * @param home where players go who leave, asked on the global region
     */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            BuildMode buildMode,
            TravelFade fade,
            GamesModule games,
            LuckyLook look,
            BooleanSupplier isInPack,
            Supplier<Location> home) {}

    /** Never change it: placed NPCs would lose what they do. */
    private static final String WORD = "lucky";

    private static final String PERMISSION = "cyberente.lucky";

    /** Felix stands in front of the violet panel. */
    private static final int PLACE = 0;

    private LuckyModule() {}

    /** Adds the islands to the games. */
    public static void start(Services services) {
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        BooleanSupplier enabled = services.features().when(Feature.LUCKY_ISLANDS);
        CyberEnteCore core = services.core();
        MinigameMode mode = LuckyMode.create(
                services.plugin().getLogger(), core.getPlayModes(), core.getWorldsConfig(), messages.raw("lucky.mode"));
        mode.start();
        LuckyRefill refill = new LuckyRefill(scheduler, enabled, System::currentTimeMillis, services.look());
        LuckyItem item = new LuckyItem(messages, services.look());
        core.getExtraItems().add("lucky_block", enabled, item::create);
        LuckyRounds goals = new LuckyRounds(messages);
        LuckyVisits visits = new LuckyVisits(messages, new SpawnReturn(scheduler), goals::lost);
        if (core.getPlatform().isFolia()) listen(services.plugin(), new FoliaRespawns(scheduler, visits::follow));
        LuckyPhysics.Start physics = new LuckyPhysics.Start(services.plugin());
        List.of(
                        mode,
                        physics,
                        new LuckyBlocks(
                                scheduler, messages, services.buildMode(), enabled, mode, refill, item, goals::opened),
                        new LuckyPlacing(services.buildMode()),
                        new StartGuard(services.buildMode()),
                        visits)
                .forEach(listener -> listen(services.plugin(), listener));
        scheduler.runGlobalLater(mode::addLoaded, MODE_DELAY_TICKS);
        scheduler.runGlobalLater(physics::lookAtAll, MODE_DELAY_TICKS);
        refill.start();
        MinigameJourney journey = new MinigameJourney(
                scheduler,
                messages,
                services.fade(),
                services.home(),
                new Islands(messages.text("lucky.name"), enabled, mode));
        Component name = messages.text("lucky.name");
        RoundsEntrance rounds =
                services.games().rounds().add(new MinigameRounds(name, PERMISSION, mode, journey, goals.goals(), true));
        Game game = new Game(
                new SwitchedCommand(new EnterCommand(WORD, PERMISSION, messages, journey::enter, rounds), enabled),
                name,
                messages.text("lucky.hint"),
                Material.MAGENTA_GLAZED_TERRACOTTA,
                journey::isOpen,
                journey::enter,
                journey::leave);
        NpcPerson felix = new NpcPerson(
                NpcSkin.FELIX,
                NpcMarker.LUCKY,
                messages.text("lucky.npc.name"),
                messages.text("lucky.npc.description"),
                player -> messages.text("lucky.npc.greeting", player.getName()),
                services.isInPack());
        services.games().add(game, felix, PLACE);
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** The first world with islands and inventories of its own, if they are switched on. */
    private record Islands(Component name, BooleanSupplier enabled, MinigameMode mode)
            implements MinigameJourney.Destination {

        @Override
        public boolean isHere(World world) {
            return LuckyGenerator.hasIslands(world);
        }

        @Override
        public Optional<World> world() {
            if (!this.enabled.getAsBoolean()) return Optional.empty();
            return Bukkit.getWorlds().stream()
                    .filter(world -> LuckyGenerator.hasIslands(world) && this.mode.isIn(world))
                    .findFirst();
        }

        @Override
        public CompletableFuture<Location> arrival(Player player, World world) {
            return CompletableFuture.completedFuture(StartIsland.arrival(world));
        }
    }
}
