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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.vehicles.horn.Horn;
import de.datenente.cyberente.space.vehicles.horn.Horns;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * {@code plugins/CyberEnte-Space/vehicle.json}: the car (top speeds, limit, recipes and horns). Read on start, changes need a restart.
 * Limits are checked in {@link VehicleConfig}.
 */
@Getter
@Setter
public class VehicleObject {
    // Version of the file layout (VehicleConfig#CONFIG_VERSION). Not to be changed by hand
    int configVersion = 0;
    // Top speed forward on land of models missing in modelMaxSpeedKmh
    double maxSpeedKmh = 43.2;
    // Top speed forward per model, cars on land and boats on water (vehicle-models.json ids); the car reaches it in
    // about 2 s
    Map<String, Double> modelMaxSpeedKmh = defaultModelSpeeds();
    // Top speed forward on land in space worlds (moon, mars) per car model; others drive as fast as elsewhere
    Map<String, Double> modelSpaceSpeedKmh = defaultSpaceSpeeds();
    // Top speed backward
    double maxReverseSpeedKmh = 10.8;
    // Top speed in water
    double maxWaterSpeedKmh = 5.76;
    // No car can be placed in a chunk that already has this many; each one is about 25 entities
    int maxCarsPerChunk = 8;
    // So many animals fit into a UFO; the tractor beam pulls them in
    int maxAnimalsInUfo = 6;
    // Whether pilots can push players up and down that hang in their tractor beam; animals always
    boolean beamMovesPlayers = true;
    // Whether cars can be crafted (recipes in docs/recipes.md)
    boolean recipes = false;
    // The same for the UFO, ships and planes
    boolean shipRecipes = true;
    // The horns (space bar); the driver chooses with /vehicle horn
    Horns horns = new Horns();

    /** The default top speeds per model (km/h): sports car fastest, bus slowest. */
    public static Map<String, Double> defaultModelSpeeds() {
        Map<String, Double> speeds = new LinkedHashMap<>();
        speeds.put("classic", 43.2);
        speeds.put("sports", 72.0);
        speeds.put("sedan", 54.0);
        speeds.put("compact", 36.0);
        speeds.put("van", 32.4);
        speeds.put("rover", 36.0);
        speeds.put("battle", 54.0);
        speeds.put("armored", 28.8);
        speeds.put("speedboat", 72.0);
        speeds.put("motorboat", 54.0);
        speeds.put("fishingboat", 32.4);
        return speeds;
    }

    /** The default top speeds in space worlds (km/h): only the rover is faster there. */
    public static Map<String, Double> defaultSpaceSpeeds() {
        Map<String, Double> speeds = new LinkedHashMap<>();
        speeds.put("rover", 50.0);
        return speeds;
    }

    /** The {@code horns} object. */
    @Getter
    @Setter
    public static class Horns {
        // Two short tones (default horn)
        Horn classic = new Horn(
                "minecraft:block.note_block.didgeridoo", 1.5f, new int[][] {{16, 5}, {16, 5}}, pack("classic"));
        // A cheerful tune: La Cucaracha (C C C F A, twice, 2.5 s)
        Horn melody = new Horn(
                "minecraft:block.note_block.pling",
                1.5f,
                new int[][] {{6, 3}, {6, 3}, {6, 3}, {11, 6}, {15, 9}, {6, 3}, {6, 3}, {6, 3}, {11, 6}, {15, 12}},
                pack("melody"));
        // German emergency siren (Martinshorn): A and D alternating twice, each tone as fast repeats
        Horn siren = new Horn("minecraft:block.note_block.bit", 2.5f, siren(), pack("siren"));
        // Long, deep truck air horn: two low tones together, held twice
        Horn truck = new Horn(
                "minecraft:block.note_block.didgeridoo",
                2.5f,
                new int[][] {{4, 0}, {8, 10}, {4, 0}, {8, 10}},
                pack("truck"));
        // Bicycle bell: two quick rings
        Horn bell = new Horn("minecraft:block.note_block.bell", 1.0f, new int[][] {{18, 3}, {18, 6}}, pack("bell"));
        // Ship's horn: the lowest tone with its fifth, repeated so it sounds like one long blast
        Horn boat = new Horn("minecraft:block.note_block.didgeridoo", 3.0f, boat(), pack("boat"));
        // A flying saucer: up, a wobble, and down again (1.4 s). The pack has no sound for it
        Horn ufo = new Horn(
                "minecraft:block.note_block.flute",
                2.0f,
                new int[][] {
                    {8, 2}, {12, 2}, {16, 2}, {20, 2}, {23, 3}, {20, 3}, {23, 3}, {20, 3}, {16, 2}, {12, 2}, {8, 4}
                },
                "");

        /** Repeats of each siren tone (2 ticks each = 0.6 s per tone). */
        static final int SIREN_REPEATS = 6;

        /** Notes of the siren's low (A) and high (D) tone. */
        static final int SIREN_LOW = 15;

        static final int SIREN_HIGH = 20;

        /** Low-high cycles of the siren. */
        static final int SIREN_CYCLES = 2;

        /** Notes of the ship's horn chord: the lowest note and its fifth. */
        static final int BOAT_LOW = 0;

        static final int BOAT_FIFTH = 7;

        /** Repeats of the chord (8 ticks each = 2 s in all). */
        static final int BOAT_REPEATS = 5;

        static final int BOAT_REPEAT_TICKS = 8;

        /** The melody up to 3.9.2 (C C C F A once, 0.8 s); replaced by the longer one on start (configVersion 3). */
        public static final int[][] OLD_MELODY = {{6, 2}, {6, 2}, {6, 2}, {11, 4}, {15, 6}};

        /** Sounds of the CyberEnte resource pack: {@code cyberente:vehicle/horn.<name>}. */
        static final String PACK_SOUND_PREFIX = "cyberente:vehicle/horn.";

        /** Prefix of the pack sounds in 3.9.1 (resource pack 3.0.3), replaced on start. */
        public static final String OLD_PACK_SOUND_PREFIX = "cyberente:horn.";

        public static String pack(String name) {
            return PACK_SOUND_PREFIX + name;
        }

        static int[][] boat() {
            List<int[]> notes = new ArrayList<>();
            for (int i = 0; i < BOAT_REPEATS; i++) {
                notes.add(new int[] {BOAT_LOW, 0});
                notes.add(new int[] {BOAT_FIFTH, BOAT_REPEAT_TICKS});
            }
            return notes.toArray(int[][]::new);
        }

        static int[][] siren() {
            List<int[]> notes = new ArrayList<>();
            for (int cycle = 0; cycle < SIREN_CYCLES; cycle++) {
                for (int i = 0; i < SIREN_REPEATS; i++) notes.add(new int[] {SIREN_LOW, 2});
                for (int i = 0; i < SIREN_REPEATS; i++) notes.add(new int[] {SIREN_HIGH, 2});
            }
            return notes.toArray(int[][]::new);
        }
    }

    /** One horn: a sound played as a sequence of notes, or one sound from the resource pack. */
    @Getter
    @Setter
    public static class Horn {
        // Sound key, e.g. minecraft:block.note_block.pling (note block instruments: harp, bass, bell, flute, chime,
        // guitar, xylophone, iron_xylophone, cow_bell, didgeridoo, bit, banjo, pling, basedrum, snare, hat)
        String sound;
        // 1.0 = normal; more is heard farther
        float volume;
        // note: 0-24 like a note block (12 = the sound's own pitch), ticks: time until the next note (20 = 1 s)
        List<Note> notes = new ArrayList<>();
        // Own sound from the CyberEnte resource pack, played once instead of the notes to players who have the pack
        // (Bedrock players always, Java players once the pack has loaded); "" = always the notes
        String packSound;

        public Horn() {}

        Horn(String sound, float volume, int[][] notes, String packSound) {
            this.sound = sound;
            this.volume = volume;
            this.packSound = packSound;
            for (int[] note : notes) this.notes.add(new Note(note[0], note[1]));
        }
    }

    /** One note of a horn. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Note {
        int note;
        int ticks;
    }
}
