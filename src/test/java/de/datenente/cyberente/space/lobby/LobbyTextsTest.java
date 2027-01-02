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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.TestMessages;
import de.datenente.cyberente.space.labels.WallText;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** All texts on the walls of a lobby with everything there is. */
class LobbyTextsTest {

    private static final Map<BlockPos, String> LOBBY =
            LobbyPart.changed(LobbyExpansion.lobby(key -> true), BayBlueprint.create());

    private static final Messages MESSAGES = TestMessages.bundled();

    /** At ten blocks a letter is as high as one of the chat then. */
    private static final double LEAST_SCALE = 0.8;

    /** Two blocks at a corner of the dome are so far behind the text. */
    private static final List<Double> BEHIND = List.of(0.1, 0.4, 0.75);

    static List<LobbyText> texts() {
        return LobbyTexts.spots().stream().map(LobbyTexts.Spot::text).toList();
    }

    private static boolean isSolid(Location place) {
        return LOBBY.containsKey(
                new BlockPos(place.getBlockX(), place.getBlockY() - LobbyGenerator.FLOOR_Y, place.getBlockZ()));
    }

    private static Stream<String> keys(LobbyText text) {
        return text.equals(RoundsBlueprint.TITLE) ? Stream.of(text.key(), LobbyTexts.SOON) : Stream.of(text.key());
    }

    @ParameterizedTest
    @MethodSource("texts")
    void itCanBeReadAndCoversNothingButItsWall(LobbyText text) {
        keys(text).forEach(key -> {
            Component words = Component.join(JoinConfiguration.newlines(), MESSAGES.lines(key));
            WallText.Size size = WallText.Size.of(words, LobbyTexts.LINE_WIDTH);
            double scale = size.scaleFor(text.width(), text.height(), LobbyTexts.MAX_SCALE);
            assertTrue(scale >= LEAST_SCALE, key + " is too small: " + scale);
            Vector front = text.facing().getDirection();
            Vector aside = front.clone().rotateAroundY(Math.PI / 2);
            for (double x : List.of(-0.5, -0.25, 0.0, 0.25, 0.5)) {
                for (double y : List.of(-0.5, 0.0, 0.5)) {
                    Location place = text.in(null)
                            .add(aside.clone().multiply(x * size.width() * scale))
                            .add(0, y * size.height() * scale, 0);
                    DoubleStream behind = BEHIND.stream().mapToDouble(Double::doubleValue);
                    assertTrue(
                            behind.anyMatch(depth ->
                                    isSolid(place.clone().subtract(front.clone().multiply(depth)))),
                            key + ": no wall at " + place);
                    for (double before : List.of(0.0, 0.5)) {
                        assertFalse(
                                isSolid(place.clone().add(front.clone().multiply(before))),
                                key + ": something in front at " + place);
                    }
                }
            }
        });
    }

    /** It is taken away on the region of the text. */
    @ParameterizedTest
    @MethodSource("texts")
    void theOldSignHungThere(LobbyText text) {
        assertFalse(text.signs().isEmpty());
        for (LobbyText.OldSign sign : text.signs()) {
            BlockPos pos = sign.pos();
            assertFalse(LOBBY.containsKey(pos), "still something at " + pos);
            Vector front = sign.facing().getDirection();
            assertTrue(
                    LOBBY.containsKey(
                            new BlockPos(pos.x() - (int) front.getX(), pos.y(), pos.z() - (int) front.getZ())),
                    "it had no wall at " + pos);
            Location place = text.in(null);
            assertEquals(ChunkPos.of(new BlockPos(place.getBlockX(), 0, place.getBlockZ())), ChunkPos.of(pos));
        }
    }

    @ParameterizedTest
    @MethodSource("texts")
    void noneIsThereTwice(LobbyText text) {
        Set<Vector> others = new HashSet<>();
        texts().stream().filter(other -> !other.equals(text)).forEach(other -> others.add(other.middle()));
        assertFalse(others.contains(text.middle()));
    }
}
