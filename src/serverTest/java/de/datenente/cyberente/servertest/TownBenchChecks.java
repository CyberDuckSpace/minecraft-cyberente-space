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
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.suit.bench.BenchBlock;
import de.datenente.cyberente.space.suit.bench.BenchLook;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.persistence.PersistentDataType;

/** The upgrade bench comes into a town that was finished before there was one, as those of version 2.7.0. */
final class TownBenchChecks {

    private static final NamespacedKey LOOK = new NamespacedKey("cyberente", "quakenburg_bench_look");

    /** As in {@link BenchLook#TOWN}. */
    private static final Set<BlockFace> SKIN = Set.of(BlockFace.NORTH, BlockFace.SOUTH);

    private final SpaceServerTest server;
    private final BaseChecks bases;

    TownBenchChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    void run() {
        this.server.check("a finished town of version 2.7.0 gets the bench", () -> {
            isTrue(look() == null && !isBench(0), "it has one already");
            Material floor = type(place(0).getRelative(BlockFace.DOWN));
            switchOn(true);
            eventually(() -> look() != null, "no bench");
            isTrue(isBench(0), "it is " + type(place(0)));
            isTrue(!isBench(1) && !isBench(2), "more than one");
            isTrue(floor == type(place(0).getRelative(BlockFace.DOWN)), "another floor");
            Location bench = place(0).getLocation();
            SpaceServerTest.load(this.server, bench, true);
            eventually(() -> SpaceServerTest.labels(this.server, bench, "Upgrade-Bank") == 1, "no text");
            SpaceServerTest.load(this.server, bench, false);
            isTrue(look().equals("TOWN") && skin().equals(SKIN), "it looks like " + look() + skin());
            isTrue(this.bases.isProtected(place(0).getLocation()), "not protected");
        });
        this.server.check("the bench of the town gets its look once the pack has it", () -> {
            // The test server has a pack of the future; this is from before
            Block bench = place(0);
            this.server.at(bench.getLocation(), () -> {
                MultipleFacing faces = (MultipleFacing) bench.getBlockData();
                SKIN.forEach(face -> faces.setFace(face, false));
                bench.setBlockData(faces, false);
                return true;
            });
            this.server.onServer(() -> {
                world().getPersistentDataContainer().set(LOOK, PersistentDataType.STRING, BenchLook.NORMAL.name());
                return true;
            });
            switchOn(false);
            switchOn(true);
            eventually(() -> skin().equals(SKIN), "still the normal one");
            eventually(() -> look().equals("TOWN"), "not remembered");
        });
        this.server.check("the bench of the town is built only once", () -> {
            clear(0);
            switchOn(false);
            switchOn(true);
            Thread.sleep(2000);
            isTrue(!isBench(0) && !isBench(1), "built again");
        });
        this.server.check("what players have changed in the workshop stays", () -> {
            switchOn(false);
            // As if there had never been one
            this.server.onServer(() -> {
                world().getPersistentDataContainer().remove(LOOK);
                return true;
            });
            set(place(0), Material.BARREL);
            Block floor = place(1).getRelative(BlockFace.DOWN);
            Material before = type(floor);
            set(floor, Material.GOLD_BLOCK);
            switchOn(true);
            eventually(() -> look() != null, "not finished");
            isTrue(type(place(0)) == Material.BARREL && type(floor) == Material.GOLD_BLOCK, "something is gone");
            isTrue(!isBench(1) && isBench(2), "not at the third place");
            set(floor, before);
            clear(0);
        });
        this.server.check("the bench of the town is switched off", () -> switchOn(false));
    }

    private void switchOn(boolean isOn) throws Exception {
        if (isOn) this.server.space("enable " + Feature.SUIT.word());
        this.server.space((isOn ? "enable " : "disable ") + Feature.SUIT_MODULES.word());
        if (!isOn) this.server.space("disable " + Feature.SUIT.word());
    }

    private static World world() {
        return SpaceServerTest.world("earth");
    }

    private String look() throws Exception {
        return this.server.onServer(() -> world().getPersistentDataContainer().get(LOOK, PersistentDataType.STRING));
    }

    private Block place(int number) throws Exception {
        Spot spot = TownBlueprint.benches().get(number);
        BlockPos feet = spot.feet();
        int[] town = this.bases.mark("earth", "quakenburg_town");
        return this.server
                .onServer(TownBenchChecks::world)
                .getBlockAt(town[0] + feet.x(), town[1] + feet.y(), town[2] + feet.z());
    }

    private Set<BlockFace> skin() throws Exception {
        Block bench = place(0);
        return this.server.at(bench.getLocation(), () -> ((MultipleFacing) bench.getBlockData()).getFaces());
    }

    private boolean isBench(int number) throws Exception {
        Block block = place(number);
        return this.server.at(block.getLocation(), () -> BenchBlock.isBench(block));
    }

    private Material type(Block block) throws Exception {
        return this.server.at(block.getLocation(), block::getType);
    }

    private void set(Block block, Material type) throws Exception {
        this.server.at(block.getLocation(), () -> {
            block.setType(type);
            return true;
        });
    }

    private void clear(int number) throws Exception {
        set(place(number).getRelative(BlockFace.UP), Material.AIR);
        set(place(number), Material.AIR);
    }
}
