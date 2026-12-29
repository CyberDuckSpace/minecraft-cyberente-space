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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Brings {@code upgrades.json} from Space 2.0 up to date, where one level was for all values of a device. That happens once,
 * and the old file stays beside it. What an admin has changed stays; nothing gets worse for who has bought a level already.
 */
final class SingleLevels {

    /** As it was bundled, to see what an admin has changed. */
    private static final String BUNDLED = "upgrades-single.json";

    private static final String COPY = "upgrades-old%s.json";

    private static final String LEVELS = "levels";
    private static final String COINS = "coins";
    private static final List<String> PRICE = List.of(COINS, "crystals", "ore", "resin");

    private static final int MAX_LEVEL = 5;

    private static final List<Device> DEVICES = List.of(GunPower.DEVICE, GravityPower.DEVICE, BeamBoost.DEVICE);

    /** Where less was allowed than today: a level with more did not count, and the next one moved up. */
    private static final Map<Device, Double> LONGEST =
            Map.of(GunPower.DEVICE, 64.0, GravityPower.DEVICE, 15.5, BeamBoost.DEVICE, 64.0);

    private final Path folder;
    private final Logger logger;

    SingleLevels(Path folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    /** Whether one of the devices still has one level for everything. */
    static boolean isOld(JsonObject own) {
        return DEVICES.stream().anyMatch(device -> isOld(device, own));
    }

    private static boolean isOld(Device device, JsonObject own) {
        return own.get(device.id()) instanceof JsonObject part && part.has(LEVELS);
    }

    /**
     * @param own gets the new form
     * @return whether it can be written; if the old file could not be copied it stays, and the new form only counts until the
     *     server stops
     */
    boolean convert(JsonObject own, JsonObject template) {
        List<Device> old = DEVICES.stream().filter(device -> isOld(device, own)).toList();
        if (old.isEmpty()) return false;
        JsonObject bundled = JsonFiles.resource(SingleLevels.class, BUNDLED, this.logger)
                .orElseThrow(() -> new IllegalStateException(BUNDLED + " is missing in the jar"));
        JsonPart file = new TemplateFile(SingleLevels.class, BUNDLED, this.logger).read(own);
        for (Device device : old) {
            List<JsonObject> levels = valid(device, file.part(device.id()));
            JsonObject part = own.getAsJsonObject(device.id());
            part.remove(LEVELS);
            Conversion conversion = new Conversion(
                    levels,
                    objects(bundled.getAsJsonObject(device.id()).getAsJsonArray(LEVELS)),
                    device.values().size());
            for (DeviceValue value : device.values()) {
                JsonArray now = template.getAsJsonObject(device.id()).getAsJsonArray(value.id());
                part.add(value.id(), conversion.convert(value, objects(now)));
            }
        }
        return keepCopy();
    }

    private static List<JsonObject> objects(JsonArray array) {
        return array.asList().stream().map(element -> element.getAsJsonObject()).toList();
    }

    private static List<JsonObject> valid(Device device, JsonPart part) {
        List<JsonObject> levels = part.list(LEVELS, level -> {
            for (DeviceValue value : device.values()) {
                for (Figure figure : value.figures()) {
                    boolean isTooMuch = value.kind() == ValueKind.RANGE && figure.read(level) > LONGEST.get(device);
                    if (isTooMuch) throw new JsonParseException("\"" + figure.key() + "\" was too much");
                    figure.read(level);
                }
            }
            Price.read(level);
            return level.json();
        });
        return levels.subList(0, Math.min(levels.size(), MAX_LEVEL));
    }

    private boolean keepCopy() {
        Path file = this.folder.resolve(UpgradeConfig.FILE_NAME);
        Path copy = this.folder.resolve(COPY.formatted(""));
        for (int number = 2; Files.exists(copy); number++) copy = this.folder.resolve(COPY.formatted("-" + number));
        try {
            Files.copy(file, copy);
        } catch (IOException ex) {
            this.logger.log(Level.WARNING, "Could not copy " + file + ", so it stays in its old form", ex);
            return false;
        }
        this.logger.info(
                UpgradeConfig.FILE_NAME + " has levels for each value now, the old one is " + copy.getFileName());
        return true;
    }

    /**
     * One device.
     *
     * @param own its levels in the file
     * @param bundled those of Space 2.0
     * @param values how many it has: they share a price that was for all of them
     */
    private record Conversion(List<JsonObject> own, List<JsonObject> bundled, int values) {

        /** @param now what is bundled today */
        JsonArray convert(DeviceValue value, List<JsonObject> now) {
            // Whoever has changed the figures also decides how many levels there are
            List<JsonObject> figures = isUsual(value) ? now : this.own;
            JsonArray levels = new JsonArray();
            long coins = 0;
            for (int index = 0; index < figures.size(); index++) {
                JsonObject level = new JsonObject();
                for (Figure figure : value.figures()) {
                    level.add(figure.key(), figures.get(index).get(figure.key()));
                }
                JsonObject price = price(index, now);
                PRICE.stream().filter(price::has).forEach(key -> level.add(key, price.get(key)));
                // After an own price the next one is not cheaper
                coins = Math.max(coins, price.has(COINS) ? price.get(COINS).getAsLong() : 0);
                if (coins > 0) level.addProperty(COINS, coins);
                levels.add(level);
            }
            return levels;
        }

        private boolean isUsual(DeviceValue value) {
            if (this.own.size() != this.bundled.size()) return false;
            for (int index = 0; index < this.own.size(); index++) {
                for (Figure figure : value.figures()) {
                    if (number(this.own.get(index), figure.key()) != number(this.bundled.get(index), figure.key())) {
                        return false;
                    }
                }
            }
            return true;
        }

        private JsonObject price(int index, List<JsonObject> now) {
            boolean isOwn = index < this.own.size()
                    && (index >= Math.min(this.bundled.size(), now.size())
                            || !hasSamePrice(this.own.get(index), this.bundled.get(index)));
            return isOwn ? share(this.own.get(index)) : now.get(index);
        }

        private static boolean hasSamePrice(JsonObject level, JsonObject other) {
            return PRICE.stream().allMatch(key -> number(level, key) == number(other, key));
        }

        private JsonObject share(JsonObject level) {
            JsonObject price = new JsonObject();
            for (String key : PRICE) {
                int amount = Math.ceilDiv((int) number(level, key), this.values);
                if (amount > 0) price.addProperty(key, amount);
            }
            return price;
        }

        private static double number(JsonObject level, String key) {
            return level.has(key) && !level.get(key).isJsonNull()
                    ? level.get(key).getAsDouble()
                    : 0;
        }
    }
}
