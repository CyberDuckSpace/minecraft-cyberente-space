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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuButton;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.quickmenu.QuickMenu;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.GamesCorner;
import de.datenente.cyberente.space.lobby.LobbyExpansion;
import de.datenente.cyberente.space.lobby.LobbyPlaces;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.StationNpc;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.space.rounds.RoundsModule;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.plugin.java.JavaPlugin;

/** All games: the corner in the Space Station where somebody leads to each of them, the overview and {@code /game}. */
public final class GamesModule {

    /** With one of them there is a corner. */
    private static final List<Feature> FEATURES = List.of(Feature.LUCKY_ISLANDS, Feature.RECIPES, Feature.RACES);

    /** What it needs of the plugins. */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            QuickMenu quickMenu,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            LobbyExpansion station,
            StationNpcs npcs,
            RoundsModule rounds) {}

    /**
     * Who leads to a game.
     *
     * @param place in the corner, from the west to the east
     */
    private record Host(Game game, Component name, StationNpc npc, int place) {}

    private final Services services;
    private final List<Game> games = new CopyOnWriteArrayList<>();
    private final List<Host> hosts = new CopyOnWriteArrayList<>();
    private final LobbyPlaces places;
    private final GamesCorner corner;
    private final Command command;

    public GamesModule(Services services) {
        this.services = services;
        this.places = new LobbyPlaces(services.plugin().getLogger(), services.scheduler());
        Features features = services.features();
        this.corner = new GamesCorner(
                services.plugin().getLogger(),
                services.scheduler(),
                services.messages(),
                () -> FEATURES.stream().anyMatch(features::isOn),
                this::moveIn);
        services.plugin().getServer().getPluginManager().registerEvents(this.corner.listener(), services.plugin());
        GameMenu menu = new GameMenu(
                services.messages(),
                SpaceMenus.games(services.core(), services.messages()),
                this.games,
                services.rounds());
        this.command = new GameCommand(services.messages(), this.games, menu, services.rounds()::leaveRoom);
        services.quickMenu()
                .addButton(new MenuButton(
                        services.messages().text("menu.games"),
                        GameCommand.PERMISSION,
                        () -> this.games.stream().anyMatch(game -> game.isOpen().getAsBoolean()),
                        Material.CLOCK,
                        menu::open));
    }

    /**
     * While the plugin is being enabled, in the order of the overview.
     *
     * @param host who leads to it, only there while the game is open
     * @param place where he stands in the corner, from the west to the east
     */
    public void add(Game game, NpcPerson host, int place) {
        this.games.add(game);
        StationNpc npc = this.services.npcs().add(host, game.isOpen(), game::enter);
        this.services.npcs().offer(npc, this.services.core().getNpcs(), game.word(), new GameHost(game));
        this.hosts.add(new Host(game, host.name(), npc, place));
    }

    /** Once all games are added. */
    public void start() {
        for (Feature feature : FEATURES) {
            // Players may have built there in the meantime
            this.services.features().onChange(feature, on -> this.corner.buildMissing());
        }
        this.corner.buildMissing();
    }

    private void moveIn(World lobby) {
        this.services.station().joinGames(lobby);
        for (Host host : this.hosts) {
            this.places.find(
                    lobby,
                    GamesCorner.places(lobby, host.place()),
                    host.npc()::standAt,
                    host.game().word());
        }
    }

    /** Who waits in the corner now, each with the game. */
    public List<Component> waiting() {
        return this.hosts.stream()
                .filter(host -> host.game().isOpen().getAsBoolean())
                .map(host -> this.services
                        .messages()
                        .text("game.host", host.name(), host.game().name()))
                .toList();
    }

    public RoundsModule rounds() {
        return this.services.rounds();
    }

    /** With the car and the best times of the races. */
    public GamesCorner corner() {
        return this.corner;
    }

    /** {@code /game}. */
    public Command command() {
        return this.command;
    }
}
