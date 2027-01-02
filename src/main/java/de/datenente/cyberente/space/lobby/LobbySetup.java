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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.network.Network;
import de.datenente.cyberente.places.MainSpawn;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.travel.TravelFade;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Puts the parts of the lobby together: its protection, the room for the revived, the way there and the way back. */
public final class LobbySetup {

    private final LobbyRules rules;
    private final LobbyFalls falls;
    private final LobbyHome home;
    private final LobbyArrival arrival;
    private final LobbyFrames frames;
    private final LobbyBay bay;
    private final LobbyPad pad;
    private final LobbyTrash trash;
    private final LobbyExpansion expansion;
    private final LobbyTexts texts;
    private final LobbyRevival revival;
    private final Command returnCommand;

    /**
     * @param clerks those at the desks in the halls
     * @param warps whether there is a {@code /warp} at the moment
     * @param fade makes players blind before a journey
     */
    public LobbySetup(
            Plugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            BuildMode buildMode,
            LobbyClerks clerks,
            SpaceMode mode,
            BooleanSupplier warps,
            TravelFade fade) {
        Logger logger = plugin.getLogger();
        BooleanSupplier enabled = features.when(Feature.SPACE_STATION);
        this.rules = new LobbyRules(scheduler, buildMode, enabled);
        this.falls = new LobbyFalls(scheduler, buildMode, enabled, this.rules::rescue);
        this.frames = new LobbyFrames(logger, scheduler, enabled);
        BooleanSupplier isHome = features.when(Feature.SPACE_STATION_HOME);
        this.home = new LobbyHome(plugin, scheduler, isHome);
        this.bay = new LobbyBay(logger, scheduler, isHome);
        this.pad = new LobbyPad(logger, scheduler, features.when(Feature.BATTERY));
        BooleanSupplier hasTrash = features.when(Feature.TRASH_CANS);
        this.trash = new LobbyTrash(logger, scheduler, () -> enabled.getAsBoolean() && hasTrash.getAsBoolean());
        this.expansion = new LobbyExpansion(logger, scheduler, enabled, clerks::moveIn);
        this.texts = new LobbyTexts(scheduler, messages, features.when(Feature.ROUNDS));
        this.revival = new LobbyRevival(scheduler, messages, this.home, this.bay, mode, warps, new Rebirth(scheduler));
        this.arrival = new LobbyArrival(scheduler, enabled, messages, this.home, fade);
        for (Feature feature : List.of(
                Feature.SPACE_STATION,
                Feature.SPACE_STATION_HOME,
                Feature.BATTERY,
                Feature.TRASH_CANS,
                // Their NPC is missing in the trade hall until then
                Feature.AUCTION,
                Feature.PICKUP_ORDERS)) {
            features.onChange(feature, on -> renovate());
        }
        this.returnCommand = new ReturnCommand(this.arrival, messages);
    }

    public List<Listener> listeners() {
        return List.of(
                this.rules,
                this.falls,
                this.home,
                this.arrival,
                this.frames,
                this.bay.listener(),
                this.pad.listener(),
                this.trash.listener(),
                this.expansion.listener(),
                this.texts,
                this.revival);
    }

    /** From now on {@code /spawn} and switches from other servers lead to the lobby, which gets what it is missing. */
    public void connect(MainSpawn spawn, Network network) {
        spawn.homeIn(this.home::world);
        network.onArrival(this.arrival::arrive);
        this.texts.start();
        renovate();
    }

    /** Lobbies from before get what the generator does by now. */
    private void renovate() {
        this.frames.removeLeft();
        this.bay.buildMissing();
        this.pad.buildMissing();
        this.trash.buildMissing();
        this.expansion.buildMissing();
    }

    /** Tells other ways to travel which world is hidden. */
    public LobbyHome home() {
        return this.home;
    }

    /** Where the trash can of a lobby is; empty for other worlds. */
    public List<Block> trashCans(World world) {
        return this.trash.blocks(world);
    }

    /** What the lobby has beyond its first ring. */
    public LobbyExpansion expansion() {
        return this.expansion;
    }

    /** For {@code FoliaRespawns}. */
    public LobbyRevival revival() {
        return this.revival;
    }

    public Command returnCommand() {
        return this.returnCommand;
    }
}
