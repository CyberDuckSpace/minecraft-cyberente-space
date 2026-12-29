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

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.Listener;

/** The {@link RaceCornerBlueprint} in the lobby worlds, and where the car and the boards of the races belong there. */
public final class RaceCorner {

    /** The car looks at whoever comes from the ring. */
    private static final float CAR_YAW = 135f;

    /** Behind the car, from its left to its right (degrees from the way straight on). */
    private static final List<Integer> BOARD_ANGLES = List.of(-75, -25, 25, 75);

    private static final double BOARD_DISTANCE = 5;
    private static final double BOARD_HEIGHT = 2.2;

    /** Away from the center of the lobby. */
    private static final int OUTWARD = 45;

    private final LobbyExtension platform;

    public RaceCorner(Logger logger, TaskScheduler scheduler, BooleanSupplier enabled) {
        this.platform = new LobbyExtension(
                logger,
                scheduler,
                enabled,
                new LobbyExtension.Plan("race corner", SpaceKeys.of("lobby_races"), RaceCornerBlueprint.create()),
                chunk -> {});
    }

    public Listener listener() {
        return this.platform;
    }

    /** For lobbies that are loaded already. */
    public void buildMissing() {
        this.platform.buildMissing();
    }

    /** Whether it is there. From any thread. */
    public boolean isIn(World world) {
        return this.platform.isFinished(world);
    }

    public static Location car(World lobby) {
        return new Location(
                lobby,
                RaceCornerBlueprint.CENTER + 0.5,
                LobbyGenerator.FLOOR_Y + 1.0,
                RaceCornerBlueprint.CENTER + 0.5,
                CAR_YAW,
                0f);
    }

    /** Four, all in the same region as the car. */
    public static List<Location> boards(World lobby) {
        return IntStream.range(0, BOARD_ANGLES.size())
                .mapToObj(index -> {
                    double angle = Math.toRadians(OUTWARD + BOARD_ANGLES.get(index));
                    return car(lobby)
                            .add(Math.cos(angle) * BOARD_DISTANCE, BOARD_HEIGHT, Math.sin(angle) * BOARD_DISTANCE);
                })
                .toList();
    }
}
