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

import com.google.gson.JsonObject;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * {@code upgrades.json}: what the levels of all {@link Device}s bring and cost, a list for each value. Read on start. Figures
 * and price of a level stand together, so an entry with a mistake can be left out.
 */
public final class UpgradeConfig {

    public static final String FILE_NAME = "upgrades.json";

    /** The lists that have more levels today, as they were bundled until Space 2.4. */
    private static final String SEVEN_LEVELS = "upgrades-seven.json";

    private final JsonPart file;

    private UpgradeConfig(JsonPart file) {
        this.file = file;
    }

    /**
     * Writes the file if there is none yet; one from before is converted, see {@link SingleLevels}. An own file gets the
     * devices it does not have yet, and more levels where it is as it was once bundled. All own values stay.
     */
    public static UpgradeConfig load(Path dataDirectory, Logger logger) {
        SingleLevels before = new SingleLevels(dataDirectory, logger);
        return new UpgradeConfig(new TemplateFile(UpgradeConfig.class, FILE_NAME, logger)
                .load(dataDirectory, (own, template) -> update(before, own, template, logger)));
    }

    private static boolean update(SingleLevels before, JsonObject own, JsonObject template, Logger logger) {
        boolean isOld = SingleLevels.isOld(own);
        // Without a copy of the old file nothing is written
        if (isOld && !before.convert(own, template)) return false;
        boolean hasMore = addLevels(own, template, logger);
        return addNew(own, template) || hasMore || isOld;
    }

    /** Only for who has never changed the list: then figures and prices are those of today. */
    private static boolean addLevels(JsonObject own, JsonObject template, Logger logger) {
        JsonObject before = JsonFiles.resource(UpgradeConfig.class, SEVEN_LEVELS, logger)
                .orElseThrow(() -> new IllegalStateException(SEVEN_LEVELS + " is missing in the jar"));
        boolean isChanged = false;
        for (String device : before.keySet()) {
            if (!(own.get(device) instanceof JsonObject part)) continue;
            for (var list : before.getAsJsonObject(device).entrySet()) {
                if (!list.getValue().equals(part.get(list.getKey()))) continue;
                part.add(
                        list.getKey(),
                        template.getAsJsonObject(device).get(list.getKey()).deepCopy());
                isChanged = true;
            }
        }
        return isChanged;
    }

    private static boolean addNew(JsonObject own, JsonObject template) {
        List<String> missing =
                template.keySet().stream().filter(id -> !own.has(id)).toList();
        missing.forEach(id -> own.add(id, template.get(id).deepCopy()));
        return !missing.isEmpty();
    }

    /** What is missing in the file is as in the bundled one. */
    public Map<DeviceValue, List<Step>> steps(Device device) {
        JsonPart part = this.file.part(device.id());
        Map<DeviceValue, List<Step>> steps = new HashMap<>();
        for (DeviceValue value : device.values()) {
            List<Step> levels = part.list(value.id(), level -> step(value, level));
            steps.put(value, levels.subList(0, Math.min(levels.size(), value.maxLevel())));
        }
        return steps;
    }

    private static Step step(DeviceValue value, JsonPart level) {
        Map<Figure, Double> figures = new HashMap<>();
        value.figures().forEach(figure -> figures.put(figure, figure.read(level)));
        return new Step(figures, Price.read(level));
    }
}
