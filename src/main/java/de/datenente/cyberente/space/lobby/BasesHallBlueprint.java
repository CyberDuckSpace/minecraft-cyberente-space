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
import java.util.List;

/**
 * The {@link Hall} for the bases, in the north-west: a round desk in the middle below a globe of the earth, and around it models of
 * the other worlds with a base.
 */
final class BasesHallBlueprint {

    static final int DIRECTION_X = -1;
    static final int DIRECTION_Z = -1;
    private static final String COLOR = "blue";

    private static final int GLOBE_RADIUS = 2;
    private static final int GLOBE_Y = 8;

    /** From the middle of the hall to the models. */
    private static final int MODELS = 7;

    private static final int MODEL_Y = 3;

    /** Who works at the desk, in the middle of it. */
    static final BlockPos DESK = Hall.at(DIRECTION_X, DIRECTION_Z, 0, 1, 0);

    /** @param spots every third block or so */
    private record Model(int x, int z, String ground, String spots, String name) {}

    private static final List<Model> WORLDS = List.of(
            new Model(MODELS, 0, "light_gray_concrete", "gray_concrete", "mission.planet.moon"),
            new Model(0, MODELS, "orange_terracotta", "red_terracotta", "mission.planet.mars"),
            new Model(-MODELS, 0, "warped_wart_block", "shroomlight", "mission.planet.verdania"),
            new Model(0, -MODELS, "netherrack", "magma_block", "mission.planet.nether"));

    private BasesHallBlueprint() {}

    static LobbyPart create() {
        Hall hall = new Hall(DIRECTION_X, DIRECTION_Z, COLOR);
        hall.name("space-station.wall.bases");
        desk(hall);
        globe(hall);
        WORLDS.forEach(world -> model(hall, world));
        return hall.part();
    }

    private static void desk(Hall hall) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) <= 3) hall.floor(x, z, "light_blue_concrete");
                if (Math.max(Math.abs(x), Math.abs(z)) != 1) continue;
                boolean isCorner = x != 0 && z != 0;
                hall.set(x, 1, z, isCorner ? Hall.PILLAR : "chiseled_quartz_block");
                if (isCorner) hall.set(x, 2, z, Hall.LANTERN);
            }
        }
    }

    /** Hangs from the dome. */
    private static void globe(Hall hall) {
        for (int x = -GLOBE_RADIUS; x <= GLOBE_RADIUS; x++) {
            for (int y = -GLOBE_RADIUS; y <= GLOBE_RADIUS; y++) {
                for (int z = -GLOBE_RADIUS; z <= GLOBE_RADIUS; z++) {
                    if (x * x + y * y + z * z > GLOBE_RADIUS * GLOBE_RADIUS + 1) continue;
                    hall.set(x, GLOBE_Y + y, z, earth(x, y, z));
                }
            }
        }
        for (int y = GLOBE_Y + GLOBE_RADIUS + 1; y < Hall.RADIUS; y++) hall.set(0, y, 0, "iron_chain[axis=y]");
    }

    private static String earth(int x, int y, int z) {
        if (Math.abs(y) == GLOBE_RADIUS) return "white_concrete";
        boolean isLand = Math.floorMod(2 * x + 3 * z + 2 * y, 5) < 2;
        return isLand ? "lime_concrete" : "light_blue_concrete";
    }

    private static void model(Hall hall, Model world) {
        hall.set(world.x(), 1, world.z(), Hall.PILLAR);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x * x + y * y + z * z > 2) continue;
                    boolean isSpot = Math.floorMod(x + 2 * y + 3 * z, 4) == 1;
                    hall.set(world.x() + x, MODEL_Y + y, world.z() + z, isSpot ? world.spots() : world.ground());
                }
            }
        }
        // Towards the desk
        int inX = -Integer.signum(world.x());
        int inZ = -Integer.signum(world.z());
        hall.text(hall.at(world.x() + inX, 1, world.z() + inZ), inX, inZ, LobbyText.ONE_BLOCK, world.name());
    }
}
