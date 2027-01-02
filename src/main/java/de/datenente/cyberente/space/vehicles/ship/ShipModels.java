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
package de.datenente.cyberente.space.vehicles.ship;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * The shapes of the spaceships from the bundled {@code ship-models.json}: fixed plugin data like the car models
 * ({@link CarModels}). The resource pack has finer models of the same shape and size ({@code scripts/ship_design.py});
 * both change together.
 */
public final class ShipModels {

    static final String FILE_NAME = "ship-models.json";

    /** Instead of a block: the part has the colour of the ship. */
    static final String PAINT = "paint";

    private final Map<ShipKind, ShipModel> models = new EnumMap<>(ShipKind.class);

    ShipModels(JsonObject json) {
        for (ShipKind kind : ShipKind.values()) {
            this.models.put(kind, read(json.getAsJsonObject(kind.id())));
        }
    }

    /** The shapes of the jar; throws if the bundled file is missing or broken (a broken jar). */
    public static ShipModels bundled(Logger logger) {
        return new ShipModels(JsonFiles.resource(ShipModels.class, FILE_NAME, logger)
                .orElseThrow(() -> new IllegalStateException("Bundled " + FILE_NAME + " is missing or broken")));
    }

    public ShipModel of(ShipKind kind) {
        return this.models.get(kind);
    }

    /** The height of the tallest ship; planes do not wait above landing places. */
    double tallest() {
        return this.models.entrySet().stream()
                .filter(model -> !model.getKey().isPlane())
                .mapToDouble(model -> model.getValue().height())
                .max()
                .orElseThrow();
    }

    private static ShipModel read(JsonObject model) {
        return new ShipModel(
                model.get("height").getAsDouble(),
                model.get("ground").getAsInt(),
                list(model, "clicks", ShipModels::click),
                list(model, "passengers", passenger -> CarModels.place(passenger.getAsJsonArray())),
                list(model, "exits", exit -> CarModels.place(exit.getAsJsonArray())).stream()
                        .map(ShipModels::exit)
                        .toArray(float[][]::new),
                list(model, "engines", engine -> CarModels.vector(engine.getAsJsonArray())),
                list(model, "hull", ShipModels::part),
                list(model, "ring", ShipModels::part));
    }

    private static <T> List<T> list(JsonObject model, String key, Function<JsonElement, T> reader) {
        List<T> values = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray(key)) values.add(reader.apply(element));
        return List.copyOf(values);
    }

    private static float[] exit(Vector2f place) {
        return new float[] {place.x, place.y};
    }

    private static ShipModel.Click click(JsonElement element) {
        JsonArray click = element.getAsJsonArray();
        return new ShipModel.Click(
                click.get(0).getAsFloat(),
                click.get(1).getAsFloat(),
                click.get(2).getAsFloat(),
                click.get(3).getAsFloat());
    }

    private static ShipModel.Part part(JsonElement element) {
        JsonObject part = element.getAsJsonObject();
        String block = part.get("block").getAsString();
        Vector3f center = CarModels.vector(part.getAsJsonArray("center"));
        Vector3f size = CarModels.vector(part.getAsJsonArray("size"));
        boolean glowing = part.has("light") && part.get("light").getAsBoolean();
        return new ShipModel.Part(block.equals(PAINT) ? null : material(block), glowing, center, size);
    }

    private static Material material(String name) {
        Material material = Material.matchMaterial(name);
        if (material == null) throw new IllegalStateException("Unknown block " + name);
        return material;
    }
}
