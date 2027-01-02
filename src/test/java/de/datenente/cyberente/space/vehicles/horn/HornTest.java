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
package de.datenente.cyberente.space.vehicles.horn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.space.vehicles.model.CarModels;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class HornTest {

    static final HornTune TOOT_TOOT =
            new HornTune("minecraft:block.note_block.didgeridoo", 1.5f, List.of(note(16, 5), note(16, 5)));

    static HornTune.Note note(int note, int ticks) {
        return new HornTune.Note(note, ticks);
    }

    @Test
    void notesStartAfterTheTicksOfTheNotesBefore() {
        HornTune tune = new HornTune("x", 1f, List.of(note(6, 2), note(6, 2), note(11, 0), note(15, 6)));

        assertEquals(10, tune.length());
        assertEquals(List.of(note(6, 2)), tune.notesAt(0));
        assertEquals(List.of(), tune.notesAt(1));
        assertEquals(List.of(note(6, 2)), tune.notesAt(2));
        // A note with 0 ticks sounds together with the next one (a chord)
        assertEquals(List.of(note(11, 0), note(15, 6)), tune.notesAt(4));
        assertEquals(List.of(), tune.notesAt(10));
    }

    @Test
    void noteTwelveIsTheSoundsOwnPitchAndOctavesDouble() {
        assertEquals(1f, note(12, 1).pitch(), 0.0001f);
        assertEquals(0.5f, note(0, 1).pitch(), 0.0001f);
        assertEquals(2f, note(24, 1).pitch(), 0.0001f);
    }

    @Test
    void playerPlaysTheWholeSequenceTickByTick() {
        HornPlayer player = new HornPlayer();
        assertTrue(player.press(TOOT_TOOT));

        List<Integer> ticksWithSound = new ArrayList<>();
        for (int tick = 0; tick < 20; tick++) {
            if (!player.next().isEmpty()) ticksWithSound.add(tick);
        }
        assertEquals(List.of(0, 5), ticksWithSound);
        assertFalse(player.isPlaying());
    }

    @Test
    void noNewSequenceWhilePlayingAndCooldownLastsTheSequencePlusGap() {
        HornPlayer player = new HornPlayer();
        assertTrue(player.press(TOOT_TOOT));
        int busyTicks = 0;
        player.next();
        while (!player.press(TOOT_TOOT)) {
            busyTicks++;
            player.next();
        }
        assertEquals(TOOT_TOOT.cooldownTicks() - 1, busyTicks);
        assertEquals(TOOT_TOOT.length() + HornTune.GAP_TICKS, TOOT_TOOT.cooldownTicks());
    }

    @Test
    void anEmptyHornStaysQuiet() {
        HornPlayer player = new HornPlayer();
        assertFalse(player.press(new HornTune("x", 1f, List.of())));
        assertEquals(List.of(), player.next());
    }

    @Test
    void hornKindsAreParsedInEnglishAndGerman() {
        assertEquals(Optional.of(HornKind.CLASSIC), HornKind.parse("Klassisch"));
        assertEquals(Optional.of(HornKind.MELODY), HornKind.parse("melody"));
        assertEquals(Optional.of(HornKind.SIREN), HornKind.parse("Martinshorn"));
        assertEquals(Optional.of(HornKind.TRUCK), HornKind.parse("lkw"));
        assertEquals(Optional.of(HornKind.BELL), HornKind.parse("klingel"));
        assertEquals(Optional.empty(), HornKind.parse("trompete"));
        assertEquals(Optional.of(HornKind.BOAT), HornKind.parse("Boot"));
    }

    @Test
    void everyKindOfVehicleHasItsOwnHorns() {
        for (HornGroup group : HornGroup.values()) assertTrue(group.horns().size() >= 3, group.name());
        for (HornKind horn : HornKind.values()) {
            long groups = Stream.of(HornGroup.values())
                    .filter(group -> group.horns().contains(horn))
                    .count();
            assertEquals(1, groups, horn.name());
        }
        assertTrue(HornKind.inputs().contains(HornKind.AIR_HORN.id()));
        assertTrue(HornKind.inputs().contains(HornKind.FOGHORN.id()));
    }

    @Test
    void theModelSaysWhichHornsAVehicleHas() {
        CarModels models = CarModels.bundled(Logger.getLogger("test"));
        assertEquals(HornGroup.CAR, HornGroup.of(models.orDefault("rover")));
        assertEquals(HornGroup.BUS, HornGroup.of(models.orDefault("van")));
        assertEquals(HornGroup.BOAT, HornGroup.of(models.orDefault("speedboat")));
    }

    @Test
    void theNewHornsAreShortAndHaveRealNotes() {
        for (HornKind horn : HornKind.values()) {
            HornTune tune = BuiltInHorns.tune(horn).orElse(null);
            if (tune == null) continue;
            assertTrue(tune.length() > 0 && tune.length() <= 80, horn + " " + tune.length());
            assertTrue(tune.notes().stream().allMatch(note -> note.note() >= 0 && note.note() <= 24), horn.name());
        }
        assertTrue(BuiltInHorns.tune(HornKind.CLASSIC).isEmpty(), "that one is in the config");
    }
}
