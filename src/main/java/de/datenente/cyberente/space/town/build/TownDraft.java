package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.TownLayout.Way;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.block.BlockFace;

/** The town while it is drawn: its blocks, its spots and its ways. Everything is relative to the middle, y = 0 is the ground. */
final class TownDraft {

    private static final int HEAD_ROOM = 3;

    private final int radius;
    private final StationCanvas canvas = new StationCanvas();
    private final Map<BlockPos, String> signs = new HashMap<>();
    private final List<Spot> spots = new ArrayList<>();
    private final List<BlockPos> views = new ArrayList<>();
    private final List<Way> ways = new ArrayList<>();

    TownDraft(int radius) {
        this.radius = radius;
    }

    int radius() {
        return this.radius;
    }

    // region Blocks
    void set(int x, int y, int z, String block) {
        this.canvas.set(x, y, z, block);
    }

    /** For what is added at the end: it must not cut a hole into something else. */
    void add(int x, int y, int z, String block) {
        String before = at(x, y, z);
        if (!before.equals(StationCanvas.AIR)) {
            throw new IllegalStateException(block + " at " + x + " " + y + " " + z + " replaces " + before);
        }
        set(x, y, z, block);
    }

    /**
     * A sign on a wall, where nothing is yet.
     *
     * @param look where it looks
     * @param text the key of its text
     */
    void sign(int x, int y, int z, String wood, BlockFace look, String text) {
        add(x, y, z, wood + "_wall_sign[facing=" + look.name().toLowerCase(Locale.ROOT) + ",waterlogged=false]");
        this.signs.put(new BlockPos(x, y, z), text);
    }

    void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, String block) {
        this.canvas.fill(new BlockPos(fromX, fromY, fromZ), new BlockPos(toX, toY, toZ), block);
    }

    String at(int x, int y, int z) {
        return this.canvas.blocks().getOrDefault(new BlockPos(x, y, z), StationCanvas.AIR);
    }

    /** Whether nothing stands in this column up to the height of a head. */
    boolean isEmpty(int x, int z) {
        for (int y = 1; y <= HEAD_ROOM; y++) {
            if (!at(x, y, z).equals(StationCanvas.AIR)) return false;
        }
        return true;
    }

    /** Keys of the texts. */
    Map<BlockPos, String> signs() {
        return Map.copyOf(this.signs);
    }

    Map<BlockPos, String> blocks() {
        return Joints.join(this.canvas.blocks());
    }
    // endregion

    // region Spots and ways
    /** @param look where somebody looks who stands there */
    void spot(String id, Kind kind, int x, int y, int z, BlockFace look) {
        this.spots.add(new Spot(id, kind, new BlockPos(x, y, z), yaw(look)));
    }

    void crossing(String id, int x, int z) {
        spot(id, Kind.CROSSING, x, 1, z, BlockFace.SOUTH);
    }

    static float yaw(BlockFace look) {
        return switch (look) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> -90;
            default -> throw new IllegalArgumentException(look.name());
        };
    }

    void way(Movement movement, String from, String to) {
        this.ways.add(new Way(from, to, movement));
    }

    /** From each spot to the next one, on foot. */
    void walk(String... ids) {
        chain(Movement.WALK, ids);
    }

    void swim(String... ids) {
        chain(Movement.SWIM, ids);
    }

    private void chain(Movement movement, String... ids) {
        for (int i = 1; i < ids.length; i++) way(movement, ids[i - 1], ids[i]);
    }

    /** No trees around this place: they would hide what is worth looking at. */
    void keepView(int x, int z) {
        this.views.add(new BlockPos(x, 0, z));
    }

    boolean isInView(int x, int z, double distance) {
        return this.views.stream().anyMatch(view -> Math.hypot(view.x() - x, view.z() - z) <= distance);
    }

    /** Whether a way or a spot is this close to a column. */
    boolean isNearWay(int x, int z, double distance) {
        TownLayout layout = layout();
        boolean isAtSpot = this.spots.stream()
                .anyMatch(spot -> Math.hypot(spot.feet().x() - x, spot.feet().z() - z) <= distance);
        return isAtSpot
                || this.ways.stream()
                        .anyMatch(way -> distance(
                                        layout.spot(way.from()).orElseThrow().feet(),
                                        layout.spot(way.to()).orElseThrow().feet(),
                                        x,
                                        z)
                                <= distance);
    }

    private static double distance(BlockPos from, BlockPos to, int x, int z) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double length = dx * dx + dz * dz;
        double along = length == 0 ? 0 : Math.clamp(((x - from.x()) * dx + (z - from.z()) * dz) / length, 0, 1);
        return Math.hypot(from.x() + along * dx - x, from.z() + along * dz - z);
    }

    TownLayout layout() {
        return new TownLayout(this.radius, this.spots, this.ways);
    }
    // endregion
}
