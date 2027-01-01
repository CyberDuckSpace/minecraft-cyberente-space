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
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.lobby.LobbyPlaces;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.worlds.FoliaRespawns;
import de.datenente.cyberente.space.worlds.SpawnReturn;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.command.Command;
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
            StationNpcs npcs,
            LuckyLook look,
            BooleanSupplier isInPack,
            Supplier<Location> home) {}

    private final Command command;

    public LuckyModule(Services services) {
        TaskScheduler scheduler = services.scheduler();
        Messages messages = services.messages();
        BooleanSupplier enabled = services.features().when(Feature.LUCKY_ISLANDS);
        CyberEnteCore core = services.core();
        LuckyMode mode = new LuckyMode(
                services.plugin().getLogger(), core.getPlayModes(), core.getWorldsConfig(), messages.raw("lucky.mode"));
        mode.start();
        LuckyRefill refill = new LuckyRefill(scheduler, enabled, System::currentTimeMillis, services.look());
        LuckyItem item = new LuckyItem(messages, services.look());
        core.getExtraItems().add("lucky_block", enabled, item::create);
        LuckyJourney journey = new LuckyJourney(scheduler, messages, services.fade(), enabled, mode, services.home());
        LuckyVisits visits = new LuckyVisits(messages, new SpawnReturn(scheduler));
        if (core.getPlatform().isFolia()) listen(services.plugin(), new FoliaRespawns(scheduler, visits::follow));
        LuckyPhysics.Start physics = new LuckyPhysics.Start(services.plugin());
        List.of(
                        mode,
                        physics,
                        new LuckyBlocks(scheduler, messages, services.buildMode(), enabled, mode, refill, item),
                        new LuckyPlacing(services.buildMode()),
                        new StartGuard(services.buildMode()),
                        visits,
                        new LuckyBorder(messages, SpaceMode.of(core)),
                        guide(services, journey))
                .forEach(listener -> listen(services.plugin(), listener));
        scheduler.runGlobalLater(mode::addLoaded, MODE_DELAY_TICKS);
        scheduler.runGlobalLater(physics::lookAtAll, MODE_DELAY_TICKS);
        refill.start();
        this.command = new SwitchedCommand(new LuckyCommand(messages, journey), enabled);
    }

    private static void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    /** He is only there while there are islands to go to. */
    private static LuckyGuide guide(Services services, LuckyJourney journey) {
        Messages messages = services.messages();
        NpcPerson felix = new NpcPerson(
                NpcSkin.FELIX,
                messages.text("lucky.npc.name"),
                messages.text("lucky.npc.description"),
                player -> messages.text("lucky.npc.greeting", player.getName()),
                services.isInPack());
        LuckyGuide guide = new LuckyGuide(
                new LobbyPlaces(services.plugin().getLogger(), services.scheduler()),
                services.npcs().add(felix, () -> journey.world().isPresent(), journey::enter),
                journey);
        services.npcs().offer(guide.npc(), services.core().getNpcs(), LuckyGuide.KIND, guide);
        services.features().onChange(Feature.LUCKY_ISLANDS, on -> {
            // Players may have built there in the meantime
            if (on)
                services.plugin().getServer().getWorlds().stream()
                        .filter(LobbyGenerator::isLobby)
                        .forEach(guide::moveIn);
        });
        return guide;
    }

    /** {@code /lucky}. */
    public Command command() {
        return this.command;
    }
}
