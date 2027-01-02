package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.Turn;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Movement;
import org.bukkit.block.BlockFace;

/** Where a building stands and where its front looks. Inside, x leads out of the front and z along it. */
final class Plot {

    private final TownDraft town;
    private final BlockPos middle;
    private final BlockFace front;
    private final Turn turn;

    Plot(TownDraft town, int x, int z, BlockFace front) {
        this.town = town;
        this.middle = new BlockPos(x, 0, z);
        this.front = front;
        this.turn = Turn.outwards(front);
    }

    private BlockPos place(int x, int y, int z) {
        return this.turn.place(new BlockPos(x, y, z)).plus(this.middle);
    }

    /** @param block with its directions as if the front looked to the east */
    void set(int x, int y, int z, String block) {
        BlockPos pos = place(x, y, z);
        this.town.set(pos.x(), pos.y(), pos.z(), this.turn.block(block));
    }

    void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, String block) {
        for (int x = fromX; x <= toX; x++) {
            for (int y = fromY; y <= toY; y++) {
                for (int z = fromZ; z <= toZ; z++) set(x, y, z, block);
            }
        }
    }

    /** Like {@link #set}, but only where nothing is yet. */
    void add(int x, int y, int z, String block) {
        BlockPos pos = place(x, y, z);
        this.town.add(pos.x(), pos.y(), pos.z(), this.turn.block(block));
    }

    /** See {@link TownDraft#keepView}. */
    void keepView(int x, int z) {
        BlockPos pos = place(x, 0, z);
        this.town.keepView(pos.x(), pos.z());
    }

    /**
     * A sign on a wall.
     *
     * @param look where it looks, as if the front looked to the east
     * @param text the key of its text
     */
    void sign(int x, int y, int z, String wood, BlockFace look, String text) {
        BlockPos pos = place(x, y, z);
        this.town.sign(pos.x(), pos.y(), pos.z(), wood, this.turn.side(look), text);
    }

    /** Somebody who looks out of the front. */
    void spot(String id, Kind kind, int x, int z) {
        spot(id, kind, x, 1, z);
    }

    void spot(String id, Kind kind, int x, int y, int z) {
        BlockPos pos = place(x, y, z);
        this.town.spot(id, kind, pos.x(), pos.y(), pos.z(), this.front);
    }

    /** A home with its door. */
    void home(int number, int insideX, int outsideX) {
        spot("home_" + number, Kind.HOME, insideX, 0);
        spot("door_" + number, Kind.DOOR, outsideX, 0);
        this.town.way(Movement.DOOR, "home_" + number, "door_" + number);
    }

    /** A door that is closed, in a wall across the front. */
    void door(int x, String wood) {
        String door = wood + "_door[facing=west,half=%s,hinge=left,open=false,powered=false]";
        set(x, 1, 0, door.formatted("lower"));
        set(x, 2, 0, door.formatted("upper"));
    }
}
