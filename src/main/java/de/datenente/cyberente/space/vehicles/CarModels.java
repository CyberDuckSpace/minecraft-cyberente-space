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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.updater.Version;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.bukkit.Material;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * The car models from the bundled {@code vehicle-models.json}: fixed plugin data (jar only, like the help topics), because
 * the resource pack needs a Bedrock model for every one. The pack has a copy of the file ({@code scripts/car_models.json})
 * and generates the models from it.
 *
 * <pre>
 * "sports": {
 *   "ingredient": "gold_ingot", "driver": [0.35, -0.1], "passengers": [[-0.35, -0.1]],
 *   "parts": [ {"note": "Heckflügel", "role": "body", "center": [0, 1.05, -1.6], "size": [1.6, 0.06, 0.3]}, … ]
 * }
 * </pre>
 *
 * <p>An armoured car also has a {@code "turret"} ({@link CarModel.Turret}), and its parts say with {@code "turret"} how
 * they move. {@code "town": true}, {@code "cabin": true} and {@code "pack": "7.2.0"} are {@link CarModel#isOfTown},
 * {@link CarModel#hasCabin} and {@link CarModel#since}.
 */
public final class CarModels {

    static final String FILE_NAME = "vehicle-models.json";

    /** Model ids go into commands and item model names. */
    static final Pattern ID_PATTERN = Pattern.compile("[a-z]{1,32}");

    /** Coordinates of a place in the car (x, z). */
    static final int PLACE_AXES = 2;

    /** Coordinates per vector (x, y, z). */
    static final int AXES = 3;

    private final Map<String, CarModel> models;

    CarModels(Map<String, CarModel> models) {
        if (!models.containsKey(CarModel.DEFAULT_ID)) {
            throw new IllegalStateException("The car model " + CarModel.DEFAULT_ID + " is missing");
        }
        this.models = Collections.unmodifiableMap(new LinkedHashMap<>(models));
    }

    /** The models of the jar; throws if the bundled file is missing or broken (a broken jar). */
    public static CarModels bundled(Logger logger) {
        JsonObject json = JsonFiles.resource(CarModels.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException("Bundled " + FILE_NAME + " is missing or broken"));
        return new CarModels(read(json));
    }

    static Map<String, CarModel> read(JsonObject json) {
        Map<String, CarModel> models = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String id = entry.getKey();
            if (!ID_PATTERN.matcher(id).matches()) throw new IllegalStateException("Bad car model id " + id);
            JsonObject model = entry.getValue().getAsJsonObject();
            List<Vector2f> passengers = new ArrayList<>();
            for (JsonElement passenger : model.getAsJsonArray("passengers")) {
                passengers.add(place(passenger.getAsJsonArray()));
            }
            List<CarModel.Part> parts = new ArrayList<>();
            for (JsonElement element : model.getAsJsonArray("parts")) {
                JsonObject part = element.getAsJsonObject();
                CarModel.Role role = CarModel.Role.parse(part.get("role").getAsString());
                parts.add(new CarModel.Part(
                        role,
                        vector(part.getAsJsonArray("center")),
                        vector(part.getAsJsonArray("size")),
                        part.has("mouth")
                                ? CarModel.Mouth.parse(part.get("mouth").getAsString())
                                : null,
                        part.has("turret")
                                ? CarModel.TurretPart.parse(part.get("turret").getAsString())
                                : null));
            }
            models.put(
                    id,
                    new CarModel(
                            id,
                            model.has("kind")
                                    ? CarModel.Kind.parse(model.get("kind").getAsString())
                                    : CarModel.Kind.CAR,
                            place(model.getAsJsonArray("driver")),
                            passengers,
                            parts,
                            ingredient(model.get("ingredient").getAsString()),
                            model.has("turret") ? turret(model.getAsJsonObject("turret")) : null,
                            model.has("town") && model.get("town").getAsBoolean(),
                            model.has("cabin") && model.get("cabin").getAsBoolean(),
                            model.has("pack") ? version(model.get("pack").getAsString()) : null));
        }
        return models;
    }

    private static Version version(String text) {
        return Version.parse(text).orElseThrow(() -> new IllegalStateException("Bad version " + text));
    }

    private static CarModel.Turret turret(JsonObject turret) {
        return new CarModel.Turret(
                vector(turret.getAsJsonArray("muzzle")),
                place(turret.getAsJsonArray("center")),
                vector(turret.getAsJsonArray("hinge")));
    }

    static Material ingredient(String name) {
        Material material = Material.matchMaterial(name);
        if (material == null) throw new IllegalStateException("Unknown ingredient " + name);
        return material;
    }

    /** A place in the car: x, z. */
    static Vector2f place(JsonArray array) {
        if (array.size() != PLACE_AXES) throw new IllegalStateException("Expected x, z: " + array);
        return new Vector2f(array.get(0).getAsFloat(), array.get(1).getAsFloat());
    }

    static Vector3f vector(JsonArray array) {
        if (array.size() != AXES) throw new IllegalStateException("Expected x, y, z: " + array);
        return new Vector3f(
                array.get(0).getAsFloat(),
                array.get(1).getAsFloat(),
                array.get(2).getAsFloat());
    }

    /** Those somebody can have, in file order (classic first); without the ones that are only lent in a town. */
    public List<String> ids() {
        return this.models.values().stream()
                .filter(model -> !model.isOfTown())
                .map(CarModel::id)
                .toList();
    }

    public Optional<CarModel> get(String id) {
        return Optional.ofNullable(this.models.get(id.toLowerCase(Locale.ROOT)));
    }

    /** The model, or the classic one if the id is unknown (e.g. stored before a model was removed). */
    public CarModel orDefault(String id) {
        return get(id).orElseGet(() -> this.models.get(CarModel.DEFAULT_ID));
    }
}
