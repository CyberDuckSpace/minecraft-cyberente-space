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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationCanvas;
import java.util.List;

/**
 * The {@link Hall} for trade, in the south-west: a coin in the floor and two stalls, one for the bank with its vault and one for the
 * auction house with its goods. Who works there stands behind a counter.
 */
final class TradeHallBlueprint {

    private static final int DIRECTION_X = -1;
    private static final int DIRECTION_Z = 1;
    private static final String COLOR = "yellow";

    /** From the middle of the hall. */
    private static final int COUNTER = 5;

    private static final int CLERK = COUNTER + 1;
    private static final int BACK = COUNTER + 3;

    /** Half the width of a stall, pillars included. */
    private static final int HALF = 3;

    private static final int ROOF = 5;

    /** Of the edge of the roof, for the name of the stall. */
    private static final double ROOF_FRONT = 2 * HALF;

    private static final int COIN = 3;

    private static final List<String> GOODS = List.of("magenta", "lime", "cyan", "orange", "light_blue");

    static final BlockPos BANK = Hall.at(DIRECTION_X, DIRECTION_Z, CLERK, 1, 0);
    static final BlockPos AUCTION = Hall.at(DIRECTION_X, DIRECTION_Z, 0, 1, CLERK);

    /** Beside the stall of the auction house, where the hall is free. */
    static final BlockPos BOARD = Hall.at(DIRECTION_X, DIRECTION_Z, -6, 1, COUNTER);

    private TradeHallBlueprint() {}

    static LobbyPart create() {
        Hall hall = new Hall(DIRECTION_X, DIRECTION_Z, COLOR);
        hall.name("space-station.wall.trade");
        coin(hall);
        stall(hall.alongX(), "yellow_concrete");
        vault(hall.alongX());
        hall.text(hall.at(COUNTER, ROOF, 0), -1, 0, ROOF_FRONT, "space-station.wall.bank");
        stall(hall.alongZ(), "red_concrete");
        goods(hall.alongZ(), hall.facing(0, -1));
        hall.text(hall.at(0, ROOF, COUNTER), 0, -1, ROOF_FRONT, "space-station.wall.auction");
        hall.lounges();
        return hall.part();
    }

    private static void coin(Hall hall) {
        for (int x = -COIN; x <= COIN; x++) {
            for (int z = -COIN; z <= COIN; z++) {
                int flat = x * x + z * z;
                if (flat > COIN * COIN + 1) continue;
                boolean isRim = flat > (COIN - 1) * (COIN - 1) + 1;
                hall.floor(x, z, isRim ? "orange_concrete" : "yellow_concrete");
            }
        }
    }

    /** A counter with lanterns, four pillars and a striped roof. Behind the counter it is open to both sides. */
    private static void stall(Hall.Side wall, String stripe) {
        for (int side = -HALF; side <= HALF; side++) {
            boolean isPillar = Math.abs(side) == HALF;
            if (!isPillar) wall.set(COUNTER, side, 1, "chiseled_quartz_block");
            for (int out = CLERK; out <= BACK; out++) {
                wall.set(out, side, ROOF, Math.floorMod(side, 2) == 0 ? "white_concrete" : stripe);
            }
            for (int y = 1; y < ROOF && isPillar; y++) {
                wall.set(COUNTER, side, y, Hall.PILLAR);
                wall.set(BACK, side, y, Hall.PILLAR);
            }
        }
        for (int side : new int[] {-2, 2}) wall.set(COUNTER, side, 2, Hall.LANTERN);
        wall.set(CLERK + 1, 0, ROOF, StationCanvas.LAMP);
    }

    private static void vault(Hall.Side wall) {
        for (int side = 1 - HALF; side < HALF; side++) {
            for (int y = 1; y < ROOF; y++) {
                boolean isDoor = Math.abs(side) <= 1 && y <= 3;
                boolean isLock = side == 0 && y == 2;
                wall.set(BACK, side, y, isLock ? "gold_block" : isDoor ? "iron_block" : "gray_concrete");
            }
        }
    }

    /** Shelves with colorful things. */
    private static void goods(Hall.Side wall, String facing) {
        for (int side = 1 - HALF; side < HALF; side++) {
            for (int y = 1; y < ROOF; y++) {
                String color = GOODS.get(Math.floorMod(side + y, GOODS.size()));
                wall.set(
                        BACK,
                        side,
                        y,
                        y % 2 == 0
                                ? color + "_glazed_terracotta[facing=" + facing + "]"
                                : "stripped_spruce_log[axis=y]");
            }
        }
    }
}
