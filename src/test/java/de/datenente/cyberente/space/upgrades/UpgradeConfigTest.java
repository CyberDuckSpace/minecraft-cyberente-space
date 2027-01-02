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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpgradeConfigTest {

    static final List<Device> DEVICES = List.of(
            GunPower.DEVICE,
            RiflePower.DEVICE,
            GravityPower.DEVICE,
            BeamBoost.DEVICE,
            MiningPower.DRILL,
            MiningPower.LASER,
            BladePower.DEVICE,
            QuackPower.DEVICE);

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

    private static JsonArray levels(JsonObject json, String device, String value) {
        return json.getAsJsonObject(device).getAsJsonArray(value);
    }

    private static JsonObject level(JsonObject json, String device, String value, int level) {
        return levels(json, device, value).get(level - 1).getAsJsonObject();
    }

    private void write(JsonObject json) throws Exception {
        Files.writeString(this.folder.resolve(UpgradeConfig.FILE_NAME), json.toString());
    }

    @Test
    void theTemplateHasNoMistakes() {
        UpgradeConfig config = load();
        assertTrue(Files.exists(this.folder.resolve(UpgradeConfig.FILE_NAME)));
        for (Device device : DEVICES) {
            Map<DeviceValue, List<Step>> steps = config.steps(device);
            for (DeviceValue value : device.values()) {
                int size = levels(template(), device.id(), value.id()).size();
                assertEquals(size, steps.get(value).size(), device.id() + " " + value.id());
            }
        }
        verify(this.logger, never()).warning(anyString());
        assertEquals(
                5,
                config.steps(GunPower.DEVICE)
                        .get(GunPower.DEVICE.values().get(2))
                        .size());
        assertEquals(
                7,
                config.steps(BeamBoost.DEVICE)
                        .get(BeamBoost.DEVICE.values().get(2))
                        .size());
    }

    @Test
    void everyLevelIsBetterThanTheOneBefore() {
        for (Device device : DEVICES) {
            load().steps(device).forEach((value, steps) -> {
                for (Figure figure : value.figures()) {
                    double before = figure.usual();
                    for (Step step : steps) {
                        double now = step.figures().get(figure);
                        assertTrue(figure.limit() > figure.usual() ? now > before : now < before, device + ": " + now);
                        before = now;
                    }
                }
            });
        }
    }

    @Test
    void pricesRise() {
        List<Long> usual = List.of(60L, 150L, 350L, 600L, 900L, 1300L, 1800L, 2400L, 3100L, 4000L);
        // Few levels that bring much more, and one that is only fun
        Map<ValueKind, List<Long>> others = Map.of(
                ValueKind.AREA,
                List.of(600L, 1800L),
                ValueKind.LUCK,
                List.of(350L, 900L, 1800L),
                ValueKind.QUACK,
                List.of(40L, 80L, 160L));
        for (Device device : DEVICES) {
            for (Map.Entry<DeviceValue, List<Step>> value : load().steps(device).entrySet()) {
                List<Price> prices = value.getValue().stream().map(Step::price).toList();
                ValueKind kind = value.getKey().kind();
                assertEquals(
                        others.getOrDefault(kind, usual.subList(0, prices.size())),
                        prices.stream().map(Price::coins).toList());
                for (int index = 0; index < prices.size(); index++) {
                    Price price = prices.get(index);
                    assertTrue(price.isValid());
                    assertTrue(price.crystals() > 0, "free without money");
                    assertEquals(price.coins() >= 350, price.ore() > 0);
                    assertEquals(price.coins() >= 1300, price.resin() > 0);
                    if (index == 0) continue;
                    Price before = prices.get(index - 1);
                    assertTrue(price.crystals() >= before.crystals()
                            && price.ore() >= before.ore()
                            && price.resin() >= before.resin());
                }
            }
        }
    }

    @Test
    void theLastLevelIsAsPlanned() {
        Levels best = Levels.single(DeviceValue.MAX_LEVEL);
        assertEquals(new GunPower(19, 80, 10), strongest(GunPower.DEVICE, best, GunPower::of));
        assertEquals(new GunPower(30, 128, 20, 2), strongest(RiflePower.DEVICE, best, RiflePower::of));
        assertEquals(new BladePower(10), strongest(BladePower.DEVICE, best, BladePower::of));
        assertEquals(new QuackPower(1, 3.2, 0.55), strongest(QuackPower.DEVICE, best, QuackPower::of));
        assertEquals(new GravityPower(32, 2, 2.5, 3), strongest(GravityPower.DEVICE, best, GravityPower::of));
        assertEquals(new BeamBoost(80, 0.7, 16), strongest(BeamBoost.DEVICE, best, BeamBoost::of));
        assertEquals(new MiningPower(3, 8, 9, 3), strongest(MiningPower.DRILL, best, MiningPower::of));
        assertEquals(new MiningPower(3, 24, 9, 3), strongest(MiningPower.LASER, best, MiningPower::of));
    }

    private <T> T strongest(Device device, Levels levels, Function<Strength, T> strength) {
        return new Track<>(device, load().steps(device), () -> true, strength).at(levels);
    }

    @Test
    void tooMuchForTheServerIsLeftOut() throws Exception {
        JsonObject json = template();
        level(json, "gravity_laser", "range", 3).addProperty("reach", 40);
        level(json, "laser_gun", "pause", 2).addProperty("pauseTicks", 1);
        level(json, "tractor_beam", "targets", 1).addProperty("moreTargets", 500);
        write(json);
        UpgradeConfig config = load();
        DeviceValue pause = GunPower.DEVICE.values().get(2);
        assertEquals(
                6,
                config.steps(GravityPower.DEVICE)
                        .get(GravityPower.DEVICE.values().get(0))
                        .size());
        assertEquals(
                6,
                config.steps(BeamBoost.DEVICE)
                        .get(BeamBoost.DEVICE.values().get(2))
                        .size());
        Step second = config.steps(GunPower.DEVICE).get(pause).get(1);
        assertEquals(12, second.figures().get(pause.figures().getFirst()));
        assertEquals(350, second.price().coins(), "figures and price move up together");
    }

    @Test
    void whatIsMissingIsAsBundled() throws Exception {
        JsonObject json = template();
        json.remove("tractor_beam");
        json.getAsJsonObject("laser_gun").remove("range");
        write(json);
        assertEquals(
                7,
                load().steps(BeamBoost.DEVICE)
                        .get(BeamBoost.DEVICE.values().get(0))
                        .size());
        assertEquals(
                7,
                load().steps(GunPower.DEVICE)
                        .get(GunPower.DEVICE.values().get(1))
                        .size());
    }

    /** A file from before the rifle: it is there with its levels, and the own values of the others stay. */
    @Test
    void theRifleComesIntoAnExistingFile() throws Exception {
        JsonObject json = template();
        json.remove("laser_rifle");
        level(json, "laser_gun", "damage", 1).addProperty("damage", 7.5);
        write(json);
        UpgradeConfig config = load();
        assertEquals(new GunPower(30, 128, 20, 2), strongest(RiflePower.DEVICE, Levels.single(10), RiflePower::of));
        DeviceValue damage = GunPower.DEVICE.values().getFirst();
        assertEquals(
                7.5,
                config.steps(GunPower.DEVICE)
                        .get(damage)
                        .getFirst()
                        .figures()
                        .get(damage.figures().getFirst()));
        verify(this.logger, never()).warning(anyString());
        json.add("laser_rifle", template().get("laser_rifle"));
        assertEquals(
                json,
                JsonFiles.file(this.folder.resolve(UpgradeConfig.FILE_NAME), this.logger)
                        .orElseThrow(),
                "the file has it for the admin to change");
    }

    /** A file of Space 2.4: who has not touched it gets the ten levels, nobody has less damage than before. */
    @Test
    void moreLevelsComeIntoAnUnchangedList() throws Exception {
        JsonObject before = JsonFiles.resource(UpgradeConfig.class, "upgrades-seven.json", this.logger)
                .orElseThrow();
        JsonObject json = template();
        json.getAsJsonObject("laser_rifle")
                .add("pause", levels(before, "laser_rifle", "pause").deepCopy());
        for (String device : before.keySet()) {
            JsonArray seven = levels(before, device, "damage");
            assertEquals(7, seven.size());
            for (int level = 1; level <= seven.size(); level++) {
                double now =
                        level(template(), device, "damage", level).get("damage").getAsDouble();
                assertTrue(now
                        >= level(before, device, "damage", level).get("damage").getAsDouble());
            }
            json.getAsJsonObject(device).add("damage", seven.deepCopy());
        }
        json.remove("energy_blade");
        write(json);
        load();
        Path file = this.folder.resolve(UpgradeConfig.FILE_NAME);
        assertEquals(template(), JsonFiles.file(file, this.logger).orElseThrow());

        level(json, "laser_gun", "damage", 7).addProperty("coins", 5);
        write(json);
        load();
        JsonObject own = JsonFiles.file(file, this.logger).orElseThrow();
        assertEquals(levels(json, "laser_gun", "damage"), levels(own, "laser_gun", "damage"), "own prices stay");
        assertEquals(10, levels(own, "laser_rifle", "damage").size());
        assertEquals(10, levels(own, "laser_rifle", "pause").size());
    }

    /** Shorter, and a target that was just hit would take nothing: every level has to bring something. */
    @Test
    void everyPauseOfTheRifleIsLongerThanATargetIsSafe() {
        DeviceValue pause = RiflePower.DEVICE.values().get(2);
        assertEquals(ValueKind.PAUSE, pause.kind());
        assertTrue(pause.figures().getFirst().limit() > 10);
    }

    /** Only the SMG hits again that fast, see {@link GunPower#isRapid}. */
    @Test
    void onlyTheSmgIsRapid() {
        assertTrue(SmgPower.USUAL.isRapid());
        assertFalse(GunPower.USUAL.isRapid());
        assertFalse(strongest(GunPower.DEVICE, Levels.single(10), GunPower::of).isRapid());
        assertEquals(new GunPower(4, 48, 2), strongest(SmgPower.DEVICE, Levels.single(10), SmgPower::of));
    }

    @Test
    void withoutLevelsAllIsAsBefore() {
        assertEquals(new GunPower(6, 32, 15), GunPower.USUAL);
        assertEquals(new GunPower(14, 64, 50, 0), RiflePower.USUAL);
        assertEquals(new GunPower(1.6, 24, 4), SmgPower.USUAL);
        assertEquals(new GravityPower(12, 1, 1.5, 1), GravityPower.USUAL);
        assertEquals(8, GravityPower.USUAL.hold(), 1e-9);
        assertEquals(14, GravityPower.USUAL.breaking());
        assertEquals(new BeamBoost(32, 0.25, 0), BeamBoost.of(Strength.USUAL));
        assertEquals(new MiningPower(1, 8, 1, 0), MiningPower.USUAL);
    }

    /** A file from before there were drill and mining laser. */
    @Test
    void newDevicesComeIntoAnOwnFile() throws Exception {
        JsonObject json = template();
        json.remove("mining_drill");
        json.remove("mining_laser");
        level(json, "laser_gun", "damage", 1).addProperty("coins", 77);
        json.addProperty("note", "mine");
        write(json);
        UpgradeConfig config = load();
        assertEquals(
                7,
                config.steps(MiningPower.LASER)
                        .get(MiningPower.LASER.values().getFirst())
                        .size());
        JsonObject bundled = template();
        for (String device : List.of("mining_drill", "mining_laser")) json.add(device, bundled.get(device));
        String now = Files.readString(this.folder.resolve(UpgradeConfig.FILE_NAME));
        assertEquals(json, JsonParser.parseString(now), "all that was there stays");
        load();
        assertEquals(now, Files.readString(this.folder.resolve(UpgradeConfig.FILE_NAME)));
        verify(this.logger, never()).warning(anyString());
    }

    @Test
    void numbersAreGerman() {
        assertEquals(
                List.of("0,65", "3,5", "12"),
                Stream.of(0.65, 3.5, 12.0).map(Numbers::text).toList());
    }
}
