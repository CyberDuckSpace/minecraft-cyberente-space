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
package de.datenente.cyberente.space.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** What is new comes into an existing file once, and nothing of the admin is lost. */
class ShopUpdateTest {

    /** Everything that can be new: a station, an item and a group. */
    private static final String BUNDLED = """
            {"groups": [
              {"name": "A", "icon": "a", "stations": ["moon", "end"], "items": [{"item": "a", "price": 5}]},
              {"name": "B", "icon": "b", "items": [{"item": "b", "price": 1}, {"item": "vehicle:c", "price": 2}]},
              {"name": "C", "icon": "c", "stations": ["earth"], "items": [{"item": "d", "price": 3}]}
            ], "news": ["A: end", "B: vehicle:c", "C"]}""";

    private static final String A = """
            {"name": "A", "icon": "a", "stations": ["moon"], "items": [{"item": "a", "price": 5}]}""";
    private static final String B = """
            {"name": "B", "icon": "b", "items": [{"item": "b", "price": 1}]}""";

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static JsonObject file(String... groups) {
        return json("{\"groups\": [" + String.join(",", groups) + "]}");
    }

    private static List<JsonElement> groups(JsonObject file) {
        return file.getAsJsonArray("groups").asList();
    }

    @Test
    void anUnchangedFileIsAsTheBundledOneAfterwards() {
        JsonObject own = file(A, B);
        assertTrue(ShopUpdate.apply(own, json(BUNDLED)));
        assertEquals(json(BUNDLED), own);
        assertFalse(ShopUpdate.apply(own, json(BUNDLED)), "only once");
    }

    @Test
    void whatTheAdminHasChangedStays() {
        String price = A.replace("5", "6");
        String station = B.replace("\"icon\": \"b\"", "\"icon\": \"b\", \"stations\": [\"moon\"]");
        String same = "{\"name\": \"C\", \"items\": []}";
        JsonObject own = file(price, station, same);
        ShopUpdate.apply(own, json(BUNDLED));
        assertEquals(
                Stream.of(price, station, same)
                        .map(text -> (JsonElement) json(text))
                        .toList(),
                groups(own));
    }

    @Test
    void whatIsTakenOutStaysAway() {
        JsonObject own = file(B);
        ShopUpdate.apply(own, json(BUNDLED));
        assertEquals(2, groups(own).size(), "A was deleted before");
        groups(own).removeLast();
        groups(own).set(0, json(B));
        assertFalse(ShopUpdate.apply(own, json(BUNDLED)));
        assertEquals(List.of(json(B)), groups(own));
    }

    @Test
    void laterNewsComeToo() {
        JsonObject own = file(A, B);
        own.add("news", json("{\"news\": [\"A: end\"]}").get("news"));
        assertTrue(ShopUpdate.apply(own, json(BUNDLED)));
        assertEquals(json(A), groups(own).getFirst(), "taken out by the admin");
        assertEquals(
                json(BUNDLED).getAsJsonArray("groups").asList().subList(1, 3),
                groups(own).subList(1, 3));
    }

    /** As it is on the servers since 2.0: with prices of the admin and one group less. */
    @Test
    void theMarketComesIntoAFileFromBeforeTheTown() {
        JsonObject bundled = JsonFiles.resource(ShopConfig.class, ShopConfig.FILE_NAME, Logger.getAnonymousLogger())
                .orElseThrow();
        JsonObject own = bundled.deepCopy();
        JsonElement market = groups(own).removeLast();
        assertEquals("Entenmarkt", market.getAsJsonObject().get("name").getAsString());
        own.getAsJsonArray("news").asList().remove(new JsonPrimitive("Entenmarkt"));
        groups(own).remove(1);
        groups(own).getFirst().getAsJsonObject().addProperty("name", "Meins");
        List<JsonElement> before = List.copyOf(groups(own));

        assertTrue(ShopUpdate.apply(own, bundled));
        assertEquals(before, groups(own).subList(0, before.size()));
        assertEquals(
                List.of(market), groups(own).subList(before.size(), groups(own).size()));
        assertEquals(bundled.get("purchases"), own.get("purchases"));

        groups(own).removeLast();
        assertFalse(ShopUpdate.apply(own, bundled), "taken out by the admin");
    }

    /** A name with a mistake would never reach an existing file. */
    @Test
    void allNewsOfTheBundledFileAreInIt() {
        JsonObject bundled = JsonFiles.resource(ShopConfig.class, ShopConfig.FILE_NAME, Logger.getAnonymousLogger())
                .orElseThrow();
        List<String> names = groups(bundled).stream()
                .map(JsonElement::getAsJsonObject)
                .flatMap(group -> {
                    String name = group.get("name").getAsString();
                    Stream<String> stations =
                            group.getAsJsonArray("stations").asList().stream().map(JsonElement::getAsString);
                    Stream<String> items = group.getAsJsonArray("items").asList().stream()
                            .map(offer -> offer.getAsJsonObject().get("item").getAsString());
                    return Stream.concat(
                            Stream.of(name), Stream.concat(stations, items).map(part -> name + ": " + part));
                })
                .toList();
        for (JsonElement entry : bundled.getAsJsonArray("news")) {
            String news = entry.getAsString();
            assertTrue(names.contains(news) || news.equals(ShopUpdate.SYMBOLS), news);
        }
    }
}
