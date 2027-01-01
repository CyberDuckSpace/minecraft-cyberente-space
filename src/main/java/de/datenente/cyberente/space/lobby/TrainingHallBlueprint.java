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
import java.util.Map;

/**
 * The {@link Hall} where new players will learn how everything works, in the north-east: rows of seats in front of two screens, and
 * in the floor the ground of moon and Mars to try out. Until there is something to learn a sign in the middle says so.
 */
final class TrainingHallBlueprint {

    private static final int DIRECTION_X = 1;
    private static final int DIRECTION_Z = -1;
    private static final String COLOR = "cyan";

    private static final int SCREEN = 8;
    private static final int SEATS = 5;
    private static final int PAD = 3;

    /** From the middle of the hall to the ground of the other worlds. */
    private static final int SAMPLES = 7;

    private static final int SIGN_Y = 2;

    private static final List<String> PLANET = List.of("..BBB.w", ".BBCBB.", "OOOOOOO", ".CBBBB.", "w.BCB..");
    private static final List<String> ROCKET = List.of("w..R...", "..WWW..", "..WCW.w", ".RWWWR.", "..OYO..");

    private static final Map<Character, String> COLORS = Map.of(
            '.', "black_concrete",
            'w', StationCanvas.LAMP,
            'W', "white_concrete",
            'B', "blue_concrete",
            'C', "light_blue_concrete",
            'O', "orange_concrete",
            'Y', "yellow_concrete",
            'R', "red_concrete");

    private TrainingHallBlueprint() {}

    static LobbyPart create() {
        Hall hall = new Hall(DIRECTION_X, DIRECTION_Z, COLOR);
        hall.name("space-station.training.title");
        pad(hall);
        classroom(hall.alongX(), ROCKET, hall.facing(-1, 0));
        classroom(hall.alongZ(), PLANET, hall.facing(0, -1));
        sample(hall, -SAMPLES, 0, "end_stone");
        sample(hall, 0, -SAMPLES, "red_sandstone");
        column(hall);
        return hall.part();
    }

    /** Like a landing place. */
    private static void pad(Hall hall) {
        for (int x = -PAD; x <= PAD; x++) {
            for (int z = -PAD; z <= PAD; z++) {
                int flat = x * x + z * z;
                if (flat > PAD * PAD + 1) continue;
                hall.floor(x, z, flat > (PAD - 1) * (PAD - 1) + 1 ? "white_concrete" : "light_blue_concrete");
            }
        }
    }

    private static void classroom(Hall.Side wall, List<String> picture, String back) {
        for (int row = 0; row < picture.size(); row++) {
            String pixels = picture.get(row);
            for (int pixel = 0; pixel < pixels.length(); pixel++) {
                wall.set(SCREEN, pixel - pixels.length() / 2, picture.size() - row, COLORS.get(pixels.charAt(pixel)));
            }
        }
        for (int side = -2; side <= 2; side++) {
            wall.set(SEATS, side, 1, "smooth_quartz_stairs[facing=" + back + "]");
        }
    }

    private static void sample(Hall hall, int middleX, int middleZ, String ground) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean isRim = Math.max(Math.abs(x), Math.abs(z)) == 2;
                hall.set(middleX + x, 0, middleZ + z, isRim ? "gray_concrete" : ground);
            }
        }
    }

    private static void column(Hall hall) {
        hall.set(0, 1, 0, Hall.PILLAR);
        hall.set(0, SIGN_Y, 0, Hall.PILLAR);
        hall.set(0, SIGN_Y + 1, 0, StationCanvas.LAMP);
        String[] lines = {"space-station.training.soon", "space-station.training.for-whom"};
        hall.sign(hall.at(-1, SIGN_Y, 0), -1, 0, lines);
        hall.sign(hall.at(0, SIGN_Y, -1), 0, -1, lines);
    }

    /** In the middle of the hall, for the tests. */
    static BlockPos middle() {
        return Hall.at(DIRECTION_X, DIRECTION_Z, -2, 1, -2);
    }
}
