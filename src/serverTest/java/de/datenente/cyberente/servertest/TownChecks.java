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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;

/** Quakenburg: built near the station of the earth when it is switched on, protected and with a warp. */
final class TownChecks {

    private static final String EARTH = "earth";
    private static final String MARK = "quakenburg_town";
    private static final String WARP = "quakenburg";

    /** Around the middle of the station of the earth. */
    private static final int STATION = 40;

    private final SpaceServerTest server;
    private final BaseChecks bases;

    TownChecks(SpaceServerTest server, BaseChecks bases) {
        this.server = server;
        this.bases = bases;
    }

    void run() {
        this.server.check("without its switch there is no town", () -> {
            this.server.space("enable earth");
            this.server.built(() -> this.bases.isDone(EARTH, "earth_station"), "no station");
            isTrue(this.bases.mark(EARTH, MARK) == null, "it has a place");
            isTrue(SpaceServerTest.warps().find(WARP).isEmpty(), "there is a warp");
        });
        this.server.check("the town is built and leaves the station as it is", () -> {
            List<String> before = station();
            this.server.space("enable duck_town");
            this.server.built(() -> this.bases.isDone(EARTH, MARK), "no town");
            eventually(() -> SpaceServerTest.warps().find(WARP).isPresent(), "no warp");
            String changes = changes(before, station());
            isTrue(changes.isEmpty(), "the station is not the same: " + changes);
        });
        this.server.check(
                "a finished town of version 2.7.0 gets the cable car, but nobody loses what he has built",
                () -> new TownRefitChecks(this.server, this.bases).run());
        this.server.check(
                "a finished town of version 3.1.0 gets the ledges and the letter boxes",
                () -> new TownRefitChecks(this.server, this.bases).goOn());
        this.server.check("every block of the town is where it belongs", this::isComplete);
        this.server.check("the signs of the town are written and everything holds", this::isReadable);
        new TownBenchChecks(this.server, this.bases).run();
        this.server.check(
                "a charging pad comes into the finished town",
                () -> new PadChecks(this.server).town(earth(), this.bases.mark(EARTH, MARK)));
        this.server.check("the town is protected, the land behind it is not", () -> {
            isTrue(this.bases.isProtected(town(0, 0, 0)), "the middle");
            isTrue(this.bases.isProtected(town(0, 1, TownBlueprint.RADIUS)), "the edge");
            int far = 3 * TownBlueprint.RADIUS;
            int[] station = this.bases.mark(EARTH, "earth_station");
            int[] town = this.bases.mark(EARTH, MARK);
            // On the side that is away from the station
            int dx = Integer.signum(town[0] - station[0]) * far;
            int dz = Integer.signum(town[2] - station[2]) * far;
            isTrue(!this.bases.isProtected(town(dx, 0, dz)), "far away");
        });
        TownRoadChecks road = new TownRoadChecks(this.server, this.bases);
        this.server.check("a road leads to the town", () -> road.isLaid(EARTH));
        road.otherLandscapes();
        this.server.check(
                "its missions can be done and paid, and the market sells",
                () -> new TownMissionChecks(this.server, earth(), this.bases.mark(EARTH, MARK)).run());
        this.server.check("two players race against each other with duck boats", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            new PondRaceChecks(this.server, earth(), this.bases.mark(EARTH, MARK)).race();
        });
        this.server.check("a duckling rides along in the gondola of its owner", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            new TownDucklingChecks(this.server, earth(), this.bases.mark(EARTH, MARK)).run();
        });
        this.server.check("a visitor is greeted, guided and served by the ducks he clicks", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            new TownVisitChecks(this.server, earth(), this.bases.mark(EARTH, MARK)).run();
        });
        new BaseMenuChecks(this.server).town(this::arrival);
        new TownDiscoveryChecks(this.server, this::earth, this::arrival).run();
        this.server.check("the town is there for Bedrock", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            new BedrockTownChecks(this.server, earth(), this.bases.mark(EARTH, MARK)).run();
        });
        // As the visitor
        if (ServerTestPlugin.DATABASE) workshop();
        this.server.check("switched off the town stays and stays protected, without the warp", () -> {
            this.server.space("disable duck_town");
            eventually(() -> SpaceServerTest.warps().find(WARP).isEmpty(), "still a warp");
            isTrue(this.bases.isDone(EARTH, MARK), "it is gone");
            isTrue(this.bases.isProtected(town(0, 0, 0)), "not protected");
        });
        new BaseMenuChecks(this.server).withoutTown();
        this.server.check("the earth is switched off again", () -> this.server.space("disable earth"));
    }

    private Location arrival() throws Exception {
        BlockPos arrival = TownBlueprint.create()
                .layout()
                .spot(TownBlueprint.ARRIVAL)
                .orElseThrow()
                .feet();
        return town(arrival.x(), arrival.y(), arrival.z()).add(0.5, 0, 0.5);
    }

    private void workshop() {
        AtomicReference<TownWorkshopChecks> checks = new AtomicReference<>();
        this.server.check(
                "the workshop is there",
                () -> checks.set(new TownWorkshopChecks(this.server, earth(), this.bases.mark(EARTH, MARK))));
        if (checks.get() != null) checks.get().run();
    }

    private void isComplete() throws Exception {
        compare(TownBlueprint.create().blocks(), this::differences);
    }

    /** Nothing of it pops off when a neighbour changes. */
    private void isReadable() throws Exception {
        TownBlueprint town = TownBlueprint.create();
        compare(
                town.signs(),
                blocks -> blocks.keySet().stream()
                        .filter(place -> !(place.getBlock().getState() instanceof Sign sign)
                                || sign.getSide(Side.FRONT).lines().stream().allMatch(Component.empty()::equals)
                                || !sign.isWaxed())
                        .map(place -> "no text at " + place.toVector())
                        .toList());
        compare(
                town.blocks(),
                blocks -> blocks.keySet().stream()
                        .map(Location::getBlock)
                        .filter(block -> !block.getBlockData().isSupported(block))
                        .map(block -> block.getType() + " falls off at "
                                + block.getLocation().toVector())
                        .toList());
    }

    /** @param problems of blocks in the same chunk, asked on the thread of its region */
    private void compare(Map<BlockPos, String> wanted, Function<Map<Location, String>, List<String>> problems)
            throws Exception {
        Map<Long, Map<Location, String>> chunks = new HashMap<>();
        World earth = earth();
        int[] mark = this.bases.mark(EARTH, MARK);
        for (Map.Entry<BlockPos, String> block : wanted.entrySet()) {
            BlockPos pos = block.getKey();
            Location place = new Location(earth, mark[0] + pos.x(), mark[1] + pos.y(), mark[2] + pos.z());
            chunks.computeIfAbsent(Chunk.getChunkKey(place), key -> new HashMap<>())
                    .put(place, block.getValue());
        }
        List<String> wrong = new ArrayList<>();
        for (Map<Location, String> blocks : chunks.values()) {
            Location any = blocks.keySet().iterator().next();
            this.bases.isProtected(any);
            wrong.addAll(this.server.at(any, () -> problems.apply(blocks)));
        }
        isTrue(
                wrong.isEmpty(),
                wrong.size() + " blocks: " + wrong.stream().limit(5).toList());
    }

    private List<String> differences(Map<Location, String> blocks) {
        List<String> wrong = new ArrayList<>();
        blocks.forEach((place, wanted) -> {
            BlockData data = this.server.getServer().createBlockData(wanted);
            Block block = place.getBlock();
            // Grass spreads, leaves count their distance and water flows
            if (data.getMaterial() == block.getType()) return;
            // A sheep has been here
            if (data.getMaterial() == Material.GRASS_BLOCK && block.getType() == Material.DIRT) return;
            wrong.add(wanted + " is " + block.getType() + " at " + place.toVector());
        });
        return wrong;
    }

    /** All blocks around the middle of the station. */
    private List<String> station() throws Exception {
        World earth = earth();
        int[] mark = this.bases.mark(EARTH, "earth_station");
        List<String> types = new ArrayList<>();
        for (int x = (mark[0] - STATION) >> 4; x <= (mark[0] + STATION) >> 4; x++) {
            for (int z = (mark[2] - STATION) >> 4; z <= (mark[2] + STATION) >> 4; z++) {
                Location corner = new Location(earth, x << 4, mark[1], z << 4);
                this.bases.isProtected(corner);
                types.add(this.server.at(corner, () -> types(corner)));
            }
        }
        return types;
    }

    /** The first blocks that differ, as "part/index: before > after". */
    private static String changes(List<String> before, List<String> after) {
        List<String> changes = new ArrayList<>();
        for (int part = 0; part < before.size(); part++) {
            String[] old = before.get(part).split(" ", -1);
            String[] now = after.get(part).split(" ", -1);
            for (int i = 0; i < old.length; i++) {
                if (!old[i].equals(now[i])) changes.add(part + "/" + i + ": " + old[i] + " > " + now[i]);
            }
        }
        return String.join(", ", changes.subList(0, Math.min(10, changes.size())));
    }

    private static String types(Location corner) {
        StringBuilder types = new StringBuilder();
        for (int i = 0; i < 16 * 16 * 24; i++) {
            Block block = corner.getBlock().getRelative(i & 15, (i >> 8) - 2, i >> 4 & 15);
            // Grass grows on dirt and dies back to it on its own
            Material type = block.getType() == Material.GRASS_BLOCK ? Material.DIRT : block.getType();
            types.append(type.isOccluding() ? type.name() : "").append(' ');
        }
        return types.toString();
    }

    private World earth() throws Exception {
        return this.server.onServer(() -> SpaceServerTest.world(EARTH));
    }

    private Location town(int dx, int dy, int dz) throws Exception {
        int[] mark = this.bases.mark(EARTH, MARK);
        return new Location(earth(), mark[0] + dx, mark[1] + dy, mark[2] + dz);
    }
}
