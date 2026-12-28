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
package de.datenente.cyberente.space.bases;

import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationSite;
import de.datenente.cyberente.space.moon.station.StationZone;
import de.datenente.cyberente.space.moon.station.Turn;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A small base in its world.
 *
 * @param name only side bases have one, others an empty text
 * @param floor its height
 * @param look see {@link BaseGrid.Spot#look}
 * @param isDone whether all blocks stand there
 * @param isFound whether a player has been there
 * @param hasPad whether a {@link SmallPad} belongs to it; the first side bases had none
 */
record SmallBase(
        BaseKind kind,
        String name,
        BaseLayout layout,
        Turn turn,
        int x,
        int floor,
        int z,
        long look,
        boolean isDone,
        boolean isFound,
        boolean hasPad) {

    SmallBase done() {
        return new SmallBase(
                this.kind,
                this.name,
                this.layout,
                this.turn,
                this.x,
                this.floor,
                this.z,
                this.look,
                true,
                this.isFound,
                this.hasPad);
    }

    SmallBase found() {
        return new SmallBase(
                this.kind,
                this.name,
                this.layout,
                this.turn,
                this.x,
                this.floor,
                this.z,
                this.look,
                this.isDone,
                true,
                this.hasPad);
    }

    /** Lower case, the same for all worlds of a planet. */
    String id() {
        return BaseNames.id(this.name);
    }

    boolean isSide() {
        return this.kind == BaseKind.SIDE;
    }

    /** The same place, whatever its state is. */
    boolean isAt(SmallBase other) {
        return this.x == other.x && this.z == other.z;
    }

    StationSite site() {
        return new StationSite(this.x, this.z, false);
    }

    BlockPos inWorld(BlockPos pos) {
        return pos.plus(new BlockPos(this.x, this.floor, this.z));
    }

    /** Its blocks before anything of it broke. */
    BasePlan plan(Planet planet) {
        return BasePlan.of(planet, this.layout, this.turn, this.hasPad);
    }

    /** The middle of its landing pad. */
    Optional<Location> pad(World world) {
        if (!this.hasPad) return Optional.empty();
        BlockPos middle = inWorld(this.turn.place(this.layout.pad()));
        return Optional.of(new Location(world, middle.x() + 0.5, middle.y() + 1, middle.z() + 0.5));
    }

    /** Where somebody comes in. */
    Location arrival(World world, Planet planet) {
        BlockPos place = inWorld(plan(planet).arrival());
        return new Location(world, place.x() + 0.5, place.y(), place.z() + 0.5);
    }

    double distanceSquared(Location place) {
        double dx = place.getX() - this.x;
        double dz = place.getZ() - this.z;
        return dx * dx + dz * dz;
    }

    StationZone.Building building(Planet planet) {
        BasePlan plan = plan(planet);
        return new StationZone.Building(site(), this.floor, plan.solid(), plan.crops(), false);
    }
}
