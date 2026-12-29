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
package de.datenente.cyberente.space.missions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Gives a {@code missions.json} from before there were distances those of the bundled missions, once: what an admin changes
 * or takes out afterwards stays. Only for missions that still have the same job and number of stages.
 */
final class FarStages {

    private static final String MARK = "distances";

    private static final String STAGES = "stages";
    private static final String TASK = "task";
    private static final String DISTANCE = "distance";

    private FarStages() {}

    /** Whether something changed. */
    static boolean fill(JsonObject own, JsonObject bundled) {
        if (own.has(MARK) || !(own.get(MissionConfig.MISSIONS) instanceof JsonArray missions)) return false;
        own.addProperty(MARK, true);
        for (JsonElement mission : missions) {
            if (!(mission instanceof JsonObject entry)) continue;
            bundled.getAsJsonArray(MissionConfig.MISSIONS).asList().stream()
                    .map(JsonElement::getAsJsonObject)
                    .filter(model -> isSame(entry, model))
                    .findFirst()
                    .ifPresent(model -> fill(stages(entry), stages(model)));
        }
        return true;
    }

    private static boolean isSame(JsonObject own, JsonObject model) {
        List<JsonObject> stages = stages(own);
        return Objects.equals(own.get("id"), model.get("id"))
                && Objects.equals(task(own, "type"), task(model, "type"))
                && Objects.equals(task(own, "target"), task(model, "target"))
                && stages.size() == stages(model).size()
                && stages.stream().noneMatch(stage -> stage.has(DISTANCE));
    }

    private static JsonElement task(JsonObject mission, String key) {
        return mission.get(TASK) instanceof JsonObject task && task.get(key) instanceof JsonPrimitive value
                ? value
                : new JsonPrimitive("");
    }

    private static List<JsonObject> stages(JsonObject mission) {
        Stream<JsonElement> stages =
                mission.get(STAGES) instanceof JsonArray list ? list.asList().stream() : Stream.empty();
        return stages.filter(JsonObject.class::isInstance)
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    private static void fill(List<JsonObject> stages, List<JsonObject> models) {
        for (int index = 0; index < stages.size(); index++) {
            JsonElement distance = models.get(index).get(DISTANCE);
            if (distance != null) stages.get(index).add(DISTANCE, distance.deepCopy());
        }
    }
}
