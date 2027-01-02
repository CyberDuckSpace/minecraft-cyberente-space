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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.vehicles.car.CarSettings;
import de.datenente.cyberente.space.vehicles.horn.BuiltInHorns;
import de.datenente.cyberente.space.vehicles.horn.HornKind;
import de.datenente.cyberente.space.vehicles.horn.HornTune;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VehicleConfigTest {

    static final Logger LOGGER = Logger.getLogger(VehicleConfigTest.class.getName());

    static void write(Path folder, String file, String json) throws IOException {
        Files.writeString(folder.resolve(file), json, StandardCharsets.UTF_8);
    }

    static JsonObject written(Path folder, String file) throws IOException {
        return JsonParser.parseString(Files.readString(folder.resolve(file), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    @Test
    void newFileHasTheDefaults(@TempDir Path folder) throws IOException {
        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(
                VehicleConfig.CONFIG_VERSION,
                written(folder, VehicleConfig.FILE_NAME).get("configVersion").getAsInt());
        assertEquals(43.2, config.getMaxSpeedKmh());
        assertEquals(10.8, config.getMaxReverseSpeedKmh());
        assertEquals(5.76, config.getMaxWaterSpeedKmh());
        assertEquals(8, config.getMaxCarsPerChunk());
        assertEquals(6, config.getMaxAnimalsInUfo());
        assertTrue(config.isBeamMovingPlayers());
        assertFalse(config.hasRecipes());
        assertTrue(config.hasShipRecipes());
    }

    @Test
    void theLimitPerChunkIsClamped(@TempDir Path folder) throws IOException {
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 4, \"maxCarsPerChunk\": 0, \"maxAnimalsInUfo\": 99, \"recipes\": true}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(1, CarSettings.of(config).maxCarsPerChunk());
        assertEquals(12, config.getMaxAnimalsInUfo());
        assertTrue(config.hasRecipes());
    }

    @Test
    void everyModelHasItsOwnTopSpeedTheClassicCarKeepsTheOldOne(@TempDir Path folder) throws IOException {
        write(folder, VehicleConfig.FILE_NAME, "{\"configVersion\": 3, \"maxSpeedKmh\": 50}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(50, config.getModelMaxSpeedsKmh().get("classic"));
        assertEquals(72, config.getModelMaxSpeedsKmh().get("sports"));
        assertEquals(32.4, config.getModelMaxSpeedsKmh().get("van"));
        JsonObject speeds = written(folder, VehicleConfig.FILE_NAME).getAsJsonObject("modelMaxSpeedKmh");
        assertEquals(11, speeds.size());
        assertEquals(28.8, config.getModelMaxSpeedsKmh().get("armored"));
        assertEquals(
                5, written(folder, VehicleConfig.FILE_NAME).get("configVersion").getAsInt());
    }

    @Test
    void ownModelSpeedsStayAndAreClamped(@TempDir Path folder) throws IOException {
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 4, \"modelMaxSpeedKmh\": {\"sports\": 500, \"van\": 20}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(VehicleConfig.MAX_SPEED_KMH, config.getModelMaxSpeedsKmh().get("sports"));
        assertEquals(20, config.getModelMaxSpeedsKmh().get("van"));
        assertEquals(43.2, config.getModelMaxSpeedsKmh().get("classic"));
    }

    @Test
    void theRoverIsFasterInSpaceWorldsOthersAreNot(@TempDir Path folder) throws IOException {
        // A file from before the rover
        write(folder, VehicleConfig.FILE_NAME, "{\"configVersion\": 4, \"modelMaxSpeedKmh\": {\"sports\": 60}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);
        CarSettings settings = CarSettings.of(config);

        assertEquals(Map.of("rover", 50.0), config.getModelSpaceSpeedsKmh());
        assertEquals(CarSettings.toBlocksPerTick(36), settings.maxSpeed("rover", false));
        assertEquals(CarSettings.toBlocksPerTick(50), settings.maxSpeed("rover", true));
        assertEquals(CarSettings.toBlocksPerTick(60), settings.maxSpeed("sports", true));
        assertTrue(written(folder, VehicleConfig.FILE_NAME).has("modelSpaceSpeedKmh"));
    }

    @Test
    void ownSpaceSpeedsStayAndAreClamped(@TempDir Path folder) throws IOException {
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 4, \"modelSpaceSpeedKmh\": {\"rover\": 80, \"van\": 500}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(80, config.getModelSpaceSpeedsKmh().get("rover"));
        assertEquals(
                VehicleConfig.MAX_SPEED_KMH, config.getModelSpaceSpeedsKmh().get("van"));
    }

    @Test
    void speedsOutsideTheirRangeAreClamped(@TempDir Path folder) throws IOException {
        write(folder, VehicleConfig.FILE_NAME, "{\"configVersion\": 1, \"maxSpeedKmh\": 500}");

        assertEquals(VehicleConfig.MAX_SPEED_KMH, new VehicleConfig(LOGGER, folder).getMaxSpeedKmh());
    }

    @Test
    void theFileOfCyberEnteIsCopiedOnceAndStays(@TempDir Path core, @TempDir Path plugins) throws IOException {
        Path own = plugins.resolve("CyberEnte-Space");
        write(core, VehicleConfig.FILE_NAME, "{\"configVersion\": 4, \"maxSpeedKmh\": 40}");

        VehicleConfig.takeOver(LOGGER, core, own);
        assertEquals(40, new VehicleConfig(LOGGER, own).getMaxSpeedKmh());
        // The original is untouched: still only the two keys written above
        assertEquals(2, written(core, VehicleConfig.FILE_NAME).size());

        // From now on the own file counts
        write(core, VehicleConfig.FILE_NAME, "{\"configVersion\": 4, \"maxSpeedKmh\": 60}");
        VehicleConfig.takeOver(LOGGER, core, own);
        assertEquals(40, new VehicleConfig(LOGGER, own).getMaxSpeedKmh());
    }

    @Test
    void withoutAFileOfCyberEnteTheDefaultsCount(@TempDir Path core, @TempDir Path own) {
        VehicleConfig.takeOver(LOGGER, core, own);

        assertFalse(Files.exists(own.resolve(VehicleConfig.FILE_NAME)));
        assertEquals(43.2, new VehicleConfig(LOGGER, own).getMaxSpeedKmh());
    }

    @Test
    void missingHornsAreFilledIn(@TempDir Path folder) throws IOException {
        write(folder, VehicleConfig.FILE_NAME, "{\"configVersion\": 1, \"maxSpeedKmh\": 40}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        HornTune classic = config.getHorn(HornKind.CLASSIC);
        assertEquals("minecraft:block.note_block.didgeridoo", classic.sound());
        assertEquals(2, classic.notes().size());
        assertEquals(10, config.getHorn(HornKind.MELODY).notes().size());
        JsonObject horns = written(folder, VehicleConfig.FILE_NAME).getAsJsonObject("horns");
        for (HornKind kind : HornKind.values()) {
            assertEquals(BuiltInHorns.tune(kind).isEmpty(), horns.has(kind.id()), kind.id());
            assertFalse(config.getHorn(kind).notes().isEmpty(), kind.id());
        }
        // The siren alternates two tones and fits into the 5 seconds
        HornTune siren = config.getHorn(HornKind.SIREN);
        assertEquals(
                2, siren.notes().stream().map(HornTune.Note::note).distinct().count());
        assertTrue(siren.length() <= VehicleConfig.MAX_HORN_TICKS);
    }

    @Test
    void brokenHornsFallBackToTheDefault(@TempDir Path folder) throws IOException {
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 1, \"horns\": {"
                        + "\"classic\": {\"sound\": \"Not A Sound!\", \"volume\": 99, \"notes\": []},"
                        + "\"melody\": {\"sound\": \"block.note_block.bell\", \"volume\": 1,"
                        + " \"notes\": [{\"note\": 30, \"ticks\": 60}, {\"note\": -3, \"ticks\": 60},"
                        + " {\"note\": 12, \"ticks\": 60}]}}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        HornTune classic = config.getHorn(HornKind.CLASSIC);
        assertEquals("minecraft:block.note_block.didgeridoo", classic.sound());
        assertEquals((float) VehicleConfig.MAX_HORN_VOLUME, classic.volume());
        assertEquals(2, classic.notes().size());
        HornTune melody = config.getHorn(HornKind.MELODY);
        assertEquals("block.note_block.bell", melody.sound());
        // Notes clamped to 0..24 and 20 ticks; cut off after 5 seconds
        assertEquals(
                List.of(new HornTune.Note(24, 20), new HornTune.Note(0, 20), new HornTune.Note(12, 20)),
                melody.notes());
    }

    @Test
    void packSoundsAreFilledInAndCanBeSwitchedOff(@TempDir Path folder) throws IOException {
        // A file from before the pack sounds (no packSound), one switched off, one broken
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 1, \"horns\": {"
                        + "\"classic\": {\"sound\": \"block.note_block.bell\", \"volume\": 1,"
                        + " \"notes\": [{\"note\": 12, \"ticks\": 2}]},"
                        + "\"melody\": {\"sound\": \"block.note_block.bell\", \"volume\": 1, \"packSound\": \"\","
                        + " \"notes\": [{\"note\": 12, \"ticks\": 2}]},"
                        + "\"siren\": {\"sound\": \"block.note_block.bell\", \"volume\": 1, \"packSound\": \"No Sound\","
                        + " \"notes\": [{\"note\": 12, \"ticks\": 2}]}}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(
                "cyberente:vehicle/horn.classic",
                config.getHorn(HornKind.CLASSIC).packSound());
        assertFalse(config.getHorn(HornKind.MELODY).hasPackSound());
        assertFalse(config.getHorn(HornKind.SIREN).hasPackSound());
        assertEquals(
                "cyberente:vehicle/horn.boat", config.getHorn(HornKind.BOAT).packSound());
        JsonObject horns = written(folder, VehicleConfig.FILE_NAME).getAsJsonObject("horns");
        assertEquals(
                "cyberente:vehicle/horn.classic",
                horns.getAsJsonObject("classic").get("packSound").getAsString());
        assertEquals("", horns.getAsJsonObject("melody").get("packSound").getAsString());
    }

    @Test
    void packSoundsOf391GetTheNewNames(@TempDir Path folder) throws IOException {
        write(
                folder,
                VehicleConfig.FILE_NAME,
                "{\"configVersion\": 1, \"horns\": {"
                        + "\"classic\": {\"sound\": \"block.note_block.bell\", \"volume\": 1,"
                        + " \"packSound\": \"cyberente:horn.classic\", \"notes\": [{\"note\": 12, \"ticks\": 2}]},"
                        + "\"melody\": {\"sound\": \"block.note_block.bell\", \"volume\": 1,"
                        + " \"packSound\": \"cyberente:my.tune\", \"notes\": [{\"note\": 12, \"ticks\": 2}]}}}");

        VehicleConfig config = new VehicleConfig(LOGGER, folder);

        assertEquals(
                "cyberente:vehicle/horn.classic",
                config.getHorn(HornKind.CLASSIC).packSound());
        assertEquals("cyberente:my.tune", config.getHorn(HornKind.MELODY).packSound());
        assertEquals(
                VehicleConfig.CONFIG_VERSION,
                written(folder, VehicleConfig.FILE_NAME).get("configVersion").getAsInt());
    }

    @Test
    void theOldDefaultMelodyGetsLongerAnOwnOneStays(@TempDir Path folder, @TempDir Path other) throws IOException {
        String horn = "{\"configVersion\": 2, \"horns\": {\"melody\": {\"sound\": \"block.note_block.pling\","
                + " \"volume\": 1.5, \"notes\": %s}}}";
        write(
                folder,
                VehicleConfig.FILE_NAME,
                horn.formatted("[{\"note\": 6, \"ticks\": 2}, {\"note\": 6, \"ticks\": 2},"
                        + " {\"note\": 6, \"ticks\": 2}, {\"note\": 11, \"ticks\": 4}, {\"note\": 15, \"ticks\": 6}]"));
        write(other, VehicleConfig.FILE_NAME, horn.formatted("[{\"note\": 1, \"ticks\": 2}]"));

        assertEquals(
                10,
                new VehicleConfig(LOGGER, folder)
                        .getHorn(HornKind.MELODY)
                        .notes()
                        .size());
        assertEquals(
                51, new VehicleConfig(LOGGER, folder).getHorn(HornKind.MELODY).length());
        assertEquals(
                1,
                new VehicleConfig(LOGGER, other)
                        .getHorn(HornKind.MELODY)
                        .notes()
                        .size());
    }

    /** Up to 0.2.8 the rover drove 100 km/h in space. */
    @Test
    void theRoverGetsSlowerUnlessItWasChanged(@TempDir Path folder) throws IOException {
        write(folder, VehicleConfig.FILE_NAME, """
                {"configVersion": 4, "modelMaxSpeedKmh": {"rover": 43.2}, "modelSpaceSpeedKmh": {"rover": 80}}""");
        VehicleConfig config = new VehicleConfig(LOGGER, folder);
        assertEquals(36, config.getModelMaxSpeedsKmh().get("rover"));
        assertEquals(80, config.getModelSpaceSpeedsKmh().get("rover"));
    }
}
