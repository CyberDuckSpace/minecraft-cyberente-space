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
package de.datenente.cyberente.space.upgrades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Items and files from Space 2.0, where a device had one level for everything. */
class SingleLevelsTest {

    private static final List<Device> OLD = List.of(GunPower.DEVICE, GravityPower.DEVICE, BeamBoost.DEVICE);

    private final Logger logger = mock();

    @TempDir
    private Path folder;

    private JsonObject old;

    @BeforeEach
    void prepare() {
        this.old = resource("upgrades-single.json");
    }

    private JsonObject resource(String name) {
        return JsonFiles.resource(UpgradeConfig.class, name, this.logger).orElseThrow();
    }

    private Path file() {
        return this.folder.resolve(UpgradeConfig.FILE_NAME);
    }

    private JsonArray levels(String device) {
        return this.old.getAsJsonObject(device).getAsJsonArray("levels");
    }

    private JsonObject level(String device, int level) {
        return levels(device).get(level - 1).getAsJsonObject();
    }

    private UpgradeConfig load() throws Exception {
        Files.writeString(file(), this.old.toString());
        return UpgradeConfig.load(this.folder, this.logger);
    }

    /** For each value and level that somebody can have: at least as good as in the old file. */
    private void nothingIsWorse(UpgradeConfig config) {
        for (Device device : OLD) {
            for (int level = 1; level <= levels(device.id()).size(); level++) {
                for (DeviceValue value : device.values()) {
                    List<Step> steps = config.steps(device).get(value);
                    int now = Math.min(Levels.single(level).of(value), steps.size());
                    for (Figure figure : value.figures()) {
                        double before =
                                level(device.id(), level).get(figure.key()).getAsDouble();
                        double after = steps.get(now - 1).figures().get(figure);
                        boolean isMoreBetter = figure.limit() > figure.usual();
                        assertTrue(
                                isMoreBetter ? after >= before : after <= before,
                                device.id() + " " + figure.key() + " " + level + ": " + before + ", now " + after);
                    }
                }
            }
        }
    }

    @Test
    void whoHasALevelHasNothingWorse() throws Exception {
        assertEquals(3, levels("laser_gun").size());
        nothingIsWorse(UpgradeConfig.load(this.folder, this.logger));
        Files.delete(file());
        nothingIsWorse(load());
    }

    @Test
    void anUnchangedFileIsAsBundled() throws Exception {
        load();
        assertEquals(
                resource(UpgradeConfig.FILE_NAME),
                JsonFiles.file(file(), this.logger).orElseThrow());
        assertEquals(
                this.old,
                JsonFiles.file(this.folder.resolve("upgrades-old.json"), this.logger)
                        .orElseThrow());
    }

    @Test
    void thatHappensOnce() throws Exception {
        load();
        String now = Files.readString(file());
        UpgradeConfig.load(this.folder, this.logger);
        assertEquals(now, Files.readString(file()));
        assertFalse(Files.exists(this.folder.resolve("upgrades-old-2.json")));
        // Somebody puts the old one back
        load();
        assertEquals(now, Files.readString(file()));
        assertTrue(Files.exists(this.folder.resolve("upgrades-old-2.json")));
    }

    @Test
    void ownFiguresStay() throws Exception {
        for (int level = 1; level <= 3; level++) level("laser_gun", level).addProperty("damage", 14 + level);
        UpgradeConfig config = load();
        nothingIsWorse(config);
        DeviceValue damage = GunPower.DEVICE.values().get(0);
        List<Step> steps = config.steps(GunPower.DEVICE).get(damage);
        assertEquals(
                List.of(15.0, 16.0, 17.0),
                steps.stream()
                        .map(step -> step.figures().get(damage.figures().getFirst()))
                        .toList());
        assertEquals(350, steps.get(2).price().coins(), "the price was as usual");
        assertEquals(
                7,
                config.steps(GunPower.DEVICE)
                        .get(GunPower.DEVICE.values().get(1))
                        .size());
    }

    /** What was paid for all values is shared between them. */
    @Test
    void ownPricesStay() throws Exception {
        level("tractor_beam", 3).addProperty("coins", 3001);
        level("tractor_beam", 3).addProperty("crystals", 0);
        UpgradeConfig config = load();
        for (List<Step> steps : config.steps(BeamBoost.DEVICE).values()) {
            assertEquals(
                    List.of(60L, 150L, 1001L, 1001L, 1001L, 1300L, 1800L),
                    steps.stream().map(step -> step.price().coins()).toList());
            assertEquals(new Price(1001, 0, 7), steps.get(2).price());
        }
    }

    @Test
    void moreOrFewerLevelsStay() throws Exception {
        for (int level = 4; level <= 5; level++) {
            JsonObject more = level("gravity_laser", 3).deepCopy();
            more.addProperty("reach", 15 + level / 10.0);
            more.addProperty("lasers", 3);
            more.addProperty("coins", 3000);
            levels("gravity_laser").add(more);
        }
        levels("laser_gun").remove(2);
        this.old.getAsJsonObject("tractor_beam").add("levels", new JsonArray());
        UpgradeConfig config = load();
        nothingIsWorse(config);
        config.steps(GravityPower.DEVICE).values().forEach(steps -> {
            assertEquals(5, steps.size());
            assertEquals(1000, steps.get(4).price().coins());
        });
        config.steps(GunPower.DEVICE).values().forEach(steps -> assertEquals(2, steps.size()));
        config.steps(BeamBoost.DEVICE).values().forEach(steps -> assertEquals(0, steps.size(), "not at the bench"));
    }

    /** It did not count, and the next one had moved up. */
    @Test
    void aLevelWithAMistakeIsStillNone() throws Exception {
        level("gravity_laser", 2).addProperty("reach", 20);
        UpgradeConfig config = load();
        levels("gravity_laser").remove(1);
        nothingIsWorse(config);
    }

    @Test
    void ifThereIsNoCopyTheFileStays() throws Exception {
        Files.writeString(file(), this.old.toString());
        SingleLevels before = new SingleLevels(this.folder.resolve("missing"), this.logger);
        JsonObject own = this.old.deepCopy();
        assertFalse(before.convert(own, resource(UpgradeConfig.FILE_NAME)));
        JsonObject bundled = resource(UpgradeConfig.FILE_NAME);
        OLD.forEach(device -> assertEquals(bundled.get(device.id()), own.get(device.id()), "but the new form counts"));
    }
}
