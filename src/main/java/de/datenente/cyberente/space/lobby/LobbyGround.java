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

import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/** Looks at the blocks around a player. On the thread of the region. */
final class LobbyGround {

    private static final double HALF_WIDTH = 0.3;
    private static final double HEIGHT = 1.8;

    /** Nearly touching is not touching. */
    private static final double GAP = 0.05;

    /** Not wider than a pane, so no wall is skipped between two checks. */
    private static final double STEP = 0.4;

    private LobbyGround() {}

    /** Whether something carries the player: more reliable than what the client says. */
    static boolean isBelow(Location feet) {
        return feet.getWorld().hasCollisionsIn(box(feet.toVector(), -GAP, GAP));
    }

    /** Whether there is floor on all sides too: neither an edge nor a rail. */
    static boolean isAround(Location feet) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (feet.clone().add(dx, -1, dz).getBlock().isPassable()) return false;
            }
        }
        return true;
    }

    /** Whether a player gets along this way without hitting something. */
    static boolean isFree(World world, List<Vector> path) {
        for (int index = 1; index < path.size(); index++) {
            Vector from = path.get(index - 1);
            Vector way = path.get(index).clone().subtract(from);
            int steps = Math.max(1, (int) Math.ceil(way.length() / STEP));
            for (int step = 1; step <= steps; step++) {
                Vector feet = way.clone().multiply((double) step / steps).add(from);
                if (world.hasCollisionsIn(box(feet, GAP, HEIGHT))) return false;
            }
        }
        return true;
    }

    private static BoundingBox box(Vector feet, double from, double to) {
        return new BoundingBox(
                feet.getX() - HALF_WIDTH,
                feet.getY() + from,
                feet.getZ() - HALF_WIDTH,
                feet.getX() + HALF_WIDTH,
                feet.getY() + to,
                feet.getZ() + HALF_WIDTH);
    }
}
