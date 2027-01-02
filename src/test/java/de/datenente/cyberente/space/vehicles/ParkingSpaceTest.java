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
package de.datenente.cyberente.space.vehicles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.space.vehicles.model.VehicleShape;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Marker;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ParkingSpaceTest {

    private static final VehicleShape CAR = new VehicleShape(2, 2, 1, 1, 2);
    private static final int FLOOR = 64;

    private record Spot(int x, int y, int z) {}

    private final World world = mock();
    private final Map<Spot, Block> blocks = new HashMap<>();
    private final Set<Spot> walls = new HashSet<>();
    private final List<Entity> vehicles = new ArrayList<>();
    private final ParkingSpace parking = new ParkingSpace(root -> Optional.of(CAR));
    private boolean isSea;
    private boolean isWalledIn;
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void flatWorld() {
        this.bukkit = mockStatic(Bukkit.class);
        this.bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(any(Entity.class))).thenReturn(true);
        this.bukkit
                .when(() -> Bukkit.isOwnedByCurrentRegion(any(World.class), anyInt(), anyInt()))
                .thenReturn(true);
        when(this.world.isChunkLoaded(anyInt(), anyInt())).thenReturn(true);
        when(this.world.getNearbyEntities(any(Location.class), anyDouble(), anyDouble(), anyDouble()))
                .thenAnswer(call -> List.copyOf(this.vehicles));
        when(this.world.rayTraceBlocks(any(), any(), anyDouble(), any(), anyBoolean()))
                .thenAnswer(call -> this.isWalledIn ? new RayTraceResult(new Vector()) : null);
    }

    @AfterEach
    void close() {
        this.bukkit.close();
    }

    private Block block(int x, int y, int z) {
        return this.blocks.computeIfAbsent(new Spot(x, y, z), this::block);
    }

    private Block block(Spot spot) {
        Block block = mock();
        boolean isSolid = spot.y() < FLOOR && !this.isSea || this.walls.contains(spot);
        when(block.getWorld()).thenReturn(this.world);
        when(block.getX()).thenReturn(spot.x());
        when(block.getY()).thenReturn(spot.y());
        when(block.getZ()).thenReturn(spot.z());
        when(block.getLocation()).thenAnswer(call -> new Location(this.world, spot.x(), spot.y(), spot.z()));
        when(block.isSolid()).thenReturn(isSolid);
        when(block.isPassable()).thenReturn(!isSolid);
        when(block.isLiquid()).thenReturn(this.isSea && spot.y() <= FLOOR);
        when(block.getRelative(anyInt(), anyInt(), anyInt()))
                .thenAnswer(call -> block(
                        spot.x() + call.<Integer>getArgument(0),
                        spot.y() + call.<Integer>getArgument(1),
                        spot.z() + call.<Integer>getArgument(2)));
        return block;
    }

    private void park(double x, double y, double z, float yaw) {
        Marker root = mock();
        when(root.getLocation()).thenReturn(new Location(this.world, x, y, z, yaw, 0));
        this.vehicles.add(root);
    }

    @Test
    void aFreePlaceIsTaken() {
        Block wanted = block(0, FLOOR, 0);
        assertEquals(Optional.of(wanted), this.parking.near(wanted, 0, CAR));
        park(3.5, FLOOR, 0.5, 0);
        park(0.5, FLOOR + 5, 0.5, 0);
        assertEquals(Optional.of(wanted), this.parking.near(wanted, 0, CAR), "side by side and one floor up");
    }

    @Test
    void itEvadesToTheNearestPlace() {
        park(0.5, FLOOR, 0.5, 0);
        Block found = this.parking.near(block(0, FLOOR, 0), 0, CAR).orElseThrow();
        assertEquals(FLOOR, found.getY());
        assertEquals(2, Math.abs(found.getX()));
        assertEquals(0, found.getZ());
    }

    @Test
    void itDoesNotEvadeIntoOrBehindAWall() {
        park(0.5, FLOOR, 0.5, 0);
        for (int z = -20; z <= 20; z++) this.walls.add(new Spot(1, FLOOR, z));
        assertTrue(this.parking.near(block(0, FLOOR, 0), 0, CAR).orElseThrow().getX() < 0);
        this.isWalledIn = true;
        assertTrue(this.parking.near(block(0, FLOOR, 0), 0, CAR).isEmpty());
    }

    @Test
    void boatsStayInTheWater() {
        this.isSea = true;
        park(0.5, FLOOR, 0.5, 0);
        assertTrue(this.parking.near(block(0, FLOOR, 0), 0, CAR).orElseThrow().isLiquid());
    }

    @Test
    void turnedVehiclesTakeTurnedRoom() {
        VehicleShape.Footprint car = CAR.at(0, FLOOR, 0, 0);
        assertFalse(car.overlaps(CAR.at(2.1, FLOOR, 0, 0)));
        assertTrue(car.overlaps(CAR.at(2.1, FLOOR, 0, 90)));
        assertFalse(car.overlaps(CAR.at(3.1, FLOOR, 0, 90)));
        VehicleShape longNose = new VehicleShape(5, 0, 1, 1, 2);
        assertTrue(longNose.at(0, FLOOR, 0, 90).covers(-4, 0), "90 degrees is west");
        assertFalse(longNose.at(0, FLOOR, 0, 90).covers(4, 0));
    }

    @Test
    void theModelsHaveRoom() {
        CarModels cars = CarModels.bundled(Logger.getAnonymousLogger());
        for (String id : cars.ids()) {
            CarModel model = cars.orDefault(id);
            VehicleShape shape = model.shape();
            assertEquals(model.length(), shape.front() + shape.rear(), 0.001, id);
            assertTrue(shape.left() > 0 && shape.right() > 0 && shape.left() + shape.right() < 5, id);
        }
    }
}
