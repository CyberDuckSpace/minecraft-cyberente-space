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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.google.gson.JsonObject;
import de.datenente.cyberente.space.suit.SuitConfig;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpgradeConfigTest {

    private final Logger logger = mock();

    @TempDir
    private Path folder;

    private UpgradeConfig load() {
        return UpgradeConfig.load(this.folder, this.logger);
    }

    private JsonObject template() {
        return JsonFiles.resource(UpgradeConfig.class, UpgradeConfig.FILE_NAME, this.logger)
                .orElseThrow();
    }

    private static JsonObject level(JsonObject json, String device, int level) {
        return json.getAsJsonObject(device)
                .getAsJsonArray("levels")
                .get(level - 1)
                .getAsJsonObject();
    }

    private static <T> List<Price> prices(List<Step<T>> steps) {
        return steps.stream().map(Step::price).toList();
    }

    @Test
    void theTemplateHasThreeLevelsAtThePriceOfASuit() {
        UpgradeConfig config = load();
        verify(this.logger, never()).warning(anyString());
        assertTrue(Files.exists(this.folder.resolve(UpgradeConfig.FILE_NAME)));
        List<Price> suit = SuitConfig.load(this.folder, this.logger)
                .improvements()
                .get(Improvement.PROTECTION)
                .prices();
        assertEquals(3, suit.size());
        assertEquals(suit, prices(config.laserGun()));
        assertEquals(suit, prices(config.gravityLaser()));
        assertEquals(suit, prices(config.tractorBeam()));
    }

    private static <T> void rises(double usual, List<Step<T>> steps, ToDoubleFunction<T> value) {
        double before = usual;
        for (Step<T> step : steps) {
            double now = value.applyAsDouble(step.value());
            assertTrue(now > before, before + " and then " + now);
            before = now;
        }
    }

    @Test
    void everyLevelIsBetterInEverything() {
        UpgradeConfig config = load();
        rises(6, config.laserGun(), GunPower::damage);
        rises(32, config.laserGun(), GunPower::range);
        rises(-15, config.laserGun(), power -> -power.pause());
        rises(GravityPower.USUAL.reach(), config.gravityLaser(), GravityPower::reach);
        rises(GravityPower.USUAL.speed(), config.gravityLaser(), GravityPower::speed);
        rises(GravityPower.USUAL.size(), config.gravityLaser(), GravityPower::size);
        rises(GravityPower.USUAL.lasers(), config.gravityLaser(), GravityPower::lasers);
        rises(32, config.tractorBeam(), BeamBoost::reach);
        rises(0.25, config.tractorBeam(), BeamBoost::lift);
        rises(0, config.tractorBeam(), BeamBoost::moreTargets);
    }

    /** Folia only lets the laser look into the chunks around the player. */
    @Test
    void tooMuchForTheServerIsLeftOut() throws Exception {
        JsonObject json = template();
        level(json, "gravity_laser", 3).addProperty("reach", 40);
        level(json, "laser_gun", 2).addProperty("pauseTicks", 1);
        level(json, "tractor_beam", 1).addProperty("moreTargets", 500);
        Files.writeString(this.folder.resolve(UpgradeConfig.FILE_NAME), json.toString());
        UpgradeConfig config = load();
        assertEquals(2, config.gravityLaser().size());
        assertEquals(9, config.laserGun().get(1).value().damage(), "values and price move up together");
        assertEquals(1000, config.laserGun().get(1).price().coins());
        assertEquals(2, config.tractorBeam().size());
    }

    @Test
    void aMissingDeviceIsAsUsual() throws Exception {
        JsonObject json = template();
        json.remove("tractor_beam");
        Files.writeString(this.folder.resolve(UpgradeConfig.FILE_NAME), json.toString());
        assertEquals(3, load().tractorBeam().size());
    }

    @Test
    void theUsualGravityLaserIsAsBefore() {
        assertEquals(8, GravityPower.USUAL.hold(), 1e-9);
        assertEquals(14, GravityPower.USUAL.breaking());
    }

    @Test
    void numbersAreGerman() {
        assertEquals(
                List.of("0,65", "3,5", "12"),
                Stream.of(0.65, 3.5, 12.0).map(Numbers::text).toList());
    }
}
