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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The horns that are not in {@code vehicle.json}. The resource pack has no sounds for them: everybody hears the notes. */
public final class BuiltInHorns {

    private static final String DEEP = "minecraft:block.note_block.didgeridoo";
    private static final String BELL = "minecraft:block.note_block.bell";
    private static final String CHIME = "minecraft:block.note_block.chime";
    private static final String BRIGHT = "minecraft:block.note_block.bit";

    private static final Map<HornKind, HornTune> TUNES = Map.of(
            // Two tones together, short and long
            HornKind.BUS, tune(DEEP, 2.0f, 9, 0, 13, 5, 9, 0, 13, 5, 9, 0, 13, 5),
            // Like the button for the next stop
            HornKind.DOOR_CHIME, tune(CHIME, 1.5f, 17, 6, 13, 6, 10, 10),
            // One tone that goes down at the end, 3 s
            HornKind.FOGHORN, tune(DEEP, 3.0f, 3, 10, 3, 10, 3, 10, 3, 10, 0, 10, 0, 10),
            HornKind.SHIP_BELL, tune(BELL, 2.5f, 12, 4, 12, 12, 12, 4, 12, 12),
            HornKind.PULSE, tune(BRIGHT, 2.0f, 22, 2, 17, 2, 12, 4, 22, 2, 17, 2, 12, 4),
            HornKind.RED_ALERT, tune(BRIGHT, 2.0f, rising(3)),
            // Three tones together
            HornKind.AIR_HORN, tune(DEEP, 3.0f, 10, 0, 14, 0, 17, 10, 10, 0, 14, 0, 17, 14),
            HornKind.CABIN_CHIME, tune(CHIME, 1.5f, 18, 10, 14, 14),
            HornKind.PROPELLER, tune("minecraft:block.note_block.banjo", 2.0f, rattle(12)));

    private BuiltInHorns() {}

    public static Optional<HornTune> tune(HornKind kind) {
        return Optional.ofNullable(TUNES.get(kind));
    }

    /** @param notes the note and its ticks, again and again */
    private static HornTune tune(String sound, float volume, int... notes) {
        List<HornTune.Note> all = new ArrayList<>();
        for (int i = 0; i < notes.length; i += 2) all.add(new HornTune.Note(notes[i], notes[i + 1]));
        return new HornTune(sound, volume, all);
    }

    private static int[] rising(int times) {
        int[] once = {6, 2, 9, 2, 12, 2, 15, 2, 18, 6};
        int[] all = new int[once.length * times];
        for (int i = 0; i < all.length; i++) all[i] = once[i % once.length];
        return all;
    }

    private static int[] rattle(int beats) {
        int[] all = new int[beats * 2];
        for (int beat = 0; beat < beats; beat++) {
            all[beat * 2] = beat % 2 == 0 ? 3 : 6;
            all[beat * 2 + 1] = 2;
        }
        return all;
    }
}
