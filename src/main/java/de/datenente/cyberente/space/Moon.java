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
package de.datenente.cyberente.space;

import de.datenente.cyberente.space.life.LifeConfig;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.moon.MoonCows;
import de.datenente.cyberente.space.moon.laser.LaserItem;
import de.datenente.cyberente.space.moon.laser.MoonLasers;
import de.datenente.cyberente.space.moon.meteor.Meteoroids;
import de.datenente.cyberente.space.moon.station.MoonStation;
import de.datenente.cyberente.space.moon.station.OuterRing;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.vacuum.Vacuum;
import org.bukkit.block.Block;

/** What the other parts need of the moon. */
record Moon(
        MoonStation station,
        StationZone zone,
        OuterRing ring,
        RoomAir air,
        Vacuum vacuum,
        MoonCows cows,
        Meteoroids meteoroids,
        MoonLasers lasers,
        LaserItem laserItem,
        LifeConfig life) {

    /** At the stations and in the lobby. */
    boolean isProtected(Block block) {
        return this.zone.isProtected(block) || LobbyGenerator.isLobby(block.getWorld());
    }

    /** Where nobody builds: also in the ring around the stations. */
    boolean isClosed(Block block) {
        return isProtected(block) || this.ring.isIn(block);
    }
}
