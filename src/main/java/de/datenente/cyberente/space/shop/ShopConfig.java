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

import com.google.gson.JsonObject;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * {@code shop.json}: what the shop sells and buys. Written once from the bundled file; mistakes in it are skipped and
 * logged. A file from before the shop bought anything has no {@code purchases}: then those of the bundled one count. An
 * item that does not exist is no mistake here: its feature may be off or come with an update.
 */
final class ShopConfig {

    static final String FILE_NAME = "shop.json";

    private static final Predicate<String> ITEM =
            Pattern.compile("[a-z0-9_.:/-]{1,100}").asMatchPredicate();

    private static final Predicate<String> NAME = name -> !name.isBlank() && name.length() <= 100;

    private static final String NO_ITEM = "is no name of an item";
    private static final String NO_NAME = "is no name";

    /** A full inventory of things that stack to 64. */
    private static final int MAX_AMOUNT = ShopOffer.SLOTS * 64;

    private static final int MAX_PRICE = 1_000_000;

    private final TemplateFile file;

    ShopConfig(Logger logger) {
        this.file = new TemplateFile(ShopConfig.class, FILE_NAME, logger);
    }

    ShopCatalog load(Path dataDirectory) {
        return read(this.file.load(dataDirectory));
    }

    /** Without a file, for tests. */
    ShopCatalog read(JsonObject json) {
        return read(this.file.read(json));
    }

    private static ShopCatalog read(JsonPart json) {
        JsonPart purchases = json.part("purchases");
        return new ShopCatalog(
                json.list("groups", group -> group(group, group.text("icon", ITEM, NO_ITEM))),
                new ShopCatalog.Buyer(
                        purchases.text("name", NAME, NO_NAME),
                        purchases.number("dailyLimit", 1, MAX_PRICE),
                        purchases.list("groups", group -> group(group, "paper"))));
    }

    private static ShopGroup group(JsonPart group, String icon) {
        String name = group.text("name", NAME, NO_NAME);
        return new ShopGroup(name, icon, group.list("items", ShopConfig::offer), stations(group));
    }

    /** Everywhere, if the file says nothing. */
    private static Set<ShopStation> stations(JsonPart group) {
        if (!group.has("stations")) return ShopStation.ALL;
        return group
                .texts(
                        "stations",
                        id -> ShopStation.byId(id).isPresent(),
                        "is none of "
                                + ShopStation.ALL.stream()
                                        .map(ShopStation::id)
                                        .sorted()
                                        .toList())
                .stream()
                .map(id -> ShopStation.byId(id).orElseThrow())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static ShopOffer offer(JsonPart offer) {
        return new ShopOffer(
                offer.text("item", ITEM, NO_ITEM),
                offer.has("amount") ? offer.number("amount", 1, MAX_AMOUNT) : 1,
                offer.number("price", 1, MAX_PRICE),
                offer.has("without") ? offer.text("without", ITEM, NO_ITEM) : null);
    }
}
