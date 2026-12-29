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

import com.google.gson.JsonObject;
import de.datenente.cyberente.space.suit.SuitRules.Grade;
import de.datenente.cyberente.space.suit.SuitRules.Track;
import de.datenente.cyberente.space.suit.bench.SuitPrices;
import de.datenente.cyberente.space.suit.improvements.Improvement;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

/**
 * {@code suit.json}: what modules and improvements cost, how strong the materials are and what each level of an improvement
 * brings. Read on start.
 *
 * @param modules what they cost
 */
public record SuitConfig(SuitPrices modules, Map<SuitMaterial, Grade> materials, Map<Improvement, Track> improvements) {

    public static final String FILE_NAME = "suit.json";

    private static final String MATERIALS = "materials";
    private static final String IMPROVEMENTS = "improvements";

    private static final int MAX_PER_LEVEL = 100;

    /** Writes the file if there is none yet; an older one gets what is new. */
    public static SuitConfig load(Path dataDirectory, Logger logger) {
        return read(file(logger).load(dataDirectory, SuitConfig::addMissing), logger);
    }

    private static boolean addMissing(JsonObject own, JsonObject template) {
        boolean isChanged = false;
        for (String part : List.of(MATERIALS, IMPROVEMENTS)) {
            if (own.has(part)) continue;
            own.add(part, template.get(part).deepCopy());
            isChanged = true;
        }
        return ModuleResin.add(own, template) || isChanged;
    }

    private static TemplateFile file(Logger logger) {
        return new TemplateFile(SuitConfig.class, FILE_NAME, logger);
    }

    static SuitConfig read(JsonPart json, Logger logger) {
        Map<SuitMaterial, Grade> grades = new EnumMap<>(SuitMaterial.class);
        JsonPart materials = json.part(MATERIALS);
        for (SuitMaterial material : SuitMaterial.values()) {
            JsonPart grade = materials.part(material.id());
            int slots = grade.number("slots", 1, SuitModule.MAX_SLOTS);
            grades.put(material, new Grade(grade.number("effectPercent", 1, 100), slots));
        }
        Map<Improvement, Track> tracks = new EnumMap<>(Improvement.class);
        JsonPart improvements = json.part(IMPROVEMENTS);
        for (Improvement improvement : Improvement.values()) {
            JsonPart track = improvements.part(improvement.id());
            List<Price> prices = track.list("levels", Price::read);
            prices = prices.subList(0, Math.min(prices.size(), Improvement.MAX_LEVEL));
            tracks.put(improvement, new Track(track.decimal("perLevel", 0, MAX_PER_LEVEL), prices));
        }
        return new SuitConfig(SuitPrices.read(json.json(), logger), grades, tracks);
    }

    /** @param combat whether the combat suits are on */
    public SuitRules rules(BooleanSupplier combat) {
        return new SuitRules(this.materials, this.improvements, combat);
    }
}
