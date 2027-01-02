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
package de.datenente.cyberente.space.rounds;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.lobby.StationBoard;
import de.datenente.cyberente.space.menus.SpaceMenus;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.stakes.Stakes;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Rounds with a stake, for all games that {@link #add} themselves. */
public final class RoundsModule {

    /** @param stakes those of the server; asked once somebody plays for money */
    public record Services(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            Supplier<Stakes> stakes) {}

    private final List<RoundMode> modes = new CopyOnWriteArrayList<>();
    private final BooleanSupplier enabled;
    private final Rounds rounds;
    private final RoundsMenu menu;

    public RoundsModule(Services services) {
        this.enabled = services.features().when(Feature.ROUNDS);
        RoundThings things = new RoundThings(
                services.scheduler(), services.core().getPlatform().isFolia());
        RoundServices common = new RoundServices(
                services.plugin().getLogger(),
                services.scheduler(),
                services.messages(),
                services.stakes(),
                SpaceMode.of(services.core())::money,
                things,
                Bukkit::getPlayer);
        this.rounds = new Rounds(common, Clock.systemUTC());
        this.menu = new RoundsMenu(common, SpaceMenus.games(services.core(), services.messages()), this.rounds);
        StationBoard board = new StationBoard(
                services.scheduler(),
                StationBoard.Place.ROUNDS,
                this.enabled,
                new RoundsBoard(common, this.rounds),
                this::open);
        services.plugin().getServer().getPluginManager().registerEvents(board, services.plugin());
        board.start();
        services.plugin().getServer().getPluginManager().registerEvents(this.rounds, services.plugin());
        services.features().onChange(Feature.ROUNDS, on -> {
            if (!on) this.rounds.closeAll();
        });
        services.plugin().getServer().getPluginManager().registerEvents(things, services.plugin());
        this.rounds.start();
        things.start(this.rounds::hasEmptyHands);
    }

    /**
     * While the plugin is being enabled.
     *
     * @return for the command of the game
     */
    public RoundsEntrance add(RoundMode mode) {
        this.modes.add(mode);
        return new RoundsEntrance(() -> isOn() && mode.isOpen(), player -> this.menu.open(player, List.of(mode)));
    }

    public boolean isOn() {
        return this.enabled.getAsBoolean();
    }

    /** Whether there is a game to play a round in. From any thread. */
    public boolean isOpen() {
        return isOn() && this.modes.stream().anyMatch(RoundMode::isOpen);
    }

    /** All games. On the player's thread. */
    public void open(Player player) {
        if (isOn()) this.menu.open(player, this.modes);
    }

    /** @return false if he does not wait for a round */
    public boolean leaveRoom(Player player) {
        return this.rounds.leaveRoom(player);
    }
}
