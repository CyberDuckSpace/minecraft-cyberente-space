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
import de.datenente.cyberente.space.compass.ShipHint;
import de.datenente.cyberente.space.compass.WayCompass;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The compass to the places of the tracked mission, for those who do not want to look at the sidebar. If the place is on another
 * planet, a spaceship offers the trip.
 */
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

        private Optional<Way> way(Assignment assignment, Player player) {
            return this == TARGET ? assignment.openTarget(player) : Optional.of(assignment.delivery(player.getWorld()));
        }
    }

    private final WayCompass compass;
    private final Messages messages;
    private final ShipHint byShip;
    private final MissionBoard board;
    private final LeaderPlaces leaders;

    MissionCompass(WayCompass compass, Messages messages, ShipHint byShip, MissionBoard board, LeaderPlaces leaders) {
        this.compass = compass;
        this.messages = messages;
        this.byShip = byShip;
        this.board = board;
        this.leaders = leaders;
    }

    /** Where a compass can lead to, on this planet or another one. */
    List<End> ends(Player player, Assignment assignment) {
        return Arrays.stream(End.values())
                .filter(end -> end.way(assignment, player)
                        .flatMap(way -> place(way, player))
                        .isPresent())
                .toList();
    }

    /** The button can be old, so it looks again. On the player's thread. */
    void give(Player player, Assignment shown, End end) {
        Way way = way(player, shown, end).orElse(null);
        Location place = way == null ? null : place(way, player).orElse(null);
        if (place == null) {
            this.messages.send(player, "mission.refused.old");
            return;
        }
        Component name = this.messages.text(end.nameKey, shown.mission().name());
        Destination destination = new Destination(
                name,
                place,
                ARRIVAL_DISTANCE,
                COMMAND,
                () -> way(player, shown, end).filter(way::equals).isPresent());
        if (this.compass.give(player, destination)) return;
        this.messages.send(player, "mission.compass.away", name);
        this.byShip.tell(player, place.getWorld());
    }

    /** Empty as soon as the player works on something else or has been there. */
    private Optional<Way> way(Player player, Assignment shown, End end) {
        return this.board
                .tracked(player.getUniqueId())
                .filter(now -> now.stageId().equals(shown.stageId()))
                .flatMap(now -> end.way(now, player));
    }

    private Optional<Location> place(Way way, Player player) {
        return switch (way) {
            case Way.At at ->
                Optional.ofNullable(player.getServer().getWorld(at.world()))
                        .map(world -> new Location(world, at.x() + 0.5, 0, at.z() + 0.5));
            case Way.By by ->
                this.leaders.nearest(by.leaders(), player.getLocation()).or(() -> this.leaders.elsewhere(by.leaders()));
            case Way.OnSite onSite -> Optional.empty();
        };
    }
}
