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
package de.datenente.cyberente.space.scoreboard;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.Balances;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.platform.ServerPlatform;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.scoreboard.ObjectiveCopy;
import de.datenente.cyberente.scoreboard.TeamCopy;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionBoard;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

/**
 * A sidebar for every player: server, versions, world, money and mission. Each player needs a scoreboard of his own for that;
 * who already has one from another plugin is left alone, and nobody gets one while the main scoreboard uses the sidebar.
 * What it shows in the player list and below the names stays visible.
 * Folia has no scoreboards: there it stays off. Everything runs on the main thread.
 */
public final class Sidebars {

    /** Twice a second: a new world shows up at once. */
    private static final long UPDATE_TICKS = 10L;
    /** Money and mission: each player with a sidebar is two short queries. */
    private static final long MONEY_TICKS = 100L;

    private static final NamespacedKey HIDDEN = SpaceKeys.of("sidebar_hidden");

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final ServerPlatform platform;
    private final BedrockPlayers bedrockPlayers;
    private final SidebarTexts texts;
    private final Messages messages;
    private final Balances balances;
    private final MissionBoard missions;
    private final SidebarChoices choices;

    private final Map<UUID, Sidebar> sidebars = new HashMap<>();
    private List<TaskHandle> tasks = List.of();
    private TeamCopy teams = TeamCopy.NONE;
    private ObjectiveCopy objectives = ObjectiveCopy.NONE;
    /** Whether the main scoreboard uses the sidebar, so the log says it once. */
    private boolean blocked;

    /**
     * @param server name of this server, see {@code network.server} in the {@code config.json} of the core
     * @param versions of Space and of the core
     */
    public Sidebars(
            Logger logger,
            TaskScheduler scheduler,
            ServerPlatform platform,
            BedrockPlayers bedrockPlayers,
            String server,
            List<String> versions,
            Messages messages,
            Supplier<Optional<MoneyService>> money,
            MissionBoard missions,
            SidebarChoices choices) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.platform = platform;
        this.bedrockPlayers = bedrockPlayers;
        this.messages = messages;
        this.texts = new SidebarTexts(messages, server, versions.getFirst(), versions.getLast());
        this.balances = new Balances(money);
        this.missions = missions;
        this.choices = choices;
    }

    // region Lifecycle
    public void start() {
        if (!this.tasks.isEmpty()) return;
        if (!this.platform.supportsScoreboards()) {
            this.logger.info("The sidebar stays off: " + this.platform.getName() + " has no scoreboards.");
            return;
        }
        this.tasks = List.of(
                this.scheduler.runGlobalTimer(handle -> update(), 1L, UPDATE_TICKS),
                this.scheduler.runGlobalTimer(
                        handle -> {
                            Set<UUID> players = Set.copyOf(this.sidebars.keySet());
                            this.balances.refresh(players);
                            this.missions.refresh(players);
                        },
                        MONEY_TICKS,
                        MONEY_TICKS));
    }

    /** Takes the sidebar away from everybody. */
    public void stop() {
        if (this.tasks.isEmpty()) return;
        this.tasks.forEach(TaskHandle::cancel);
        this.tasks = List.of();
        Bukkit.getOnlinePlayers().forEach(this::remove);
        this.sidebars.clear();
        this.teams = TeamCopy.NONE;
        this.objectives = ObjectiveCopy.NONE;
    }
    // endregion

    // region Own choice
    /** Hides the sidebar for this player or shows it again; remembered in the player. Whether it is shown now. */
    public boolean toggle(Player player) {
        boolean show = isHidden(player);
        if (show) player.getPersistentDataContainer().remove(HIDDEN);
        else player.getPersistentDataContainer().set(HIDDEN, PersistentDataType.BOOLEAN, true);
        update();
        return show;
    }

    static boolean isHidden(Player player) {
        return player.getPersistentDataContainer().has(HIDDEN);
    }
    // endregion

    // region Updates
    private void update() {
        Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
        checkMain(main);
        this.sidebars.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        copyTeams(main);
        copyObjectives(main);
        for (Player player : Bukkit.getOnlinePlayers()) update(player, main);
    }

    private void checkMain(Scoreboard main) {
        Objective own = Arrays.stream(DisplaySlot.values())
                .filter(slot -> slot != DisplaySlot.PLAYER_LIST && slot != DisplaySlot.BELOW_NAME)
                .map(main::getObjective)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        boolean used = own != null;
        if (used && !this.blocked) {
            this.logger.info("The sidebar is hidden: the main scoreboard shows " + own.getName() + " there.");
        }
        this.blocked = used;
    }

    private void copyTeams(Scoreboard main) {
        TeamCopy now = TeamCopy.of(main);
        if (now.equals(this.teams)) return;
        this.sidebars.values().forEach(sidebar -> now.applyTo(sidebar.board(), this.teams));
        this.teams = now;
    }

    private void copyObjectives(Scoreboard main) {
        List<String> players =
                Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        ObjectiveCopy now = ObjectiveCopy.of(main, players);
        if (now.equals(this.objectives)) return;
        this.sidebars.values().forEach(sidebar -> now.applyTo(sidebar.board(), this.objectives));
        this.objectives = now;
    }

    private void update(Player player, Scoreboard main) {
        Sidebar sidebar = this.sidebars.get(player.getUniqueId());
        if (this.blocked || isHidden(player)) {
            if (sidebar != null) remove(player);
            return;
        }
        if (sidebar != null && sidebar.isShownTo(player)) {
            sidebar.show(content(player), this.texts);
            return;
        }
        this.sidebars.remove(player.getUniqueId());
        // The scoreboard of another plugin
        if (!player.getScoreboard().equals(main)) return;
        add(player);
    }

    private void add(Player player) {
        this.balances.read(player.getUniqueId());
        this.missions.read(player.getUniqueId());
        Sidebar sidebar = Sidebar.on(
                Bukkit.getScoreboardManager().getNewScoreboard(),
                this.texts.title(this.bedrockPlayers.isBedrock(player)));
        this.teams.applyTo(sidebar.board(), TeamCopy.NONE);
        this.objectives.applyTo(sidebar.board(), ObjectiveCopy.NONE);
        sidebar.show(content(player), this.texts);
        this.sidebars.put(player.getUniqueId(), sidebar);
        player.setScoreboard(sidebar.board());
    }

    /** Back to the main scoreboard, unless another plugin has set its own in the meantime. */
    private void remove(Player player) {
        Sidebar sidebar = this.sidebars.remove(player.getUniqueId());
        if (sidebar != null && sidebar.isShownTo(player)) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    private SidebarContent content(Player player) {
        Location place = player.getLocation();
        Component money = this.balances.shown(player.getUniqueId());
        return new SidebarContent(
                player.getWorld().getName(),
                money == null ? null : this.messages.shownTo(player, money),
                this.missions.shown(player),
                new SidebarContent.Position(place.getBlockX(), place.getBlockZ()),
                this.choices.of(player));
    }
    // endregion
}
