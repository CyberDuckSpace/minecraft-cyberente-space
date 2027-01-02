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
package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.TownLayout.Spot;
import de.datenente.cyberente.space.town.build.Refit.Change;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The letter boxes at the houses: a shelf with empty compartments. Until Space 3.1.0 they were bee hives, for which other plugins show
 * their honey.
 */
public final class LetterBoxes {

    /** In a {@link Plot}, towards the street. */
    static final String BLOCK = "chiseled_bookshelf[facing=east,slot_0_occupied=false,slot_1_occupied=false,"
            + "slot_2_occupied=false,slot_3_occupied=false,slot_4_occupied=false,slot_5_occupied=false]";

    /** The same for the stall with honey, which has lost its hive as well. */
    static final String HONEY = "honey_block";

    private static final String HIVE = "beehive[facing=%s,honey_level=0]";

    /** Beside the counter. */
    private static final Change STALL = new Change(new BlockPos(-37, 1, 6), HIVE.formatted("north"), HONEY);

    private LetterBoxes() {}

    /** One for each, so what somebody has changed at one of them does not keep the others. */
    public static List<Refit> refits() {
        TownBlueprint town = TownBlueprint.create();
        Map<BlockPos, String> blocks = town.blocks();
        Stream<Refit> boxes =
                town.layout().spots(Kind.LETTER_BOX).stream().map(box -> refit(box, blocks.get(box.feet())));
        return Stream.concat(boxes, Stream.of(new Refit("the stall with honey", List.of(STALL))))
                .toList();
    }

    private static Refit refit(Spot box, String now) {
        String facing = now.replaceAll(".*facing=(\\w+).*", "$1");
        return new Refit(box.id(), List.of(new Change(box.feet(), HIVE.formatted(facing), now)));
    }
}
