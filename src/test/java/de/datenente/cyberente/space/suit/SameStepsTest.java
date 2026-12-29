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
package de.datenente.cyberente.space.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.suit.SuitRules.Track;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Files from Space 2.0, where each level brought the same and went as far in every material. */
class SameStepsTest {

    private final Logger logger = mock();

    @TempDir
    private Path folder;

    private JsonObject old;

    /** As it was bundled. */
    @BeforeEach
    void prepare() {
        this.old = template();
        this.old
                .getAsJsonObject("materials")
                .asMap()
                .values()
                .forEach(grade -> grade.getAsJsonObject().remove("maxLevel"));
        for (Improvement improvement : Improvement.values()) {
            JsonObject track = track(improvement);
            track.add("perLevel", track.remove("values").getAsJsonArray().get(0));
            JsonArray levels = levels(improvement);
            while (levels.size() > 3) levels.remove(3);
        }
    }

    private JsonObject template() {
        return JsonFiles.resource(SuitConfig.class, SuitConfig.FILE_NAME, this.logger)
                .orElseThrow();
    }

    private JsonObject track(Improvement improvement) {
        return this.old.getAsJsonObject("improvements").getAsJsonObject(improvement.id());
    }

    private JsonArray levels(Improvement improvement) {
        return track(improvement).getAsJsonArray("levels");
    }

    private Path file() {
        return this.folder.resolve(SuitConfig.FILE_NAME);
    }

    private JsonObject written(String name) {
        return JsonFiles.file(this.folder.resolve(name), this.logger).orElseThrow();
    }

    private SuitConfig load() throws Exception {
        Files.writeString(file(), this.old.toString());
        return SuitConfig.load(this.folder, this.logger);
    }

    /** For each material and level that somebody can have. */
    private void nothingIsWorse(SuitConfig config) {
        SuitRules rules = config.rules(() -> true);
        for (Improvement improvement : Improvement.values()) {
            double perLevel = track(improvement).get("perLevel").getAsDouble();
            for (SuitMaterial material : SuitMaterial.values()) {
                for (int level = 1; level <= Math.max(3, levels(improvement).size()); level++) {
                    double before = perLevel * level * rules.effect(material);
                    double now = rules.value(improvement, material, level);
                    assertTrue(now >= before - 1e-9, improvement + " " + material + " " + level + ": " + now);
                }
            }
        }
    }

    @Test
    void anUnchangedFileIsAsBundled() throws Exception {
        nothingIsWorse(load());
        assertEquals(template(), written("suit.json"));
        assertEquals(this.old, written("suit-old.json"));
    }

    @Test
    void thatHappensOnce() throws Exception {
        load();
        String now = Files.readString(file());
        SuitConfig.load(this.folder, this.logger);
        assertEquals(now, Files.readString(file()));
        assertFalse(Files.exists(this.folder.resolve("suit-old-2.json")));
    }

    @Test
    void ownStrengthStaysAndGoesOnInProportion() throws Exception {
        track(Improvement.LASER_PROTECTION).addProperty("perLevel", 2);
        track(Improvement.JUMP).addProperty("perLevel", 0);
        track(Improvement.SPEED).addProperty("perLevel", 30);
        SuitConfig config = load();
        nothingIsWorse(config);
        assertEquals(
                List.of(2.0, 4.0, 6.0, 6.75, 7.5, 8.0, 8.5),
                config.improvements().get(Improvement.LASER_PROTECTION).values());
        assertEquals(0, config.improvements().get(Improvement.JUMP).value(7));
        assertEquals(100, config.improvements().get(Improvement.SPEED).value(7), "never more");
    }

    @Test
    void ownPricesStay() throws Exception {
        levels(Improvement.SPEED).get(2).getAsJsonObject().addProperty("coins", 3000);
        List<Price> prices = load().improvements().get(Improvement.SPEED).prices();
        assertEquals(
                List.of(150L, 400L, 3000L, 3000L, 3000L, 3200L, 4500L),
                prices.stream().map(Price::coins).toList());
    }

    @Test
    void moreOrFewerLevelsStay() throws Exception {
        for (int level = 4; level <= 5; level++) {
            levels(Improvement.PROTECTION)
                    .add(levels(Improvement.PROTECTION).get(2).deepCopy());
        }
        levels(Improvement.JUMP).remove(2);
        track(Improvement.SPEED).add("levels", new JsonArray());
        SuitConfig config = load();
        nothingIsWorse(config);
        Track protection = config.improvements().get(Improvement.PROTECTION);
        assertEquals(5, protection.prices().size());
        assertEquals(3.5, protection.value(5), 1e-9, "as before, although it is less today");
        assertEquals(2, config.improvements().get(Improvement.JUMP).prices().size());
        Track speed = config.improvements().get(Improvement.SPEED);
        assertTrue(speed.prices().isEmpty(), "not at the bench");
        assertEquals(12, speed.value(3), "who has it keeps it");
    }

    @Test
    void ownMaterialsStay() throws Exception {
        JsonObject materials = this.old.getAsJsonObject("materials");
        materials.getAsJsonObject("leather").addProperty("effectPercent", 50);
        materials.getAsJsonObject("iron").addProperty("maxLevel", 6);
        SuitConfig config = load();
        assertEquals(new SuitRules.Grade(50, 1, 3), config.materials().get(SuitMaterial.LEATHER));
        assertEquals(6, config.materials().get(SuitMaterial.IRON).maxLevel());
    }

    /** Whoever adds something else to the modules, before or after, is not disturbed. */
    @Test
    void theRestOfTheFileStays() throws Exception {
        this.old.addProperty("resin", true);
        this.old.add(
                "modules", JsonParser.parseString("{\"magnet\": [{\"coins\": 1}, {\"coins\": 2}, {\"coins\": 3}]}"));
        load();
        assertEquals(this.old.get("modules"), written("suit.json").get("modules"));
        assertTrue(written("suit.json").has("resin"));
    }

    @Test
    void ifThereIsNoCopyTheFileStays() throws Exception {
        // It cannot be written there
        Files.createSymbolicLink(this.folder.resolve("suit-old.json"), this.folder.resolve("missing/file"));
        SuitConfig config = load();
        assertEquals(this.old, written("suit.json"));
        assertEquals(17, config.improvements().get(Improvement.LASER_PROTECTION).value(7), "but the new form counts");
    }
}
