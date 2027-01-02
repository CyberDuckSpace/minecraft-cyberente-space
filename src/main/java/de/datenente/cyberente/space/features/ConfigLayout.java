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
package de.datenente.cyberente.space.features;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * The layout of {@code config.json} since version 4, with the names of today: where each {@link Feature} is and in which
 * order the file lists them. A few switches are on the top level, the others in sections by topic. A section with values of its own has the
 * switch {@value #ENABLED}.
 */
final class ConfigLayout {

    static final int VERSION = 5;

    static final String CONFIG_VERSION = "configVersion";
    static final String VEHICLES = "vehicles";
    static final String STORAGE = "storage";
    static final String ENABLED = "enabled";

    static final String OUTER_RING = "outerRing";

    static final String VACUUM = "vacuum";

    static final String DEFENSE = "defense";

    /** In {@value #VEHICLES}: when a vehicle is free for everybody. */
    static final String OWNER = "owner";

    static final String UNUSED_MINUTES = "unusedMinutes";
    static final String AWAY_MINUTES = "awayMinutes";
    static final int USUAL_OWNER_MINUTES = 30;

    /** The section of the switches on the top level. */
    private static final String TOP = "";

    private static final Map<Feature, Place> PLACES = new Places()
            .section(TOP)
            .add(Feature.MISSIONS, "missions")
            .add(Feature.RECIPES, "recipes")
            .add(Feature.SNACKS, "snacks")
            .add(Feature.SCOREBOARD, "scoreboard")
            .add(Feature.FLOATING_TEXT, "floatingText")
            .section("worlds")
            .add(Feature.SPACE_STATION, "spaceStation")
            .add(Feature.SPACE_STATION_HOME, "spaceStationHome")
            .add(Feature.TUTORIAL, "tutorial")
            .add(Feature.MOON, "moon")
            .add(Feature.MARS, "mars")
            .add(Feature.EARTH, "earth")
            .add(Feature.NETHER, "nether")
            .add(Feature.END, "end")
            .add(Feature.VERDANIA, "verdania")
            .add(Feature.LUCKY_ISLANDS, "luckyIslands")
            .add(Feature.ROUNDS, "rounds")
            .add(Feature.WORLD_WARPS, "warps")
            .add(Feature.WORLDS, "command")
            .section("stations")
            .add(Feature.STATION, "moon")
            .add(Feature.STATION_SHOPS, "shops")
            .add(Feature.STATION_CHEST, "chest")
            .add(Feature.TRASH_CANS, "trashCans")
            .add(Feature.BASES, "bases")
            .add(Feature.DUCK_TOWN, "duckTown")
            .add(Feature.SAFE_ZONES, "safeZones")
            .add(Feature.GUARDS, "guards")
            .add(Feature.ZONE_BORDER, "zoneBorder")
            .add(Feature.AIR_GENERATOR, "airGenerator")
            .section(OUTER_RING)
            .add(Feature.OUTER_RING, ENABLED)
            .section(VACUUM)
            .add(Feature.VACUUM, ENABLED)
            .section(DEFENSE)
            .add(Feature.DEFENSE, ENABLED)
            .section("life")
            .add(Feature.COWS, "cows")
            .add(Feature.MOON_MONSTERS, "moonMonsters")
            .add(Feature.MARS_MONSTERS, "marsMonsters")
            .add(Feature.MARS_ANIMALS, "marsAnimals")
            .add(Feature.VERDANIA_ANIMALS, "verdaniaAnimals")
            .add(Feature.METEOROIDS, "meteoroids")
            .add(Feature.METEOR_SHOWERS, "meteorShowers")
            .add(Feature.CHICKEN, "chicken")
            .add(Feature.CHICKEN_REWARD, "chickenReward")
            .section(VEHICLES)
            .add(Feature.VEHICLE, ENABLED)
            .add(Feature.CARS, "cars")
            .add(Feature.ARMORED_CAR, "armoredCar")
            .add(Feature.BEDROCK_CARS, "bedrockCars")
            .add(Feature.BOATS, "boats")
            .add(Feature.UFO, "ufo")
            .add(Feature.SHIPS, "ships")
            .add(Feature.PLANES, "planes")
            .add(Feature.ROCKETS, "rockets")
            .add(Feature.TRACTOR_BEAM, "tractorBeam")
            .add(Feature.RACES, "races")
            .section("gear")
            .add(Feature.SUIT, "suit")
            .add(Feature.SUIT_MODULES, "suitModules")
            .add(Feature.COMBAT_SUIT, "combatSuit")
            .add(Feature.UPGRADES, "upgrades")
            .add(Feature.BATTERY, "battery")
            .add(Feature.GUNS, "guns")
            .add(Feature.LASERS, "lasers")
            .add(Feature.GRAVITY_LASER, "gravityLaser")
            .add(Feature.COMBAT_GEAR, "combatGear")
            .add(Feature.MINING_TOOLS, "miningTools")
            .add(Feature.OWN_GEAR, "ownGear")
            .section("trade")
            .add(Feature.SHOP, "shop")
            .add(Feature.SELLING, "selling")
            .add(Feature.AUCTION, "auction")
            .add(Feature.PICKUP_ORDERS, "pickupOrders")
            .add(Feature.CARGO_BOXES, "cargoBoxes")
            .section("flags")
            .add(Feature.FLAGS, ENABLED)
            .add(Feature.FLAG_WIND, "wind")
            .add(Feature.FLAG_SHOP, "shop")
            .section(STORAGE)
            .add(Feature.STORAGE, ENABLED)
            .section("creative")
            .add(Feature.FREE_COINS, "coins")
            .add(Feature.FREE_ITEMS, "items")
            .add(Feature.FREE_MISSIONS, "missions")
            .places;

    /**
     * A number in the section of a switch.
     *
     * @param usual is written if there is none
     */
    enum Value {
        RING_WIDTH(OUTER_RING, "width", 15, 1, 60),
        LASERS_PER_PLAYER(DEFENSE, "perPlayer", 3, 0, 50),
        AIR_SECONDS(VACUUM, "airSeconds", 30, 5, 600),
        GRACE_SECONDS(VACUUM, "graceSeconds", 60, 20, 600);

        private final String section;
        private final String key;
        private final int usual;
        private final int least;
        private final int most;

        Value(String section, String key, int usual, int least, int most) {
            this.section = section;
            this.key = key;
            this.usual = usual;
            this.least = least;
            this.most = most;
        }

        String section() {
            return this.section;
        }

        String key() {
            return this.key;
        }

        int usual() {
            return this.usual;
        }

        int least() {
            return this.least;
        }

        int most() {
            return this.most;
        }

        String path() {
            return this.section + "." + this.key;
        }
    }

    private ConfigLayout() {}

    /**
     * Where a switch is.
     *
     * @param section empty on the top level
     */
    record Place(String section, String key) {

        boolean onTop() {
            return this.section.equals(TOP);
        }

        /** For logs and docs, for example {@code vehicles.armoredCar}. */
        String path() {
            return onTop() ? this.key : this.section + "." + this.key;
        }
    }

    static Place place(Feature feature) {
        return Objects.requireNonNull(PLACES.get(feature), feature::id);
    }

    /** All places in the order of the file. */
    static Map<Feature, Place> places() {
        return Collections.unmodifiableMap(PLACES);
    }

    static int version(JsonObject config) {
        return config.get(CONFIG_VERSION) instanceof JsonPrimitive version && version.isNumber()
                ? version.getAsNumber().intValue()
                : 0;
    }

    /** Whether a switch is on; also {@code "true"}, as Gson read it up to layout 3. */
    static boolean isTrue(@Nullable JsonElement value) {
        if (!(value instanceof JsonPrimitive primitive)) return false;
        return primitive.isBoolean() ? primitive.getAsBoolean() : Boolean.parseBoolean(primitive.getAsString());
    }

    /**
     * The file in the order of this layout, with every switch (off if missing) and the times of the owners. What this
     * version does not know stays.
     *
     * @param problems gets a message for each part that had to be replaced
     */
    static JsonObject complete(JsonObject written, Consumer<String> problems) {
        JsonObject result = new JsonObject();
        result.addProperty(CONFIG_VERSION, Math.max(VERSION, version(written)));
        sections().forEach((section, features) -> {
            JsonObject source = section.equals(TOP) ? written : object(written, section, section, problems);
            JsonObject target = section.equals(TOP) ? result : new JsonObject();
            for (Feature feature : features) {
                String key = place(feature).key();
                JsonElement value = source.get(key);
                target.add(key, value == null || value.isJsonNull() ? new JsonPrimitive(false) : value);
            }
            if (section.equals(TOP)) return;
            source.entrySet().forEach(entry -> addIfMissing(target, entry.getKey(), entry.getValue()));
            result.add(section, target);
        });
        completeOwner(result.getAsJsonObject(VEHICLES), problems);
        for (Value value : Value.values()) {
            JsonObject section = result.getAsJsonObject(value.section());
            JsonElement number = section.get(value.key());
            if (number == null || number.isJsonNull()) section.addProperty(value.key(), value.usual());
        }
        written.entrySet().forEach(entry -> addIfMissing(result, entry.getKey(), entry.getValue()));
        return result;
    }

    private static void completeOwner(JsonObject vehicles, Consumer<String> problems) {
        JsonObject owner = object(vehicles, OWNER, VEHICLES + "." + OWNER, problems);
        for (String key : List.of(UNUSED_MINUTES, AWAY_MINUTES)) {
            JsonElement minutes = owner.get(key);
            if (minutes == null || minutes.isJsonNull()) owner.addProperty(key, USUAL_OWNER_MINUTES);
        }
        vehicles.add(OWNER, owner);
    }

    /** The object under {@code key}; a new one if it is missing or something else (reported). */
    static JsonObject object(JsonObject parent, String key, String path, Consumer<String> problems) {
        JsonElement element = parent.get(key);
        if (element instanceof JsonObject object) return object;
        if (element != null && !element.isJsonNull()) problems.accept(path + " is not a section, it is replaced");
        return new JsonObject();
    }

    private static void addIfMissing(JsonObject target, String key, JsonElement value) {
        if (!target.has(key)) target.add(key, value);
    }

    /** The features of each section, in the order of the file; the top level first. */
    private static Map<String, List<Feature>> sections() {
        Map<String, List<Feature>> sections = new LinkedHashMap<>();
        PLACES.forEach((feature, place) -> sections.computeIfAbsent(place.section(), unused -> new ArrayList<>())
                .add(feature));
        return sections;
    }

    /** Collects the places, a section at a time. */
    private static final class Places {

        private final Map<Feature, Place> places = new LinkedHashMap<>();
        private String section = TOP;

        Places section(String name) {
            this.section = name;
            return this;
        }

        Places add(Feature feature, String key) {
            if (this.places.put(feature, new Place(this.section, key)) != null) {
                throw new IllegalStateException(feature.id() + " has two places");
            }
            return this;
        }
    }
}
