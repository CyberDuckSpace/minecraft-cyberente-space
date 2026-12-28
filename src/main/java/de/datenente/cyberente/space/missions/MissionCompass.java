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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.compass.Destination;
import de.datenente.cyberente.space.compass.WayCompass;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The compass to the places of the tracked mission, for those who do not want to look at the sidebar. */
final class MissionCompass {

    /** Blocks. Closer than at a base: a target can be small. */
    static final double ARRIVAL_DISTANCE = 10;

    private static final String COMMAND = "/mission";

    /** What the compass can lead to. */
    enum End {
        TARGET("mission.compass.target", "mission.menu.compass-target"),
        DELIVERY("mission.compass.delivery", "mission.menu.compass-delivery");

        private final String nameKey;
        private final String buttonKey;

        End(String nameKey, String buttonKey) {
            this.nameKey = nameKey;
            this.buttonKey = buttonKey;
        }

        String buttonKey() {
            return this.buttonKey;
        }

        private Optional<Way> way(Assignment assignment, World here) {
            return this == TARGET ? assignment.target(here) : Optional.of(assignment.delivery(here));
        }
    }

    private final WayCompass compass;
    private final Messages messages;
    private final MissionBoard board;
    private final LeaderPlaces leaders;

    MissionCompass(WayCompass compass, Messages messages, MissionBoard board, LeaderPlaces leaders) {
        this.compass = compass;
        this.messages = messages;
        this.board = board;
        this.leaders = leaders;
    }

    /** Where a compass can lead to from here: only in the world of the player. */
    List<End> ends(Player player, Assignment assignment) {
        return Arrays.stream(End.values())
                .filter(end -> end.way(assignment, player.getWorld())
                        .flatMap(way -> place(way, player))
                        .isPresent())
                .toList();
    }

    /** The button can be old, so it looks again. On the player's thread. */
    void give(Player player, Assignment shown, End end) {
        UUID uuid = player.getUniqueId();
        World here = player.getWorld();
        Way way = way(uuid, shown, end, here).orElse(null);
        Location place = way == null ? null : place(way, player).orElse(null);
        if (place == null) {
            this.messages.send(player, "mission.refused.old");
            return;
        }
        this.compass.give(
                player,
                new Destination(
                        this.messages.text(end.nameKey, shown.mission().name()),
                        place,
                        ARRIVAL_DISTANCE,
                        COMMAND,
                        () -> way(uuid, shown, end, here).filter(way::equals).isPresent()));
    }

    /** Empty as soon as the player works on something else. */
    private Optional<Way> way(UUID player, Assignment shown, End end, World here) {
        return this.board
                .tracked(player)
                .filter(now -> now.stageId().equals(shown.stageId()))
                .flatMap(now -> end.way(now, here));
    }

    private Optional<Location> place(Way way, Player player) {
        World here = player.getWorld();
        return switch (way) {
            case Way.At at
            when at.world().equals(here.getName()) -> Optional.of(new Location(here, at.x() + 0.5, 0, at.z() + 0.5));
            case Way.At elsewhere -> Optional.empty();
            case Way.By by -> this.leaders.nearest(by.leaders(), player.getLocation());
            case Way.OnSite onSite -> Optional.empty();
        };
    }
}
