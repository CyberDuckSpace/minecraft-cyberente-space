package de.datenente.cyberente.space.town.build;

/**
 * How straight a house was built. The ground floor is the same everywhere, only what is above it leans, sticks out or sags.
 *
 * @param lean how far the upper floor and the roof are moved along the front
 * @param bulge how far the upper floor sticks out on both sides
 * @param roof heights above the eaves, from the ridge outwards
 * @param ridge how far the ridge is moved out of the middle of the upper floor
 * @param isOversized a roof with a sagging ridge that sticks out further over the street
 * @param isBent for the chimney
 */
record HouseShape(int lean, int bulge, int[] roof, int ridge, boolean isOversized, boolean isBent) {

    private static final int[] GABLE = {4, 3, 2, 1, 0};
    private static final int[] WIDE = {5, 4, 3, 2, 1, 0};
    private static final int[] LOPSIDED = {6, 5, 4, 3, 2, 1, 0};

    /** Like the hat of a wizard. */
    private static final int[] HAT = {8, 5, 3, 1, 0};

    static final HouseShape STRAIGHT = new HouseShape(0, 0, GABLE, 0, false, false);
    static final HouseShape LEANING_LEFT = new HouseShape(-1, 0, GABLE, 0, true, true);
    static final HouseShape LEANING_RIGHT = new HouseShape(1, 0, GABLE, 0, true, true);
    static final HouseShape TOP_HEAVY = new HouseShape(0, 1, WIDE, 0, true, true);
    static final HouseShape SLOPING_LEFT = new HouseShape(0, 0, LOPSIDED, 2, false, true);
    static final HouseShape SLOPING_RIGHT = new HouseShape(0, 0, LOPSIDED, -2, false, true);
    static final HouseShape POINTED = new HouseShape(0, 0, HAT, 0, false, true);

    /** Where the ridge is along the front. */
    int top() {
        return this.lean + this.ridge;
    }

    /** Above the eaves, at a place along the front. */
    int height(int side) {
        return this.roof[Math.abs(side - top())];
    }

    boolean isCrooked() {
        return !equals(STRAIGHT);
    }
}
