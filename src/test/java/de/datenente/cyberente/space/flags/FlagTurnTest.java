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
package de.datenente.cyberente.space.flags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.flags.FlagTurn.Obstacle;
import java.util.List;
import org.junit.jupiter.api.Test;

class FlagTurnTest {

    static final double STEP = 0.2;

    static final Obstacle NORTH = new Obstacle(0, -2);
    static final Obstacle SOUTH = new Obstacle(0, 2);

    /** Points to the east (+X). */
    static FlagTurn east() {
        return new FlagTurn(0, FlagMount.POST.offset());
    }

    /** Turns until it is there and returns how far it went, counterclockwise from above is positive. */
    static double turnTo(FlagTurn turn, double target) {
        double way = 0;
        for (int i = 0; i < 100 && FlagTurn.wrap(target - turn.angle()) != 0; i++) {
            double before = turn.angle();
            turn.turn(target, STEP);
            double step = FlagTurn.wrap(turn.angle() - before);
            assertTrue(Math.abs(step) <= FlagTurn.MAX_SPEED * STEP + 1e-9, "a jump of " + step);
            way += step;
        }
        assertEquals(0, FlagTurn.wrap(target - turn.angle()), 1e-9, "never arrives");
        return way;
    }

    @Test
    void startsAsPlaced() {
        FlagTurn turn = east();
        assertTrue(turn.isHome());
        assertEquals(FlagMount.POST.offset(), turn.offset(), 1e-12);
    }

    @Test
    void turnsTheShortWay() {
        assertEquals(Math.toRadians(100), turnTo(east(), Math.toRadians(100)), 1e-9);
        assertEquals(Math.toRadians(-100), turnTo(east(), Math.toRadians(260)), 1e-9);
        assertEquals(Math.toRadians(-100), turnTo(east(), Math.toRadians(260 + 720)), 1e-9);
    }

    @Test
    void followsTheWindWithoutLag() {
        assertTrue(WindDirection.maxSpeed() < FlagTurn.MAX_SPEED);
        FlagTurn turn = east();
        turn.jump(WindDirection.at("world", 0));
        for (long tick = 4; tick < 72_000; tick += 4) {
            double wind = WindDirection.at("world", tick);
            turn.turn(turn.target(wind), STEP);
            assertEquals(wind, turn.angle());
        }
    }

    @Test
    void anObstacleSendsItHome() {
        FlagTurn turn = east();
        assertEquals(1.5, turn.target(1.5));
        turn.jump(1.5);
        turn.obstacles(List.of(new Obstacle(-2, 1)));
        assertEquals(0, turn.target(1.5));
        turnTo(turn, turn.target(1.5));
        assertTrue(turn.isHome());
    }

    @Test
    void goesHomeAroundTheObstacle() {
        FlagTurn turn = east();
        // To the northwest, somebody builds in the north
        turn.jump(Math.toRadians(135));
        turn.obstacles(List.of(NORTH));
        assertEquals(Math.toRadians(225), turnTo(turn, 0), 1e-9);

        turn.jump(Math.toRadians(135));
        turn.obstacles(List.of(SOUTH));
        assertEquals(Math.toRadians(-135), turnTo(turn, 0), 1e-9);

        // No way is free: the short one
        turn.jump(Math.toRadians(135));
        turn.obstacles(List.of(NORTH, SOUTH));
        assertEquals(Math.toRadians(-135), turnTo(turn, 0), 1e-9);
    }

    @Test
    void anObstacleIsAsWideAsItsBlock() {
        Obstacle block = new Obstacle(2, 0);
        double corner = Math.atan2(0.5, 1.5);
        assertTrue(block.isInWay(0, 0));
        assertTrue(block.isInWay(corner - 0.01, 0));
        assertFalse(block.isInWay(corner + 0.01, 0));
        assertFalse(block.isInWay(corner + 0.01, Math.PI));
        assertTrue(block.isInWay(corner + 0.01, -0.02));
        // Once around, over the end of the circle
        assertTrue(block.isInWay(Math.PI, 1.2 * Math.PI));
        assertTrue(block.isInWay(3 * Math.PI, -1.2 * Math.PI));
        assertTrue(new Obstacle(0, 0).isInWay(1, 0), "below the mast it is always in the way");
    }

    /** Never inside a fence, and in a thicker mast no deeper than as placed. */
    @Test
    void theClothStaysOutsideTheMast() {
        FlagTurn turn = east();
        double fence = 0.125;
        for (int degrees = 0; degrees < 360; degrees++) {
            double angle = Math.toRadians(degrees);
            turn.jump(angle);
            assertTrue(turn.offset() <= turn.maxOffset() + 1e-9);
            assertEquals(FlagMount.POST.offset(), distanceFromMiddle(angle, turn.offset(), 0), 1e-9);
            for (double side : new double[] {-FlagModel.THICKNESS_ODD / 2, FlagModel.THICKNESS_ODD / 2}) {
                double distance = distanceFromMiddle(angle, turn.offset(), side);
                assertTrue(distance > fence, "in the fence at " + degrees + " degrees: " + distance);
            }
        }
    }

    /** Of a point at the start of the cloth, measured in squares around the mast. */
    private static double distanceFromMiddle(double angle, double along, double side) {
        double x = Math.cos(angle) * along + Math.sin(angle) * side;
        double z = -Math.sin(angle) * along + Math.cos(angle) * side;
        return Math.max(Math.abs(x), Math.abs(z));
    }

    @Test
    void theCircleTouchesOnlyBlocksInReach() {
        double reach = 3.1;
        assertTrue(FlagRoom.isInReach(0, 0, reach));
        assertTrue(FlagRoom.isInReach(3, 0, reach));
        assertFalse(FlagRoom.isInReach(4, 0, reach));
        assertTrue(FlagRoom.isInReach(2, -2, reach));
        assertFalse(FlagRoom.isInReach(3, 3, reach));
    }

    @Test
    void theWaveIsWeakerAgainstTheWind() {
        assertEquals(1, FlagWind.strength(0), 1e-9);
        assertEquals(1, FlagWind.strength(4 * Math.PI), 1e-9);
        assertEquals(FlagWind.WEAKEST_WAVE, FlagWind.strength(Math.PI), 1e-9);
        for (double angle = -7; angle < 7; angle += 0.1) assertTrue(FlagWind.strength(angle) <= 1);
    }

    @Test
    void theBedrockModelTurnsWithIt() {
        for (float yaw = 0; yaw < 360; yaw += 90) {
            FlagData data = WaveAnimationTest.flag(yaw);
            FlagTurn turn = new FlagTurn(data.baseAngle(), data.offset());
            assertEquals(yaw, BedrockFlagModel.location(null, data, turn).getYaw());
            // Against the clock seen from above, the yaw goes with it
            turn.jump(data.baseAngle() + Math.toRadians(30));
            float turned = BedrockFlagModel.location(null, data, turn).getYaw();
            assertEquals(0, Math.IEEEremainder(yaw - 30 - turned, 360), 1e-3);
        }
    }
}
