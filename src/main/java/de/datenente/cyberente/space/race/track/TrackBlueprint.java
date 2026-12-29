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
package de.datenente.cyberente.space.race.track;

import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * The blocks of a course: a road that floats in the void, with kerbs that no car gets over (an invisible wall stands on them)
 * and scenery beside it. Lamps in the kerbs show the gates.
 *
 * <pre>
 *   scenery | ground | kerb | road | road | kerb | ground | scenery
 * </pre>
 *
 * Pure data without the Bukkit API, so the courses can be tested.
 */
public final class TrackBlueprint {

    static final double KERB_WIDTH = 1.5;

    /** The ground beside the kerbs. */
    private static final double VERGE = 5;

    /** On the kerb, higher than a car can climb. */
    static final String WALL = "barrier";

    static final int WALL_HEIGHT = 2;

    private static final String LAMP = "sea_lantern";
    private static final String LIGHT = "white_concrete";
    private static final String DARK = "black_concrete";

    private static final double STEP = 0.5;

    /** The road between two gates. */
    private static final double GATE_DISTANCE = 40;

    /** The kerb changes its color after so many blocks. */
    private static final int KERB_LENGTH = 4;

    /** The checkered line at the start. */
    private static final double LINE_WIDTH = 1.5;

    private static final double GATE_WIDTH = 1;

    /** Between two things beside the road, and from the kerb to their middle. */
    private static final int SCENERY_DISTANCE = 13;

    private static final double SCENERY_SIDE = 3;

    /** So far from the middle the {@link Scenery} reaches. */
    private static final int SCENERY_REACH = 2;

    /** The arch above the start. */
    private static final int ARCH_HEIGHT = 7;

    /**
     * What is next to a block column.
     *
     * @param distance to the middle of the road
     * @param place there, see {@link Centerline}
     */
    private record Column(double distance, double place) {}

    private final TrackTheme theme;
    private final Centerline line;
    private final HeightProfile heights;
    private final double halfWidth;
    private final int gates;

    /** By x and z, y is 0. */
    private final Map<BlockPos, Column> columns = new HashMap<>();

    private final Map<BlockPos, String> blocks = new LinkedHashMap<>();

    private TrackBlueprint(TrackPlan plan) {
        this.theme = plan.theme();
        this.line = plan.line();
        this.heights = plan.usedVariant().heights(this.line.length());
        this.halfWidth = plan.usedVariant().halfWidth();
        this.gates = (int) Math.round(this.line.length() / GATE_DISTANCE);
    }

    /** Takes a moment for long courses: not on the thread of a world. */
    public static Track create(TrackPlan plan) {
        TrackBlueprint blueprint = new TrackBlueprint(plan);
        blueprint.survey();
        blueprint.columns.forEach(blueprint::build);
        blueprint.arch();
        blueprint.scenery();
        return new Track(
                plan,
                blueprint.line,
                blueprint.halfWidth,
                Collections.unmodifiableMap(blueprint.blocks),
                blueprint.gates(),
                StartGrid.on(blueprint.line, blueprint.heights));
    }

    private List<Gate> gates() {
        return IntStream.range(0, this.gates)
                .mapToDouble(gate -> gate * this.line.length() / this.gates)
                .mapToObj(place -> new Gate(
                        place,
                        new Spot(this.line.at(place), this.heights.top(place), this.line.headingAt(place)),
                        this.halfWidth + KERB_WIDTH))
                .toList();
    }

    // region Road
    private double kerbEdge() {
        return this.halfWidth + KERB_WIDTH;
    }

    /** Every column belongs to the part of the road that is closest. */
    private void survey() {
        double reach = kerbEdge() + VERGE;
        for (double place = 0; place < this.line.length(); place += STEP) {
            Point middle = this.line.at(place);
            for (int x = (int) Math.floor(middle.x() - reach); x <= middle.x() + reach; x++) {
                for (int z = (int) Math.floor(middle.z() - reach); z <= middle.z() + reach; z++) {
                    double distance = middle.distance(new Point(x + 0.5, z + 0.5));
                    if (distance > reach) continue;
                    this.columns.merge(
                            new BlockPos(x, 0, z),
                            new Column(distance, place),
                            (old, other) -> other.distance() < old.distance() ? other : old);
                }
            }
        }
    }

    private void build(BlockPos at, Column column) {
        int height = this.heights.at(column.place());
        int full = height / 2;
        set(at, full - 1, this.theme.ground());
        if (column.distance() <= this.halfWidth) {
            set(at, full, road(at, column));
            if (height % 2 == 1) set(at, full + 1, this.theme.slab() + "[type=bottom]");
            return;
        }
        set(at, full, this.theme.ground());
        if (column.distance() > kerbEdge()) return;
        set(at, full + 1, kerb(column.place()));
        for (int up = 0; up < WALL_HEIGHT; up++) set(at, full + 2 + up, WALL);
    }

    private String road(BlockPos at, Column column) {
        if (fromStart(column.place()) > LINE_WIDTH) return this.theme.road();
        return Math.floorMod(at.x() + at.z(), 2) == 0 ? LIGHT : DARK;
    }

    private String kerb(double place) {
        double distance = this.line.length() / this.gates;
        double fromGate = Math.abs(Math.IEEEremainder(place, distance));
        if (fromGate <= GATE_WIDTH) return LAMP;
        return this.theme.kerb((int) (place / KERB_LENGTH) % 2 == 1);
    }

    private double fromStart(double place) {
        return Math.min(place, this.line.length() - place);
    }
    // endregion

    // region Beside the road
    private void arch() {
        double heading = this.line.headingAt(0);
        double half = kerbEdge() + 1;
        for (double side = -half; side <= half; side += STEP) {
            Point point = this.line.at(0).ahead(heading, 0, side);
            BlockPos at = column(point);
            boolean isPost = Math.abs(side) > kerbEdge();
            for (int y = isPost ? 1 : ARCH_HEIGHT; y <= ARCH_HEIGHT + 1; y++) {
                boolean isLight = Math.floorMod(at.x() + at.z() + y, 2) == 0;
                this.blocks.putIfAbsent(new BlockPos(at.x(), y, at.z()), isLight ? LIGHT : DARK);
            }
        }
    }

    private void scenery() {
        int count = (int) (this.line.length() / SCENERY_DISTANCE);
        double side = kerbEdge() + SCENERY_SIDE;
        for (int index = 1; index < count; index++) {
            double place = index * this.line.length() / count;
            Point middle = this.line.at(place).ahead(this.line.headingAt(place), 0, index % 2 == 0 ? side : -side);
            BlockPos at = column(middle);
            if (!isBesideRoad(at)) continue;
            int ground = this.heights.at(place) / 2 + 1;
            this.theme
                    .scenery()
                    .build(index, (x, y, z, block) -> stand(at.x() + x, ground + y, at.z() + z, block, y == 0));
        }
    }

    /** The lowest blocks reach down to the ground, which may be lower there on a slope. */
    private void stand(int x, int y, int z, String block, boolean isLowest) {
        Column column = this.columns.get(new BlockPos(x, 0, z));
        if (column == null) return;
        int ground = this.heights.at(column.place()) / 2 + 1;
        for (int down = isLowest ? Math.min(ground, y) : y; down <= y; down++) {
            this.blocks.putIfAbsent(new BlockPos(x, down, z), block);
        }
    }

    /** Whether nothing of it would be above a road, also not above another part of it. */
    private boolean isBesideRoad(BlockPos at) {
        for (int x = -SCENERY_REACH; x <= SCENERY_REACH; x++) {
            for (int z = -SCENERY_REACH; z <= SCENERY_REACH; z++) {
                Column column = this.columns.get(new BlockPos(at.x() + x, 0, at.z() + z));
                if (column != null && column.distance() <= kerbEdge()) return false;
            }
        }
        return true;
    }
    // endregion

    private static BlockPos column(Point point) {
        return new BlockPos((int) Math.floor(point.x()), 0, (int) Math.floor(point.z()));
    }

    private void set(BlockPos column, int y, String block) {
        this.blocks.put(new BlockPos(column.x(), y, column.z()), block);
    }
}
