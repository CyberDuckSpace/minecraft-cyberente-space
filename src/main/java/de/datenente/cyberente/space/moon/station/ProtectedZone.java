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
package de.datenente.cyberente.space.moon.station;

import de.datenente.cyberente.space.moon.station.StationZone.Building;
import java.util.List;
import org.bukkit.block.Block;

/** A building with the ground around it, in its world. */
final class ProtectedZone {

    private final Building building;
    private final ZoneShape shape;
    private final List<BorderEdge> border;

    ProtectedZone(Building building) {
        this.building = building;
        this.shape = new ZoneShape(building.blocks().keySet());
        this.border = this.shape.border().stream()
                .map(edge -> edge.moved(building.site().x(), building.site().z()))
                .toList();
    }

    Building building() {
        return this.building;
    }

    /** Its outline seen from above, the same at every height of the zone. */
    List<BorderEdge> border() {
        return this.border;
    }

    boolean isInside(Block block) {
        return this.shape.isInside(x(block.getX()), y(block.getY()), z(block.getZ()));
    }

    boolean isAround(Block block) {
        return this.shape.isAround(x(block.getX()), y(block.getY()), z(block.getZ()));
    }

    /** Inside of the building or around it. */
    boolean contains(int x, int y, int z) {
        return this.shape.isInside(x(x), y(y), z(z)) || this.shape.isAround(x(x), y(y), z(z));
    }

    private int x(int x) {
        return x - this.building.site().x();
    }

    private int y(int y) {
        return y - this.building.floor();
    }

    private int z(int z) {
        return z - this.building.site().z();
    }
}
