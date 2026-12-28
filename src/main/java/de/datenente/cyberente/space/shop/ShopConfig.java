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

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/**
 * {@code shop.json}: what the shop sells. Written once from the bundled file; mistakes in it are skipped and logged. An
 * item that does not exist is no mistake here: its feature may be off or come with an update.
 */
final class ShopConfig {

    static final String FILE_NAME = "shop.json";

    private static final Pattern ITEM = Pattern.compile("[a-z0-9_.:/-]{1,100}");

    /** A full inventory of things that stack to 64. */
    private static final int MAX_AMOUNT = ShopOffer.SLOTS * 64;

    private static final int MAX_PRICE = 1_000_000;

    private final Logger logger;
    private final Function<String, Optional<Material>> icons;
    private final Gson gson = new Gson();

    /** @param icons finds an item of Minecraft by its name */
    ShopConfig(Logger logger, Function<String, Optional<Material>> icons) {
        this.logger = logger;
        this.icons = icons;
    }

    List<ShopGroup> load(Path dataDirectory) {
        JsonObject bundled = JsonFiles.resource(ShopConfig.class, FILE_NAME, this.logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            JsonFiles.write(file, bundled, this.logger);
            return read(bundled);
        }
        return read(JsonFiles.file(file, this.logger).orElse(bundled));
    }

    List<ShopGroup> read(JsonObject json) {
        List<ShopGroup> groups = new ArrayList<>();
        if (!(json.get("groups") instanceof JsonArray entries)) {
            this.logger.warning(FILE_NAME + " has no list \"groups\"");
            return groups;
        }
        for (JsonElement entry : entries) {
            try {
                groups.add(group(this.gson.fromJson(entry, Group.class)));
            } catch (JsonParseException | IllegalArgumentException ex) {
                skipped("a group", entry, ex);
            }
        }
        return List.copyOf(groups);
    }

    private ShopGroup group(@Nullable Group group) {
        check(group != null && group.name != null && !group.name.isBlank(), "\"name\" is missing");
        check(group.items != null, "\"items\" is missing");
        Material icon = Optional.ofNullable(group.icon)
                .flatMap(this.icons)
                .orElseThrow(() -> new IllegalArgumentException("there is no icon \"" + group.icon + "\""));
        List<ShopOffer> offers = new ArrayList<>();
        for (JsonElement entry : group.items) {
            try {
                offers.add(offer(this.gson.fromJson(entry, Offer.class)));
            } catch (JsonParseException | IllegalArgumentException ex) {
                skipped("an item", entry, ex);
            }
        }
        return new ShopGroup(group.name, icon, List.copyOf(offers));
    }

    private static ShopOffer offer(@Nullable Offer offer) {
        check(offer != null && offer.item != null && ITEM.matcher(offer.item).matches(), "\"item\" is no name");
        int amount = offer.amount == null ? 1 : offer.amount;
        check(amount >= 1 && amount <= MAX_AMOUNT, "\"amount\" is not between 1 and " + MAX_AMOUNT);
        check(
                offer.price != null && offer.price >= 1 && offer.price <= MAX_PRICE,
                "\"price\" is not between 1 and " + MAX_PRICE);
        return new ShopOffer(offer.item, amount, offer.price);
    }

    private void skipped(String what, JsonElement entry, RuntimeException problem) {
        this.logger.warning("Skipping " + what + " in " + FILE_NAME + ": " + problem.getMessage() + " in " + entry);
    }

    private static void check(boolean valid, String problem) {
        if (!valid) throw new IllegalArgumentException(problem);
    }

    // region File
    private static final class Group {
        @Nullable String name;

        @Nullable String icon;

        @Nullable JsonArray items;
    }

    private static final class Offer {
        @Nullable String item;

        // Missing = 1
        @Nullable Integer amount;

        @Nullable Integer price;
    }
    // endregion
}
