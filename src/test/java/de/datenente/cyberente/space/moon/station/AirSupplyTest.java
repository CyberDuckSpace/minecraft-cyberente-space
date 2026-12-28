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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.moon.station.AirSupply.Part;
import de.datenente.cyberente.space.moon.station.AirSupply.Result;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Rooms of stone with a door on flat ground, each three blocks wide inside. */
class AirSupplyTest {

    static final String DUCT = "waxed_oxidized_copper_grate";
    static final String GENERATOR = "crafter";
    static final String METAL = "iron_block";

    /** The devices among the blocks of a site. */
    record Devices(AirScanTest.Site site, Set<BlockPos> notLoaded) implements AirSupply.Devices {

        String name(BlockPos pos) {
            return StationBlueprintTest.name(this.site.blocks.getOrDefault(pos, "air"));
        }

        @Override
        public Part part(BlockPos pos) {
            if (this.notLoaded.contains(pos)) return Part.UNKNOWN;
            String name = name(pos);
            if (name.equals(DUCT)) return Part.DUCT;
            boolean works = name.equals(GENERATOR)
                    && AirBlocks.base(pos).stream().allMatch(base -> name(base).equals(METAL));
            return works ? Part.GENERATOR : Part.NONE;
        }

        @Override
        public boolean isBase(BlockPos pos) {
            return name(pos).equals(METAL)
                    && AirBlocks.base(new BlockPos(pos.x(), pos.y() + 2, pos.z())).stream()
                            .anyMatch(above -> part(above) == Part.GENERATOR);
        }
    }

    static AirSupply.Found supply(AirScanTest.Site site, BlockPos inside) {
        return supply(site, inside, Set.of());
    }

    static AirSupply.Found supply(AirScanTest.Site site, BlockPos inside, Set<BlockPos> notLoaded) {
        AirScan.Found room = AirScan.from(inside, site);
        assertEquals(AirScan.Result.TIGHT, room.result());
        return AirSupply.of(room.inside(), room.walls().keySet(), site, new Devices(site, notLoaded));
    }

    final AirScanTest.Site site = new AirScanTest.Site(Map.of());

    /** Middle of the floor of the air; the walls are two blocks away. */
    BlockPos room(int x) {
        return room(x, 1);
    }

    BlockPos room(int x, int y) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == -1 || dy == 3;
                    this.site.blocks.put(new BlockPos(x + dx, y + dy, dz), wall ? "stone" : "air");
                }
            }
        }
        this.site.blocks.put(new BlockPos(x, y, 2), "oak_door");
        this.site.blocks.put(new BlockPos(x, y + 1, 2), "oak_door");
        return new BlockPos(x, y, 0);
    }

    void generator(BlockPos pos) {
        AirBlocks.base(pos).forEach(base -> this.site.blocks.put(base, METAL));
        this.site.blocks.put(pos, GENERATOR);
    }

    void ducts(int fromX, int toX, int y) {
        for (int x = fromX; x <= toX; x++) this.site.blocks.put(new BlockPos(x, y, 0), DUCT);
    }

    void expect(Result result, BlockPos inside) {
        assertEquals(result, supply(this.site, inside).result());
    }

    @Test
    void aRoomNeedsAGeneratorWithItsBase() {
        BlockPos room = room(0);
        BlockPos beside = new BlockPos(1, 2, 1);
        expect(Result.NONE, beside);
        generator(room);
        expect(Result.FOUND, beside);
        this.site.blocks.put(new BlockPos(1, 0, 1), "stone");
        expect(Result.NONE, beside);
    }

    @Test
    void oneDuctInTheWallConnectsTwoRooms() {
        BlockPos first = room(0);
        BlockPos second = room(4);
        generator(first);
        expect(Result.NONE, second);
        BlockPos duct = new BlockPos(2, 2, 0);
        this.site.blocks.put(duct, DUCT);
        expect(Result.FOUND, second);
        this.site.blocks.put(duct, "stone");
        expect(Result.NONE, second);
    }

    @Test
    void airGoesOnThroughSeveralRoomsUnlessOneIsOpen() {
        BlockPos first = room(0);
        room(4);
        BlockPos third = room(8);
        generator(first);
        ducts(2, 2, 2);
        ducts(6, 6, 2);
        expect(Result.FOUND, third);
        this.site.blocks.put(new BlockPos(4, 4, 0), "air");
        expect(Result.NONE, third);
    }

    @Test
    void aLineOfDuctsLeadsOverOpenGround() {
        BlockPos far = room(30);
        generator(new BlockPos(0, 1, 0));
        ducts(1, 28, 1);
        expect(Result.FOUND, far);
        this.site.blocks.remove(new BlockPos(15, 1, 0));
        expect(Result.NONE, far);
    }

    @Test
    void ductsMayEndAtTheMetalBelowTheGenerator() {
        BlockPos far = room(30);
        generator(new BlockPos(0, 1, 0));
        // Below the air of the room
        ducts(2, 29, 0);
        expect(Result.FOUND, far);
    }

    @Test
    void theLineHasALimit() {
        int end = AirSupply.MAX_DUCTS + 1;
        BlockPos far = room(end + 2);
        generator(new BlockPos(1, 1, 0));
        ducts(2, end, 1);
        expect(Result.FOUND, far);
        generator(new BlockPos(0, 1, 0));
        ducts(1, end, 1);
        expect(Result.NONE, far);
    }

    /** The far room is small, so it is found before the cave costs much. */
    @Test
    void aCaveOnTheWayDoesNotHideTheNextRoom() {
        BlockPos near = room(0, -30);
        BlockPos far = room(40, -30);
        for (int x = 3; x <= 37; x++) {
            for (int y = -45; y <= -15; y++) {
                for (int z = -15; z <= 15; z++) this.site.blocks.put(new BlockPos(x, y, z), "air");
            }
        }
        generator(near);
        ducts(2, 38, -30);
        expect(Result.FOUND, far);
        // The duct ends in the wall of the room, the generator does not touch it
        this.site.blocks.put(near, "air");
        generator(new BlockPos(0, -30, 1));
        AirSupply.Found found = supply(this.site, far);
        assertEquals(Result.FOUND, found.result());
        assertTrue(found.looked() < AirSupply.MAX_BLOCKS, "looked at " + found.looked());
    }

    @Test
    void theSearchEnds() {
        BlockPos room = room(0, -30);
        for (int x = 3; x <= 43; x++) {
            for (int y = -50; y <= -10; y++) {
                for (int z = -20; z <= 20; z++) this.site.blocks.put(new BlockPos(x, y, z), "air");
            }
        }
        ducts(2, 40, -30);
        AirSupply.Found found = supply(this.site, room);
        assertEquals(Result.NONE, found.result());
        assertTrue(found.looked() <= AirSupply.MAX_BLOCKS + AirSupply.MAX_DUCTS, "looked at " + found.looked());
    }

    @Test
    void whatIsNotLoadedIsUnknown() {
        BlockPos far = room(30);
        generator(new BlockPos(0, 1, 0));
        ducts(1, 28, 1);
        Set<BlockPos> notLoaded = new HashSet<>(Set.of(new BlockPos(10, 1, 0)));
        assertEquals(Result.UNKNOWN, supply(this.site, far, notLoaded).result());
        generator(new BlockPos(20, 1, 1));
        assertEquals(Result.FOUND, supply(this.site, far, notLoaded).result(), "another one is loaded");
    }

    /** A copy of the site with other blocks on top. */
    static AirScanTest.Site with(Map<BlockPos, String> blocks, Map<BlockPos, String> more) {
        Map<BlockPos, String> all = new HashMap<>(blocks);
        all.putAll(more);
        return new AirScanTest.Site(all);
    }
}
