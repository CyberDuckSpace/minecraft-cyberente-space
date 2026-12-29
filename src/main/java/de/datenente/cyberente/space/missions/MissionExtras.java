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
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Gives the missions of an older {@code missions.json} what the bundled ones have got since. Each thing once, a mark in the
 * file says so: what an admin changes or takes out afterwards stays. Only for missions that still have the same job and
 * number of stages.
 */
final class MissionExtras {

    private static final String DISTANCES = "distances";
    private static final String COIN_ITEMS = "coinItems";

    private static final String STAGES = "stages";
    private static final String TASK = "task";
    private static final String DISTANCE = "distance";
    private static final String COIN_ITEM = "coinItem";

    private MissionExtras() {}

    /** Whether something changed. */
    static boolean fill(JsonObject own, JsonObject bundled) {
        boolean isNew = once(DISTANCES, own, bundled, MissionExtras::addDistances);
        return once(COIN_ITEMS, own, bundled, MissionExtras::addCoinItem) || isNew;
    }

    /** @param add changes the own mission after the bundled one */
    private static boolean once(
            String mark, JsonObject own, JsonObject bundled, BiConsumer<JsonObject, JsonObject> add) {
        if (own.has(mark) || !(own.get(MissionConfig.MISSIONS) instanceof JsonArray missions)) return false;
        own.addProperty(mark, true);
        for (JsonElement mission : missions) {
            if (!(mission instanceof JsonObject entry)) continue;
            bundled.getAsJsonArray(MissionConfig.MISSIONS).asList().stream()
                    .map(JsonElement::getAsJsonObject)
                    .filter(model -> isSame(entry, model))
                    .findFirst()
                    .ifPresent(model -> add.accept(entry, model));
        }
        return true;
    }

    private static boolean isSame(JsonObject own, JsonObject model) {
        return Objects.equals(own.get("id"), model.get("id"))
                && Objects.equals(task(own, "type"), task(model, "type"))
                && Objects.equals(task(own, "target"), task(model, "target"))
                && stages(own).size() == stages(model).size();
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

    private static void addDistances(JsonObject own, JsonObject model) {
        List<JsonObject> stages = stages(own);
        if (stages.stream().anyMatch(stage -> stage.has(DISTANCE))) return;
        List<JsonObject> models = stages(model);
        for (int index = 0; index < stages.size(); index++) {
            JsonElement distance = models.get(index).get(DISTANCE);
            if (distance != null) stages.get(index).add(DISTANCE, distance.deepCopy());
        }
    }

    /** With other wages the usual half of the coins fits better. */
    private static void addCoinItem(JsonObject own, JsonObject model) {
        if (!own.has(COIN_ITEM) && model.has(COIN_ITEM) && isPaidTheSame(stages(own), stages(model))) {
            own.add(COIN_ITEM, model.get(COIN_ITEM));
        }
    }

    private static boolean isPaidTheSame(List<JsonObject> stages, List<JsonObject> models) {
        return IntStream.range(0, stages.size())
                .allMatch(index -> Stream.of("amount", "coins")
                        .allMatch(key -> Objects.equals(
                                stages.get(index).get(key), models.get(index).get(key))));
    }
}
