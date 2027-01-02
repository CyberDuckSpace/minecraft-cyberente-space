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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SpaceConfigUpgradeTest {

    /** The file of the live server on 2026-12-30, layout 3. */
    static final String LIVE = """
            {"configVersion": 3, "vehicleOwner": {"unusedMinutes": 30, "awayMinutes": 30}, "features": {"vehicle": true,
            "cars": true, "armored_car": false, "bedrock_cars": false, "boats": true, "races": false, "ufo": false,
            "ships": false, "planes": false, "tractor_beam": false, "rockets": false, "moon": false, "station": false,
            "zone_border": false, "air_generator": false, "bases": false, "safe_zones": false, "guards": false,
            "cows": false, "meteoroids": false, "meteor_showers": false, "moon_monsters": false, "lasers": false,
            "missions": false, "gravity_laser": false, "guns": false, "combat_gear": false, "mining_tools": false,
            "mars": false, "mars_monsters": false, "mars_animals": false, "earth": false, "nether": false, "end": false,
            "verdania": false, "verdania_animals": false, "lobby": true, "lobby_home": false, "suit": false,
            "suit_modules": false, "combat_suit": false, "upgrades": false, "chicken": true, "chicken_reward": true,
            "recipes": false, "flags": true, "flag_wind": false, "flag_shop": false, "worlds": false,
            "scoreboard": false, "shop": false, "selling": false, "station_shops": false, "own_gear": false,
            "storage": false, "station_chest": false, "auction": false, "pickup_orders": false, "cargo_boxes": false,
            "world_warps": false, "station_building": true}, "storage": {"maxPages": 2, "own": {"rowPrices": [50, 100,
            150], "pagePrices": [100, 200, 400, 800, 1600]}, "station": {"rowPrices": [250, 500, 750],
            "pagePrices": [1500]}}}""";

    /** They are on, as the sidebar had them all. */
    private static final List<String> SIDEBAR = List.of("server", "world", "money", "mission", "names");

    /** Old name to new place, written down by hand so a mistake in {@link ConfigLayout} shows. */
    static final Map<String, String> MOVES = moves();

    /** Switches that came after the live file: they are off. */
    private static final Set<String> YOUNGER = Set.of(
            "duck_town",
            "battery",
            "lucky_islands",
            "rounds",
            "snacks",
            "free_coins",
            "free_items",
            "free_missions",
            "trash_cans",
            "floating_text",
            "tutorial");

    private static Map<String, String> moves() {
        Map<String, String> moves = new LinkedHashMap<>();
        for (String top : List.of("missions", "recipes", "snacks", "scoreboard")) moves.put(top, top);
        for (String line : SIDEBAR) moves.put("sidebar_" + line, "sidebar." + line);
        moves.put("lobby", "worlds.spaceStation");
        moves.put("lobby_home", "worlds.spaceStationHome");
        moves.put("tutorial", "worlds.tutorial");
        moves.put("moon", "worlds.moon");
        moves.put("mars", "worlds.mars");
        moves.put("earth", "worlds.earth");
        moves.put("nether", "worlds.nether");
        moves.put("end", "worlds.end");
        moves.put("verdania", "worlds.verdania");
        moves.put("lucky_islands", "worlds.luckyIslands");
        moves.put("rounds", "worlds.rounds");
        moves.put("world_warps", "worlds.warps");
        moves.put("worlds", "worlds.command");
        moves.put("station", "stations.moon");
        moves.put("station_shops", "stations.shops");
        moves.put("station_chest", "stations.chest");
        moves.put("floating_text", "floatingText");
        moves.put("trash_cans", "stations.trashCans");
        moves.put("bases", "stations.bases");
        moves.put("duck_town", "stations.duckTown");
        moves.put("safe_zones", "stations.safeZones");
        moves.put("guards", "stations.guards");
        moves.put("zone_border", "stations.zoneBorder");
        moves.put("air_generator", "stations.airGenerator");
        moves.put("cows", "life.cows");
        moves.put("moon_monsters", "life.moonMonsters");
        moves.put("mars_monsters", "life.marsMonsters");
        moves.put("mars_animals", "life.marsAnimals");
        moves.put("verdania_animals", "life.verdaniaAnimals");
        moves.put("meteoroids", "life.meteoroids");
        moves.put("meteor_showers", "life.meteorShowers");
        moves.put("chicken", "life.chicken");
        moves.put("chicken_reward", "life.chickenReward");
        moves.put("vehicle", "vehicles.enabled");
        moves.put("cars", "vehicles.cars");
        moves.put("armored_car", "vehicles.armoredCar");
        moves.put("bedrock_cars", "vehicles.bedrockCars");
        moves.put("boats", "vehicles.boats");
        moves.put("ufo", "vehicles.ufo");
        moves.put("ships", "vehicles.ships");
        moves.put("planes", "vehicles.planes");
        moves.put("rockets", "vehicles.rockets");
        moves.put("tractor_beam", "vehicles.tractorBeam");
        moves.put("races", "vehicles.races");
        moves.put("suit", "gear.suit");
        moves.put("suit_modules", "gear.suitModules");
        moves.put("combat_suit", "gear.combatSuit");
        moves.put("upgrades", "gear.upgrades");
        moves.put("battery", "gear.battery");
        moves.put("guns", "gear.guns");
        moves.put("lasers", "gear.lasers");
        moves.put("gravity_laser", "gear.gravityLaser");
        moves.put("combat_gear", "gear.combatGear");
        moves.put("mining_tools", "gear.miningTools");
        moves.put("own_gear", "gear.ownGear");
        moves.put("shop", "trade.shop");
        moves.put("selling", "trade.selling");
        moves.put("auction", "trade.auction");
        moves.put("pickup_orders", "trade.pickupOrders");
        moves.put("cargo_boxes", "trade.cargoBoxes");
        moves.put("flags", "flags.enabled");
        moves.put("flag_wind", "flags.wind");
        moves.put("flag_shop", "flags.shop");
        moves.put("storage", "storage.enabled");
        moves.put("free_coins", "creative.coins");
        moves.put("free_items", "creative.items");
        moves.put("free_missions", "creative.missions");
        return moves;
    }

    private final List<String> problems = new ArrayList<>();

    private JsonObject upgrade(String old) {
        return SpaceConfigUpgrade.upgrade(JsonParser.parseString(old).getAsJsonObject(), this.problems::add);
    }

    static JsonElement at(JsonObject config, String path) {
        JsonElement element = config;
        for (String key : path.split("\\.")) element = element.getAsJsonObject().get(key);
        return element;
    }

    @Test
    void theHandWrittenListHasEveryFeature() {
        assertEquals(Feature.values().length, MOVES.size());
        for (Feature feature : Feature.values()) {
            assertEquals(
                    MOVES.get(SpaceConfigUpgrade.oldName(feature)),
                    ConfigLayout.place(feature).path(),
                    feature.id());
        }
    }

    @Test
    void theLiveFileKeepsEveryValue() {
        JsonObject old = JsonParser.parseString(LIVE).getAsJsonObject();
        JsonObject features = old.getAsJsonObject("features");
        JsonObject upgraded = upgrade(LIVE);

        assertEquals(5, upgraded.get("configVersion").getAsInt());
        MOVES.forEach((name, path) -> {
            JsonElement expected = YOUNGER.contains(name) ? new JsonPrimitive(false) : features.get(name);
            if (name.startsWith("sidebar_")) expected = new JsonPrimitive(true);
            assertEquals(expected, at(upgraded, path), name + " -> " + path);
        });
        assertEquals(old.get("vehicleOwner"), at(upgraded, "vehicles.owner"));
        JsonObject storage = old.getAsJsonObject("storage").deepCopy();
        storage.add("enabled", features.get("storage"));
        assertEquals(storage, upgraded.get("storage"));
        assertEquals(
                List.of(
                        "configVersion",
                        "missions",
                        "recipes",
                        "snacks",
                        "scoreboard",
                        "floatingText",
                        "sidebar",
                        "worlds",
                        "stations",
                        "life",
                        "vehicles",
                        "gear",
                        "trade",
                        "flags",
                        "storage",
                        "creative"),
                List.copyOf(upgraded.keySet()));
        assertEquals(
                "enabled",
                upgraded.getAsJsonObject("storage").keySet().iterator().next());
        assertEquals(
                "owner",
                List.copyOf(upgraded.getAsJsonObject("vehicles").keySet()).getLast());
    }

    @Test
    void layoutFourKeepsTheSwitchesOfTheLobbyUnderTheirNewNames() {
        JsonObject upgraded = upgrade("""
                {"configVersion": 4, "worlds": {"lobby": true, "lobbyHome": true, "mine": 7}, "trade": {"shop": true}}""");

        assertEquals(5, upgraded.get("configVersion").getAsInt());
        JsonObject worlds = upgraded.getAsJsonObject("worlds");
        assertTrue(worlds.get("spaceStation").getAsBoolean());
        assertTrue(worlds.get("spaceStationHome").getAsBoolean());
        assertFalse(worlds.has("lobby") || worlds.has("lobbyHome"), worlds.toString());
        assertEquals(7, worlds.get("mine").getAsInt(), "what somebody has added stays");
        assertTrue(at(upgraded, "trade.shop").getAsBoolean());
    }

    @Test
    void theNameOfTodayWinsOverTheOldOne() {
        JsonObject upgraded = upgrade("{\"configVersion\": 4, \"worlds\": {\"lobby\": true, \"spaceStation\": false}}");
        assertFalse(at(upgraded, "worlds.spaceStation").getAsBoolean());
    }

    /** It was removed with 39f25ce: the zones are always protected. */
    @Test
    void theRemovedSwitchForBuildingInStationsIsLeftOut() {
        JsonObject upgraded = upgrade(LIVE);
        assertFalse(upgraded.toString().contains("building"), upgraded.toString());
        assertEquals(List.of("features.station_building is unknown and left out"), this.problems);
    }

    @Test
    void whatIsNotASwitchStays() {
        JsonObject upgraded = upgrade("{\"configVersion\": 3, \"features\": {}, \"later\": {\"a\": 1}}");
        assertEquals(1, at(upgraded, "later.a").getAsInt());
        assertFalse(at(upgraded, "missions").getAsBoolean(), "missing switches are off since layout 3");
        assertEquals(30, at(upgraded, "vehicles.owner.awayMinutes").getAsInt());
    }

    @Test
    void anUpgradedFileIsComplete() {
        JsonObject upgraded = upgrade(LIVE);
        assertEquals(upgraded, ConfigLayout.complete(upgraded.deepCopy(), this.problems::add));
        assertNotNull(at(upgraded, "stations.moon"));
        assertEquals(List.of("features.station_building is unknown and left out"), this.problems);
    }
}
