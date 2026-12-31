package de.datenente.cyberente.space.town.build;

import java.util.List;
import java.util.Map;

/**
 * Something drawn with blocks that stands upright and looks to the front, like the big signs on the roofs.
 *
 * @param rows from the top to the bottom, all of the same odd length; a dot is nothing
 * @param colors the block of each letter
 */
record Picture(List<String> rows, Map<Character, String> colors) {

    private static final char NOTHING = '.';

    Picture {
        rows = List.copyOf(rows);
        colors = Map.copyOf(colors);
    }

    /** @param y of the lowest row */
    void draw(Plot plot, int x, int y) {
        for (int row = 0; row < this.rows.size(); row++) {
            String letters = this.rows.get(row);
            for (int column = 0; column < letters.length(); column++) {
                char letter = letters.charAt(column);
                if (letter == NOTHING) continue;
                plot.add(x, y + this.rows.size() - 1 - row, column - letters.length() / 2, this.colors.get(letter));
            }
        }
    }
}
