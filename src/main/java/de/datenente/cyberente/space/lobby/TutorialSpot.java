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

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** Where the tutorial takes place in the lobby: somebody tells about something, and a player stands in front of it. */
public enum TutorialSpot {
    /** Orion stands there anyway. */
    ORION(null, new BlockPos(5, 1, 5), new BlockPos(2, 1, 2), new BlockPos(5, 2, 5)),
    /** On the ground of the moon in the training hall. */
    MOON_GROUND(LobbyExpansion.Part.TRAINING, training(-7, 1, 0), training(-4, 1, -1), training(-7, 2, 0)),
    /** On the ground of Mars there, beside the {@link #carLots}. */
    MARS_GROUND(LobbyExpansion.Part.TRAINING, training(0, 1, -7), training(0, 1, -4), training(1, 2, -6)),
    MOON_MODEL(LobbyExpansion.Part.BASES, bases(6, 1, 2), bases(3, 1, 1), bases(7, 3, 0)),
    MARS_MODEL(LobbyExpansion.Part.BASES, bases(-2, 1, 6), bases(-1, 1, 3), bases(0, 3, 7)),
    /** The globe hangs above the desk. */
    EARTH_MODEL(LobbyExpansion.Part.BASES, bases(3, 1, 4), bases(5, 1, 5), bases(0, 7, 0)),
    VERDANIA_MODEL(LobbyExpansion.Part.BASES, bases(-6, 1, 2), bases(-3, 1, 1), bases(-7, 3, 0));

    private static final double EYES = 1.62;

    private final LobbyExpansion.@Nullable Part part;
    private final BlockPos guide;
    private final BlockPos guest;
    private final BlockPos view;

    /**
     * @param part what has to be built first; null for what every lobby has
     * @param view what the guest looks at
     */
    TutorialSpot(LobbyExpansion.@Nullable Part part, BlockPos guide, BlockPos guest, BlockPos view) {
        this.part = part;
        this.guide = guide;
        this.guest = guest;
        this.view = view;
    }

    private static BlockPos training(int x, int y, int z) {
        return Hall.at(TrainingHallBlueprint.DIRECTION_X, TrainingHallBlueprint.DIRECTION_Z, x, y, z);
    }

    private static BlockPos bases(int x, int y, int z) {
        return Hall.at(BasesHallBlueprint.DIRECTION_X, BasesHallBlueprint.DIRECTION_Z, x, y, z);
    }

    /** On the global region. */
    public boolean isBuilt(World lobby) {
        return this.part == null || LobbyExtension.isFinished(lobby, this.part.key());
    }

    /** Whether nobody has built there. On the region of the place. */
    public boolean isFree(World lobby) {
        return LobbyPlaces.isFree(guide(lobby).getBlock())
                && LobbyPlaces.isFree(guest(lobby).getBlock());
    }

    /** Who tells looks at the guest. */
    public Location guide(World lobby) {
        return facing(feet(lobby, this.guide), middle(this.guest));
    }

    public Location guest(World lobby) {
        return facing(feet(lobby, this.guest), middle(this.view));
    }

    /** Where his eyes are, and what they look at; the same in every lobby. */
    public Vector eyes() {
        return new Vector(this.guest.x() + 0.5, LobbyGenerator.FLOOR_Y + this.guest.y() + EYES, this.guest.z() + 0.5);
    }

    public Vector view() {
        return middle(this.view);
    }

    /** For one car each, on both sides of {@link #MARS_GROUND}. */
    public static List<Location> carLots(World lobby) {
        return List.of(feet(lobby, training(3, 1, -5)), feet(lobby, training(-3, 1, -5)));
    }

    private static Location feet(World lobby, BlockPos pos) {
        return new Location(lobby, pos.x() + 0.5, LobbyGenerator.FLOOR_Y + pos.y(), pos.z() + 0.5);
    }

    private static Vector middle(BlockPos pos) {
        return new Vector(pos.x() + 0.5, LobbyGenerator.FLOOR_Y + pos.y() + 0.5, pos.z() + 0.5);
    }

    private static Location facing(Location feet, Vector target) {
        return feet.setDirection(target.clone().subtract(feet.toVector()).subtract(new Vector(0, EYES, 0)));
    }
}
