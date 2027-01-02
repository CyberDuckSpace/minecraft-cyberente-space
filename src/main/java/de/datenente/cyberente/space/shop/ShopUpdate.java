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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Brings what is new in the bundled {@code shop.json} into an existing one. The list {@code news} of the bundled file names
 * it: a group by its name, a station or an item of a group as {@code group: name}. The own file remembers the list, so
 * everything comes once, and what an admin takes out afterwards stays away. A group that is not exactly as it was
 * bundled before belongs to the admin and is not touched.
 */
final class ShopUpdate {

    private static final String NEWS = "news";
    private static final String GROUPS = "groups";
    private static final String STATIONS = "stations";
    private static final String ITEMS = "items";
    private static final String ICON = "icon";

    /** In the news: once the bundled groups get their {@link GroupSymbol}, whatever else the admin has changed in them. */
    static final String SYMBOLS = "icons: symbols";

    /** The bundled one up to 2.0. */
    private static final JsonPrimitive OLD_LIMIT = new JsonPrimitive(500);

    private ShopUpdate() {}

    /** Whether something changed. */
    static boolean apply(JsonObject own, JsonObject bundled) {
        if (!(own.get(GROUPS) instanceof JsonArray groups)) return false;
        Set<String> news = texts(bundled.get(NEWS));
        news.removeAll(texts(own.get(NEWS)));
        if (news.isEmpty()) return false;
        if (!own.has(NEWS)) shareLimit(own, bundled);
        // First, or no group would be as it was bundled
        if (news.contains(SYMBOLS)) groups.forEach(ShopUpdate::giveSymbol);
        for (JsonElement group : bundled.getAsJsonArray(GROUPS)) bring(group.getAsJsonObject(), groups, news);
        own.add(NEWS, bundled.get(NEWS).deepCopy());
        return true;
    }

    /** The limit was a fixed number in files without news. One that the admin has chosen stays. */
    private static void shareLimit(JsonObject own, JsonObject bundled) {
        if (!(own.get(ShopConfig.PURCHASES) instanceof JsonObject purchases)
                || !OLD_LIMIT.equals(purchases.get(ShopConfig.FIXED_LIMIT))) return;
        purchases.remove(ShopConfig.FIXED_LIMIT);
        purchases.add(
                ShopConfig.LIMIT_PERCENT,
                bundled.getAsJsonObject(ShopConfig.PURCHASES).get(ShopConfig.LIMIT_PERCENT));
    }

    private static void giveSymbol(JsonElement group) {
        if (!(group instanceof JsonObject own)
                || !(own.get("name") instanceof JsonPrimitive name)
                || !(own.get(ICON) instanceof JsonPrimitive icon)) return;
        GroupSymbol.after(name.getAsString(), icon.getAsString())
                .ifPresent(symbol -> own.addProperty(ICON, symbol.id()));
    }

    private static Set<String> texts(JsonElement list) {
        Set<String> texts = new HashSet<>();
        if (list instanceof JsonArray array) {
            for (JsonElement element : array) if (element.isJsonPrimitive()) texts.add(element.getAsString());
        }
        return texts;
    }

    private static void bring(JsonObject group, JsonArray groups, Set<String> news) {
        JsonElement name = group.get("name");
        List<JsonElement> own = groups.asList();
        boolean isThere =
                own.stream().anyMatch(entry -> entry instanceof JsonObject other && name.equals(other.get("name")));
        if (isThere) {
            JsonObject before = before(group, name.getAsString(), news);
            own.replaceAll(entry -> entry.equals(before) ? group.deepCopy() : entry);
        } else if (news.contains(name.getAsString())) {
            groups.add(group.deepCopy());
        }
    }

    /** The bundled group without its news. */
    private static JsonObject before(JsonObject group, String name, Set<String> news) {
        JsonObject before = group.deepCopy();
        String prefix = name + ": ";
        if (before.get(STATIONS) instanceof JsonArray stations) {
            stations.asList().removeIf(station -> news.contains(prefix + station.getAsString()));
        }
        before.getAsJsonArray(ITEMS)
                .asList()
                .removeIf(offer -> news.contains(
                        prefix + offer.getAsJsonObject().get("item").getAsString()));
        return before;
    }
}
