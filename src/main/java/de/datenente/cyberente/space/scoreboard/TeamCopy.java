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

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jspecify.annotations.Nullable;

/**
 * The teams of the main scoreboard at one moment. A player with a sidebar sees only the teams of his own scoreboard, so
 * they are copied: the AFK mark, and the names of other plugins and of {@code /team}.
 */
record TeamCopy(Map<String, State> teams) {

    static final TeamCopy NONE = new TeamCopy(Map.of());

    record State(Look look, Set<String> entries) {}

    record Look(
            Component displayName,
            Component prefix,
            Component suffix,
            @Nullable NamedTextColor color,
            boolean friendlyFire,
            boolean seesInvisible,
            Map<Team.Option, Team.OptionStatus> options) {

        static Look of(Team team) {
            Map<Team.Option, Team.OptionStatus> options = new EnumMap<>(Team.Option.class);
            for (Team.Option option : Team.Option.values()) options.put(option, team.getOption(option));
            return new Look(
                    team.displayName(),
                    team.prefix(),
                    team.suffix(),
                    team.hasColor() ? NamedTextColor.nearestTo(team.color()) : null,
                    team.allowFriendlyFire(),
                    team.canSeeFriendlyInvisibles(),
                    options);
        }

        void applyTo(Team team) {
            team.displayName(this.displayName);
            team.prefix(this.prefix);
            team.suffix(this.suffix);
            team.color(this.color);
            team.setAllowFriendlyFire(this.friendlyFire);
            team.setCanSeeFriendlyInvisibles(this.seesInvisible);
            this.options.forEach(team::setOption);
        }
    }

    static TeamCopy of(Scoreboard board) {
        Map<String, State> teams = new HashMap<>();
        for (Team team : board.getTeams()) {
            teams.put(team.getName(), new State(Look.of(team), Set.copyOf(team.getEntries())));
        }
        return new TeamCopy(teams);
    }

    /**
     * Brings another scoreboard up to date. What it has beyond the copies stays.
     *
     * @param before what was copied there last
     */
    void applyTo(Scoreboard board, TeamCopy before) {
        for (String name : before.teams.keySet()) {
            if (this.teams.containsKey(name)) continue;
            Team team = board.getTeam(name);
            if (team != null) team.unregister();
        }
        this.teams.forEach((name, now) -> {
            State old = before.teams.get(name);
            if (!now.equals(old)) apply(board, name, now, old);
        });
    }

    private static void apply(Scoreboard board, String name, State now, @Nullable State old) {
        Team existing = board.getTeam(name);
        Team team = existing == null ? board.registerNewTeam(name) : existing;
        if (existing == null || old == null || !now.look().equals(old.look())) {
            now.look().applyTo(team);
        }
        if (old != null) {
            old.entries().stream()
                    .filter(entry -> !now.entries().contains(entry))
                    .forEach(team::removeEntry);
        }
        now.entries().stream().filter(entry -> !team.hasEntry(entry)).forEach(team::addEntry);
    }
}
