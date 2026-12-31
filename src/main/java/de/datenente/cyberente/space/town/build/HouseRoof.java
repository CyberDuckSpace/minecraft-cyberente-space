package de.datenente.cyberente.space.town.build;

/** The roof of a house with its gables and its chimney, straight or crooked. Its ridge leads from the front to the back. */
final class HouseRoof {

    private static final String BRICK_STAIRS = "brick_stairs[facing=%s,half=%s,shape=straight]";

    /** Of the chimney. */
    private static final int CHIMNEY_X = -1;

    private final Plot plot;
    private final HouseKit.Style style;
    private final HouseShape shape;
    private final String tiles;
    private final int eaves;
    private final int back;
    private final int front;
    private final int from;
    private final int to;

    /**
     * @param eaves the height of its lowest row
     * @param back of the walls below it
     * @param front of the walls below it
     */
    HouseRoof(Plot plot, HouseKit.Style style, int eaves, int back, int front) {
        this.plot = plot;
        this.style = style;
        this.shape = style.shape();
        this.tiles = style.roof();
        this.eaves = eaves;
        this.back = back;
        this.front = front;
        int half = HouseKit.HALF + this.shape.bulge();
        this.from = this.shape.lean() - half;
        this.to = this.shape.lean() + half;
    }

    void build() {
        walls();
        int end = this.front + (this.shape.isOversized() ? 2 : 1);
        for (int x = this.back - 1; x <= end; x++) {
            for (int side = this.from - 1; side <= this.to + 1; side++) {
                tile(x, side);
                boolean isHigher = height(x, side) > height(x + (x < 0 ? 1 : -1), side);
                if (isHigher) closed(x, height(x, side) - 2, height(x, side), side);
            }
        }
        chimney();
    }

    /** Of the tile at this place. */
    int height(int x, int side) {
        return this.eaves + this.shape.height(side) + sag(x);
    }

    /** The ridge is lower in the middle, like the back of an old horse. */
    private int sag(int x) {
        if (!this.shape.isOversized()) return 0;
        if (x > this.front) return 2;
        return x == this.front || x < this.back ? 1 : 0;
    }

    /** From the upper floor up to the tiles. */
    private void walls() {
        String beam = "stripped_" + this.style.wood() + "_log[axis=y]";
        for (int x = this.back; x <= this.front; x++) {
            boolean isGable = x == this.back || x == this.front;
            for (int side = this.from; side <= this.to; side++) {
                boolean isWall = isGable || side == this.from || side == this.to;
                if (!isWall) continue;
                String block = side == this.shape.top() ? beam : this.style.wall();
                this.plot.fill(x, this.eaves + 1, side, x, height(x, side) - 1, side, block);
            }
        }
        this.plot.set(this.front, height(this.front, this.shape.top()) - 2, this.shape.top(), "glass");
    }

    private void tile(int x, int side) {
        int y = height(x, side);
        int outwards = side - this.shape.top();
        if (outwards == 0) {
            this.plot.set(x, y, side, this.tiles + "_slab[type=bottom]");
            closed(x, height(x, side + 1), y, side);
            return;
        }
        this.plot.set(
                x, y, side, this.tiles + "_stairs[facing=" + (outwards > 0 ? "north" : "south") + ",half=bottom,shape=straight]");
        boolean isEdge = side == this.from - 1 || side == this.to + 1;
        if (!isEdge) closed(x, height(x, side + Integer.signum(outwards)), y, side);
    }

    /** Where it is steep, or higher than in the middle, there would be a gap between a tile and the next lower one. */
    private void closed(int x, int lower, int y, int side) {
        this.plot.fill(x, lower + 1, side, x, y - 1, side, this.tiles + "_slab[type=double]");
    }

    // region Chimney
    private void chimney() {
        int side = this.shape.lean() + 2;
        int top = this.eaves + this.shape.height(this.shape.top()) + 1;
        if (!this.shape.isBent()) {
            this.plot.fill(CHIMNEY_X, HouseKit.BEAM + 1, side, CHIMNEY_X, top, side, "bricks");
            smoke(top + 1, side);
            return;
        }
        int bend = height(CHIMNEY_X, side) + 2;
        this.plot.fill(CHIMNEY_X, HouseKit.BEAM + 1, side, CHIMNEY_X, bend, side, "bricks");
        shift(bend, side, 1);
        this.plot.fill(CHIMNEY_X, bend + 1, side + 1, CHIMNEY_X, bend + 3, side + 1, "bricks");
        shift(bend + 3, side + 1, -1);
        this.plot.fill(CHIMNEY_X, bend + 4, side, CHIMNEY_X, bend + 5, side, "bricks");
        smoke(bend + 6, side);
    }

    /** From here on it goes up one block further to the side. */
    private void shift(int y, int side, int step) {
        String towards = step > 0 ? "south" : "north";
        String away = step > 0 ? "north" : "south";
        this.plot.set(CHIMNEY_X, y, side + step, BRICK_STAIRS.formatted(away, "top"));
        this.plot.set(CHIMNEY_X, y + 1, side, BRICK_STAIRS.formatted(towards, "bottom"));
    }

    private void smoke(int y, int side) {
        this.plot.set(CHIMNEY_X, y, side, "campfire[facing=north,lit=true,signal_fire=false]");
    }
    // endregion
}
