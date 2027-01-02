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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.features.Feature;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.persistence.PersistentDataType;

/** The second ring around the moon station: nobody digs there while it is on. */
final class RingChecks {

    /** The usual one of config.json. */
    private static final int WIDTH = 15;

    private static final int FAR = 160;

    private final SpaceServerTest server;
    private final World moon;

    RingChecks(SpaceServerTest server, World moon) {
        this.server = server;
        this.moon = moon;
    }

    void run() {
        this.server.check("a second ring keeps the ground around the station", () -> {
            int[] middle = this.server.onServer(() -> this.moon
                    .getPersistentDataContainer()
                    .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
            Location station = new Location(this.moon, middle[0] + 0.5, middle[1], middle[2] + 0.5);
            try (TestPlayer player = TestPlayer.joined(this.server, "Gräber")) {
                player.teleport(station.clone().add(90, 20, 0));
                int before = reach(player, station);
                this.server.space("enable " + Feature.OUTER_RING.word());
                eventually(() -> reach(player, station) == before + WIDTH, "not " + WIDTH + " more than " + before);
                String bar = player.act(player::actionBar);
                isTrue(bar.contains("So nah an der Station"), "told: " + bar);
                this.server.space("disable " + Feature.OUTER_RING.word());
                eventually(() -> reach(player, station) == before, "the ring stays");
            }
        });
    }

    /** How far to the east of the station nobody digs. */
    private int reach(TestPlayer player, Location station) throws Exception {
        for (int distance = FAR; distance > 0; distance--) {
            Location place = station.clone().add(distance, 0, 0);
            boolean mayDig =
                    this.server.at(place, () -> new BlockBreakEvent(place.getBlock(), player.player()).callEvent());
            if (!mayDig) return distance;
        }
        return 0;
    }
}
