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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GroupSymbolTest {

    private static JsonObject bundled() throws IOException {
        try (InputStreamReader file = new InputStreamReader(
                Objects.requireNonNull(ShopConfig.class.getResourceAsStream("/storage/" + ShopConfig.FILE_NAME)),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(file).getAsJsonObject();
        }
    }

    private static Stream<JsonObject> groups(JsonObject shop) {
        return shop.getAsJsonArray("groups").asList().stream().map(JsonElement::getAsJsonObject);
    }

    @Test
    void everyBundledGroupHasASymbolOfItsOwn() throws IOException {
        Set<Optional<GroupSymbol>> symbols = groups(bundled())
                .map(group -> GroupSymbol.of(group.get("icon").getAsString()))
                .collect(Collectors.toSet());
        assertEquals(GroupSymbol.values().length, symbols.size());
        assertTrue(symbols.stream().allMatch(Optional::isPresent));
    }

    /** Else one would think one buys just that. */
    @Test
    void withoutThePackItIsNothingForSaleEither() throws IOException {
        Set<String> goods = new HashSet<>();
        groups(bundled())
                .flatMap(group -> group.getAsJsonArray("items").asList().stream())
                .forEach(offer -> goods.add(offer.getAsJsonObject().get("item").getAsString()));
        for (GroupSymbol symbol : GroupSymbol.values()) {
            assertTrue(!goods.contains(symbol.picture().otherwise().name().toLowerCase(Locale.ROOT)), symbol.name());
        }
    }

    @Test
    void oldFilesGetThemOnce() throws IOException {
        JsonObject own = JsonParser.parseString("""
                {"news": [], "groups": [{"name": "Werkzeug", "icon": "iron_pickaxe", "items": []},
                {"name": "Raumanzug", "icon": "stone", "items": []}, {"name": "Meins", "icon": "bread", "items": []}]}""").getAsJsonObject();
        assertTrue(ShopUpdate.apply(own, bundled()));
        assertEquals("symbol:tools", icon(own, 0));
        assertEquals("stone", icon(own, 1), "the admin has chosen it");
        assertEquals("bread", icon(own, 2));
        own.getAsJsonArray("groups").get(0).getAsJsonObject().addProperty("icon", "iron_pickaxe");
        assertTrue(!ShopUpdate.apply(own, bundled()));
        assertEquals("iron_pickaxe", icon(own, 0), "chosen later");
    }

    private static String icon(JsonObject shop, int index) {
        JsonArray groups = shop.getAsJsonArray("groups");
        return groups.get(index).getAsJsonObject().get("icon").getAsString();
    }
}
