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
import java.util.Objects;
import java.util.Set;
import org.bukkit.Material;

/** A building with the ground around it, in its world. */
final class ProtectedZone {

    private final Building building;
    private final ZoneShape shape;
    private final List<BorderEdge> border;
    private final List<BlockPos> chests;
    private final Set<Material> materials;

    /** @param shape of its blocks */
    ProtectedZone(Building building, ZoneShape shape) {
        this.building = building;
        this.shape = shape;
        this.border = this.shape.border().stream()
                .map(edge -> edge.moved(building.site().x(), building.site().z()))
                .toList();
        this.chests = building.chests();
        this.materials = Set.copyOf(building.blocks().values());
    }

    Building building() {
        return this.building;
    }

    ZoneShape shape() {
        return this.shape;
    }

    /** Whether its outline can be this close to a place. */
    boolean isNear(double x, double z, int range) {
        return this.shape.isNear(
                x - this.building.site().x(), z - this.building.site().z(), range);
    }

    /** Its outline seen from above, the same at every height of the zone. */
    List<BorderEdge> border() {
        return this.border;
    }

    /** See {@link Building#chests}. */
    List<BlockPos> chests() {
        return this.chests;
    }

    /** Everything it was built of. */
    Set<Material> materials() {
        return this.materials;
    }

    /** @param area one that is chosen by its corners */
    boolean overlaps(Building area) {
        BlockPos size = Objects.requireNonNull(area.area());
        int x = area.site().x();
        int z = area.site().z();
        int low = area.floor() - this.building.floor();
        if (!this.shape.hasHeight(low, low + size.y())) return false;
        int fromX = x - this.building.site().x();
        int fromZ = z - this.building.site().z();
        return this.shape.hasColumn(fromX, fromZ, fromX + size.x(), fromZ + size.z());
    }

    /** Inside of the building or around it. */
    boolean contains(int x, int y, int z) {
        return this.shape.contains(
                x - this.building.site().x(),
                y - this.building.floor(),
                z - this.building.site().z());
    }
}
