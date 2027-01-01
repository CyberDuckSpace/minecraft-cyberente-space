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

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.space.bases.BaseDirectory;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import de.datenente.cyberente.utils.configuration.JsonPart;
import de.datenente.cyberente.utils.configuration.TemplateFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * {@code shop.json}: what the shop sells and buys. Written once from the bundled file, an older one gets
 * what is new ({@link ShopUpdate}); mistakes in it are skipped and logged. A file from before the shop bought anything has no {@code purchases}: then those of the bundled one count. An
 * item that does not exist is no mistake here: its feature may be off or come with an update.
 */
final class ShopConfig {

    static final String FILE_NAME = "shop.json";

    private static final Predicate<String> ITEM =
            Pattern.compile("[a-z0-9_.:/-]{1,100}").asMatchPredicate();

    private static final Predicate<String> NAME = name -> !name.isBlank() && name.length() <= 100;

    private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static final String NO_ITEM = "is no name of an item";
    private static final String NO_NAME = "is no name";

    /** A full inventory of things that stack to 64. */
    private static final int MAX_AMOUNT = ShopOffer.SLOTS * 64;

    private static final int MAX_PRICE = 1_000_000;
    private static final int MAX_PERCENT = 1000;

    static final String PURCHASES = "purchases";
    static final String FIXED_LIMIT = "dailyLimit";
    static final String LIMIT_PERCENT = "dailyLimitPercent";

    private final Logger logger;
    private final TemplateFile file;

    ShopConfig(Logger logger) {
        this.logger = logger;
        this.file = new TemplateFile(ShopConfig.class, FILE_NAME, logger);
    }

    ShopCatalog load(Path dataDirectory) {
        return read(this.file.load(dataDirectory, ShopUpdate::apply));
    }

    /**
     * Puts the bundled file in the place of the own one, for the prices of an update. The old one stays beside it with the
     * time in its name. Not on a thread of the server.
     *
     * @return the name of the old one, empty if there was none
     * @throws IOException if it failed; the own file is still there then
     */
    synchronized Optional<String> renew(Path dataDirectory, LocalDateTime now) throws IOException {
        JsonObject template = JsonFiles.resource(ShopConfig.class, FILE_NAME, this.logger)
                .orElseThrow(() -> new IOException(FILE_NAME + " is missing in the jar"));
        Path own = dataDirectory.resolve(FILE_NAME);
        Optional<String> kept = Optional.empty();
        if (Files.exists(own)) {
            String name = "shop-" + BACKUP_TIME.format(now) + ".json";
            Files.copy(own, dataDirectory.resolve(name));
            kept = Optional.of(name);
        }
        Files.createDirectories(dataDirectory);
        String text = new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .create()
                .toJson(template);
        JsonFiles.replace(own, text + "\n");
        return kept;
    }

    /** Without a file, for tests. */
    ShopCatalog read(JsonObject json) {
        return read(this.file.read(json));
    }

    private static ShopCatalog read(JsonPart json) {
        JsonPart purchases = json.part(PURCHASES);
        return new ShopCatalog(
                json.list("groups", group -> group(group, group.text("icon", ITEM, NO_ITEM))),
                new ShopCatalog.Buyer(
                        purchases.text("name", NAME, NO_NAME),
                        dailyLimit(purchases),
                        purchases.list("groups", group -> group(group, "paper"))));
    }

    /** A fixed number of the admin comes first. */
    private static DailyLimit dailyLimit(JsonPart purchases) {
        if (purchases.has(FIXED_LIMIT)) {
            try {
                return DailyLimit.fixed(purchases.number(FIXED_LIMIT, 1, MAX_PRICE));
            } catch (JsonParseException mistake) {
                // The bundled file has none to fall back to; the log says already what is wrong
            }
        }
        return DailyLimit.share(purchases.number(LIMIT_PERCENT, 1, MAX_PERCENT));
    }

    private static ShopGroup group(JsonPart group, String icon) {
        String name = group.text("name", NAME, NO_NAME);
        return new ShopGroup(name, icon, group.list("items", ShopConfig::offer), stations(group));
    }

    /** Everywhere, if the file says nothing. */
    private static Set<ShopStation> stations(JsonPart group) {
        if (!group.has("stations")) return ShopGroup.EVERYWHERE;
        return group
                .texts(
                        "stations",
                        name -> station(name).isPresent(),
                        "is none of "
                                + ShopStation.MAIN.stream()
                                        .map(ShopStation::word)
                                        .toList()
                                + " and no name of a side base")
                .stream()
                .map(name -> station(name).orElseThrow())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** A side base by its name or id. */
    private static Optional<ShopStation> station(String name) {
        return ShopStation.byId(BaseDirectory.idOf(name));
    }

    private static ShopOffer offer(JsonPart offer) {
        return new ShopOffer(
                offer.text("item", ITEM, NO_ITEM),
                offer.has("amount") ? offer.number("amount", 1, MAX_AMOUNT) : 1,
                offer.number("price", 1, MAX_PRICE),
                offer.has("without") ? offer.text("without", ITEM, NO_ITEM) : null);
    }
}
