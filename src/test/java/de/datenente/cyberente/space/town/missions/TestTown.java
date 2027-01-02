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
package de.datenente.cyberente.space.town.missions;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.TestMissions;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.Towns;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.World;

/** A small town for the missions, without blocks. */
final class TestTown {

    static final UUID PLAYER = new UUID(3, 4);

    private static final TownLayout LAYOUT = new TownLayout(
            30,
            List.of(
                    spot("stall_1", Kind.STALL, -10, 0),
                    spot("harbour_1", Kind.HARBOUR, 10, 0),
                    spot("workshop", Kind.WORKSHOP, 10, -10),
                    spot("hall", Kind.HALL, 0, -10),
                    spot("jetty_1", Kind.JETTY, 0, 5),
                    spot("swim_1", Kind.SWIM, 0, 3),
                    spot("repair_clock", Kind.REPAIR, 2, -12),
                    spot("repair_pump", Kind.REPAIR, -12, 2),
                    spot("repair_crane", Kind.REPAIR, 12, 2),
                    spot("hide_1", Kind.HIDE, 20, 20),
                    spot("hide_2", Kind.HIDE, -20, 20),
                    spot("hide_3", Kind.HIDE, 20, -20),
                    spot("letter_box_1", Kind.LETTER_BOX, 8, 12),
                    spot("letter_box_2", Kind.LETTER_BOX, -8, 12),
                    spot("letter_box_3", Kind.LETTER_BOX, 8, -12),
                    spot("buoy_1", Kind.BUOY, 5, -2),
                    spot("buoy_2", Kind.BUOY, 5, 2),
                    spot("buoy_3", Kind.BUOY, -5, -2),
                    spot("buoy_4", Kind.BUOY, -5, 2),
                    spot("buoy_5", Kind.BUOY, 15, -2),
                    spot("buoy_6", Kind.BUOY, 15, 2)),
            List.of(new TownLayout.Way("jetty_1", "swim_1", Movement.SWIM)));

    final World world = mock();
    final Towns towns = mock();
    boolean isOn = true;
    final TownSpots spots = new TownSpots(this.towns, () -> this.isOn);

    TestTown() {
        when(this.world.getUID()).thenReturn(new UUID(1, 1));
        when(this.world.getName()).thenReturn("earth");
        use(LAYOUT);
    }

    void use(TownLayout layout) {
        TownPlace town = new TownPlace(this.world.getUID(), new BlockPos(100, 70, 200), layout);
        when(this.towns.first()).thenReturn(Optional.of(town));
        when(this.towns.in(this.world)).thenReturn(Optional.of(town));
    }

    private static Spot spot(String id, Kind kind, int x, int z) {
        return new Spot(id, kind, new BlockPos(x, 1, z), 0);
    }

    static Assignment assignment(MissionTask task, int delivered) {
        return TestMissions.assignment(PLAYER, task, 10, delivered);
    }
}
