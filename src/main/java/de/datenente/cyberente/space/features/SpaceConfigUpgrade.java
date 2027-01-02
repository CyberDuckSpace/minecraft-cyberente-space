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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Brings {@code config.json} to the layout of today: from the layouts 1 to 3, with all switches in {@value #FEATURES}, to
 * the sections of {@link ConfigLayout}, and from layout 4 to the new names. Every value is kept; only names of switches this version does not know are left out (reported).
 */
final class SpaceConfigUpgrade {

    private static final String FEATURES = "features";
    private static final String VEHICLE_OWNER = "vehicleOwner";

    /** Parts of the old file that move; everything else stays on the top level. */
    private static final Set<String> MOVED =
            Set.of(ConfigLayout.CONFIG_VERSION, FEATURES, VEHICLE_OWNER, ConfigLayout.STORAGE);

    /** The name of {@link Feature#VEHICLE} in layout 1. */
    private static final String OLD_VEHICLE = "car";

    /** Up to layout 2 a missing switch was on. */
    private static final int MISSING_IS_OFF_SINCE = 3;

    /** The first layout with sections. */
    private static final int SECTIONS_SINCE = 4;

    /** What switches were called before, by their name of today; the old ones in the style of the constants. */
    private static final Map<Feature, String> OLD_NAMES =
            Map.of(Feature.SPACE_STATION, "LOBBY", Feature.SPACE_STATION_HOME, "LOBBY_HOME");

    private SpaceConfigUpgrade() {}

    /**
     * @param old a file of an older layout
     * @param problems gets a message for each part that is left out or replaced
     */
    static JsonObject upgrade(JsonObject old, Consumer<String> problems) {
        if (ConfigLayout.version(old) >= SECTIONS_SINCE) return ConfigLayout.complete(renamed(old), problems);
        JsonObject moved = new JsonObject();
        moved.addProperty(ConfigLayout.CONFIG_VERSION, ConfigLayout.VERSION);
        Map<String, JsonElement> written = new LinkedHashMap<>(
                ConfigLayout.object(old, FEATURES, FEATURES, problems).asMap());
        switches(written, ConfigLayout.version(old)).forEach((feature, on) -> {
            ConfigLayout.Place place = ConfigLayout.place(feature);
            JsonObject target = place.onTop() ? moved : section(moved, place.section());
            target.addProperty(place.key(), on);
        });
        written.keySet().forEach(name -> problems.accept(FEATURES + "." + name + " is unknown and left out"));
        if (old.get(VEHICLE_OWNER) instanceof JsonObject owner) {
            section(moved, ConfigLayout.VEHICLES).add(ConfigLayout.OWNER, owner);
        }
        JsonObject storage = section(moved, ConfigLayout.STORAGE);
        ConfigLayout.object(old, ConfigLayout.STORAGE, ConfigLayout.STORAGE, problems)
                .entrySet()
                .forEach(entry -> {
                    if (!storage.has(entry.getKey())) storage.add(entry.getKey(), entry.getValue());
                });
        old.entrySet().forEach(entry -> {
            if (!MOVED.contains(entry.getKey()) && !moved.has(entry.getKey()))
                moved.add(entry.getKey(), entry.getValue());
        });
        return ConfigLayout.complete(moved, problems);
    }

    /** Layout 4: the switches are where they belong, some with an old name. The value of today wins if a file has both. */
    private static JsonObject renamed(JsonObject old) {
        JsonObject config = old.deepCopy();
        OLD_NAMES.forEach((feature, before) -> {
            ConfigLayout.Place place = ConfigLayout.place(feature);
            if (!(config.get(place.section()) instanceof JsonObject section)) return;
            JsonElement value = section.remove(Feature.camelCase(before));
            if (value != null && !section.has(place.key())) section.add(place.key(), value);
        });
        return config;
    }

    /**
     * Every switch with its value; takes the known names out of {@code written}.
     *
     * @param version of the file
     */
    private static Map<Feature, Boolean> switches(Map<String, JsonElement> written, int version) {
        Map<Feature, Boolean> switches = new EnumMap<>(Feature.class);
        for (Feature feature : Feature.values()) {
            Boolean on = bool(written.remove(oldName(feature)));
            if (on != null) switches.put(feature, on);
        }
        // Whoever switched cars off must not get them back under the new name
        Boolean oldVehicle = bool(written.remove(OLD_VEHICLE));
        if (oldVehicle != null) switches.putIfAbsent(Feature.VEHICLE, oldVehicle);
        boolean onIfMissing = version < MISSING_IS_OFF_SINCE;
        if (onIfMissing) splitVehicles(switches);
        for (Feature feature : Feature.values()) {
            switches.putIfAbsent(feature, onIfMissing || feature.isOnIfMissing());
        }
        return switches;
    }

    /** Up to layout 2 UFOs did not depend on the switch for cars and boats: they stay as they were. */
    private static void splitVehicles(Map<Feature, Boolean> switches) {
        boolean withoutCars = Boolean.FALSE.equals(switches.get(Feature.VEHICLE));
        if (!withoutCars || Boolean.FALSE.equals(switches.get(Feature.UFO))) return;
        switches.put(Feature.VEHICLE, true);
        switches.put(Feature.CARS, false);
        switches.put(Feature.BOATS, false);
    }

    /** The name up to layout 3, for example {@code armored_car}. */
    static String oldName(Feature feature) {
        return OLD_NAMES.getOrDefault(feature, feature.name()).toLowerCase(Locale.ROOT);
    }

    /** As Gson read a switch up to layout 3; null if it is missing. */
    private static @Nullable Boolean bool(@Nullable JsonElement value) {
        if (!(value instanceof JsonPrimitive primitive) || primitive.isNumber()) return null;
        return primitive.isBoolean() ? primitive.getAsBoolean() : Boolean.parseBoolean(primitive.getAsString());
    }

    private static JsonObject section(JsonObject config, String name) {
        if (config.get(name) instanceof JsonObject existing) return existing;
        JsonObject section = new JsonObject();
        config.add(name, section);
        return section;
    }
}
