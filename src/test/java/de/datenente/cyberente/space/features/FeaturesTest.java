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
package de.datenente.cyberente.space.features;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FeaturesTest {

    static final Logger LOGGER = Logger.getLogger(FeaturesTest.class.getName());

    @TempDir
    Path folder;

    Features features;

    @BeforeEach
    void existingServer() throws IOException {
        write("{}");
    }

    void load() {
        this.features = new Features(new SpaceConfig(LOGGER, this.folder));
    }

    void write(String json) throws IOException {
        Files.writeString(this.folder.resolve(SpaceConfig.FILE_NAME), json, StandardCharsets.UTF_8);
        load();
    }

    String written() throws IOException {
        return Files.readString(this.folder.resolve(SpaceConfig.FILE_NAME), StandardCharsets.UTF_8);
    }

    /** The value of a switch in the file. */
    JsonElement switchIn(Feature feature) throws IOException {
        JsonObject file = JsonParser.parseString(written()).getAsJsonObject();
        return SpaceConfigUpgradeTest.at(file, ConfigLayout.place(feature).path());
    }

    @Test
    void everythingIsOffInANewFile() throws IOException {
        Files.delete(this.folder.resolve(SpaceConfig.FILE_NAME));
        load();
        for (Feature feature : Feature.values()) {
            assertFalse(this.features.isOn(feature), feature.id());
            assertEquals(new JsonPrimitive(feature.isOnIfMissing()), switchIn(feature), feature.id());
        }
        load();
        assertFalse(this.features.isOn(Feature.VEHICLE), "still off after a restart");
    }

    @Test
    void everythingIsOnInAnExistingFile() throws IOException {
        for (Feature feature : Feature.values()) {
            assertTrue(this.features.isOn(feature), feature.id());
            assertEquals(new JsonPrimitive(true), switchIn(feature), feature.id());
        }
    }

    /** /worlds moved here from CyberEnte: servers that had Space before keep it. */
    @Test
    void worldsStayOnAnExistingServer() throws IOException {
        write("{\"configVersion\": 1, \"features\": {\"car\": false, \"recipes\": false}}");
        assertTrue(this.features.isOn(Feature.WORLDS));
    }

    /** The file of 0.2.0 does not know the sidebar. */
    @Test
    void theSidebarIsOnInAnExistingFile() throws IOException {
        write("{\"configVersion\": 1, \"features\": {\"car\": true, \"worlds\": false}}");
        assertTrue(this.features.isOn(Feature.SCOREBOARD));
        assertTrue(written().contains("\"scoreboard\": true"), written());
    }

    /** Before its lines had switches the sidebar showed all of them. */
    @Test
    void theSidebarKeepsItsLines() throws IOException {
        write("{\"configVersion\": 5, \"scoreboard\": true, \"sidebar\": {\"money\": false}}");
        assertTrue(this.features.isOn(Feature.SIDEBAR_WORLD));
        assertTrue(this.features.isOn(Feature.SIDEBAR_NAMES));
        assertFalse(this.features.isOn(Feature.SIDEBAR_MONEY));
    }

    @Test
    void theFileDecidesAndMissingFeaturesAreAdded() throws IOException {
        write("{\"features\": {\"car\": false, \"ufo\": null, \"titan\": false}}");

        assertFalse(this.features.isOn(Feature.CARS));
        assertTrue(this.features.isOn(Feature.UFO));
        assertTrue(written().contains("\"mars\": true"), written());
        assertFalse(written().contains("titan"), "unknown names of the old layout are left out: " + written());
    }

    /** Up to 0.2.5 the vehicles were called "car". */
    @Test
    void carsThatWereOffStayOffUnderTheirNewName() throws IOException {
        write("{\"configVersion\": 1, \"features\": {\"car\": false}}");
        assertFalse(this.features.isOn(Feature.CARS));
        assertFalse(this.features.isOn(Feature.BOATS));
        assertFalse(written().contains("\"car\""), written());
        assertTrue(this.features.set(Feature.CARS, true));
        load();
        assertTrue(this.features.isOn(Feature.CARS), "the old name does not come back");
    }

    @Test
    void newFeaturesWaitForTheirCommand() throws IOException {
        write("{\"configVersion\": 3, \"features\": {\"moon\": true}}");
        assertTrue(this.features.isOn(Feature.MOON));
        assertFalse(this.features.isOn(Feature.SUIT));
    }

    /** Up to 0.2.8 "vehicle" was only for cars and boats. */
    @Test
    void ufosStayWhereCarsWereOff() throws IOException {
        write("{\"configVersion\": 2, \"features\": {\"vehicle\": false, \"ufo\": true}}");
        assertTrue(this.features.isOn(Feature.UFO));
        assertFalse(this.features.isOn(Feature.CARS));
        this.features.set(Feature.VEHICLE, false);
        load();
        assertFalse(this.features.isOn(Feature.UFO), "now the switch is for all kinds");

        write("{\"configVersion\": 2, \"features\": {\"vehicle\": false, \"ufo\": false}}");
        assertFalse(this.features.isOn(Feature.VEHICLE));
    }

    @Test
    void aSwitchIsSavedAndSurvivesARestart() {
        assertTrue(this.features.set(Feature.VEHICLE, false));
        assertFalse(this.features.set(Feature.VEHICLE, false), "already off");
        assertFalse(this.features.isOn(Feature.VEHICLE));

        load();
        assertFalse(this.features.isOn(Feature.VEHICLE));
        assertTrue(this.features.set(Feature.VEHICLE, true));
        load();
        assertTrue(this.features.isOn(Feature.VEHICLE));
    }

    @Test
    void withoutTheMoonItsPartsStopAndComeBackWithIt() {
        List<String> changes = new ArrayList<>();
        for (Feature feature : Feature.values()) {
            this.features.onChange(feature, on -> changes.add(feature.id() + (on ? "+" : "-")));
        }
        this.features.set(Feature.COWS, false);
        assertEquals(List.of("cows-"), changes);

        changes.clear();
        this.features.set(Feature.MOON, false);
        assertFalse(this.features.isOn(Feature.LASERS));
        assertTrue(this.features.isSwitchedOn(Feature.LASERS));
        assertTrue(this.features.isOn(Feature.UFO));
        // The cows were off before
        assertEquals(
                List.of(
                        "moon-",
                        "station-",
                        "meteoroids-",
                        "meteorShowers-",
                        "moonMonsters-",
                        "lasers-",
                        "missions-",
                        "gravityLaser-"),
                changes);

        changes.clear();
        this.features.set(Feature.COWS, true);
        assertEquals(List.of(), changes, "the moon is still off");
        this.features.set(Feature.MOON, true);
        assertEquals(
                List.of(
                        "moon+",
                        "station+",
                        "cows+",
                        "meteoroids+",
                        "meteorShowers+",
                        "moonMonsters+",
                        "lasers+",
                        "missions+",
                        "gravityLaser+"),
                changes);
    }

    @Test
    void namesAreFoundIgnoringCase() {
        assertEquals(Feature.UFO, this.features.find("Ufo").orElseThrow());
        assertEquals(Feature.ARMORED_CAR, this.features.find("armoredCar").orElseThrow());
        assertTrue(this.features.find("titan").isEmpty());
    }

    @Test
    void theOwnersOfVehiclesHaveTheirTimes() throws IOException {
        assertTrue(written().contains("\"unusedMinutes\": 30"), written());
        assertTrue(written().contains("\"awayMinutes\": 30"), written());
        write("{\"vehicleOwner\": {\"unusedMinutes\": 0, \"awayMinutes\": 90}}");
        SpaceConfig config = new SpaceConfig(LOGGER, this.folder);
        assertEquals(1, config.getVehicleUnusedMinutes(), "at least a minute");
        assertEquals(90, config.getVehicleAwayMinutes());
        write("{\"vehicleOwner\": null}");
        assertEquals(30, new SpaceConfig(LOGGER, this.folder).getVehicleUnusedMinutes());
        write("{\"configVersion\": 4, \"vehicles\": {\"owner\": {\"unusedMinutes\": 45, \"awayMinutes\": \"soon\"}}}");
        config = new SpaceConfig(LOGGER, this.folder);
        assertEquals(45, config.getVehicleUnusedMinutes());
        assertEquals(30, config.getVehicleAwayMinutes(), "no number");
    }

    // region Layout of today
    @Test
    void aNewFileHasTheSectionsAndTheUsualTimes() throws IOException {
        Files.delete(this.folder.resolve(SpaceConfig.FILE_NAME));
        load();
        JsonObject file = JsonParser.parseString(written()).getAsJsonObject();
        assertEquals(5, file.get("configVersion").getAsInt());
        assertEquals(
                30,
                SpaceConfigUpgradeTest.at(file, "vehicles.owner.unusedMinutes").getAsInt());
        assertEquals(
                30,
                SpaceConfigUpgradeTest.at(file, "vehicles.owner.awayMinutes").getAsInt());
        assertFalse(SpaceConfigUpgradeTest.at(file, "storage.enabled").getAsBoolean());
        assertFalse(written().contains("features"), written());
    }

    @Test
    void theLiveFileIsMovedOnceAndThenStaysAsItIs() throws IOException {
        write(SpaceConfigUpgradeTest.LIVE);
        String moved = written();
        assertTrue(moved.contains("\"configVersion\": 5"), moved);
        assertTrue(this.features.isOn(Feature.SPACE_STATION));
        assertTrue(this.features.isOn(Feature.CHICKEN_REWARD));
        assertFalse(this.features.isOn(Feature.MOON));
        assertEquals(
                new JsonPrimitive(1600),
                SpaceConfigUpgradeTest.at(JsonParser.parseString(moved).getAsJsonObject(), "storage.own.pagePrices")
                        .getAsJsonArray()
                        .get(4));
        load();
        assertEquals(moved, written(), "a file of this layout stays as it is");
    }

    @Test
    void aSwitchIsWrittenAtItsPlace() throws IOException {
        this.features.set(Feature.ARMORED_CAR, false);
        assertEquals(new JsonPrimitive(false), switchIn(Feature.ARMORED_CAR));
        assertTrue(written().contains("\"armoredCar\": false"), written());
    }

    @Test
    void unknownKeysInTheSectionsStay() throws IOException {
        write("{\"configVersion\": 4, \"worlds\": {\"moon\": true, \"titan\": true}, \"life\": 5}");
        assertTrue(this.features.isOn(Feature.MOON));
        assertFalse(this.features.isOn(Feature.MARS), "missing switches are off");
        assertTrue(written().contains("\"titan\": true"), written());
        assertTrue(written().contains("\"cows\": false"), "the broken section is replaced: " + written());
    }
    // endregion
}
