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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShopConfigTest {

    private static final ShopStation MOON = new ShopStation("moon");
    private static final ShopStation END = new ShopStation("end");

    @TempDir
    Path folder;

    private final List<String> warnings = new ArrayList<>();
    private ShopConfig config;

    @BeforeEach
    void setUp() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord log) {
                ShopConfigTest.this.warnings.add(log.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        this.config = new ShopConfig(logger);
    }

    private List<ShopGroup> read(String json) {
        return this.config.read(JsonParser.parseString(json).getAsJsonObject()).groups();
    }

    private static List<ShopOffer> offers(List<ShopGroup> groups) {
        return groups.stream().flatMap(group -> group.offers().stream()).toList();
    }

    @Test
    void theBundledShopHasNoMistakesAndSellsTheShips() {
        ShopCatalog catalog = this.config.load(this.folder);
        List<ShopGroup> groups = catalog.groups();
        assertEquals(List.of(), this.warnings);
        assertEquals(
                List.of(
                        "Grundausstattung",
                        "Raumanzug",
                        "Autos und Boote",
                        "Frachtboxen",
                        "Raumschiffe und Raumauto",
                        "Flugzeuge",
                        "Werkzeug",
                        "Mining",
                        "Kampf",
                        "Strom",
                        "Entenmarkt"),
                groups.stream().map(ShopGroup::name).toList());
        Map<String, Integer> prices = offers(groups).stream()
                .collect(Collectors.toMap(ShopOffer::item, ShopOffer::price, ShopConfigTest::samePrice));
        assertTrue(prices.get("ufo") < prices.get("ship_scout"));
        for (ShopGroup group : groups) {
            boolean hasShip = group.offers().stream()
                    .map(ShopOffer::item)
                    .anyMatch(item -> item.equals("ufo") || item.startsWith("ship_") && !item.equals("ship_rocket"));
            if (hasShip) assertEquals(Set.of(MOON), group.stations(), group.name());
            boolean hasPlane =
                    group.offers().stream().anyMatch(offer -> offer.item().startsWith("plane_"));
            if (hasPlane) assertEquals(Set.of(MOON, END), group.stations(), group.name());
        }
        assertTrue(prices.get("vehicle:armored") > prices.get("ufo")
                && prices.get("vehicle:armored") < prices.get("ship_fighter"));
        // Every other car and boat, and each cheaper than the cheapest ship
        for (String model : CarModels.bundled(Logger.getAnonymousLogger()).ids()) {
            if (model.equals("armored")) continue;
            assertTrue(prices.getOrDefault("vehicle:" + model, Integer.MAX_VALUE) < prices.get("ufo"), model);
        }
        List<String> items = offers(groups).stream().map(ShopOffer::item).toList();
        for (ShopGroup group : groups) {
            List<String> own = group.offers().stream().map(ShopOffer::item).toList();
            assertEquals(own.size(), own.stream().distinct().count(), "sold twice in " + group.name());
        }
        // Missions pay for these: whoever could buy them would make money with it
        assertFalse(items.contains("moon_crystal")
                || items.contains("mars_ore")
                || items.contains("glow_resin")
                || items.contains("probe_data"));
    }

    @Test
    void miningToolsAreSoldOnEarth() {
        ShopGroup mining = this.config.load(this.folder).groups().stream()
                .filter(group -> group.name().equals("Mining"))
                .findFirst()
                .orElseThrow();
        assertEquals(Set.of(new ShopStation("earth")), mining.stations());
        assertEquals(
                List.of(new ShopOffer("mining_drill", 1, 300), new ShopOffer("mining_laser", 1, 2500)),
                mining.offers());
    }

    /** Something may be in the shops of two stations. */
    private static int samePrice(int first, int second) {
        assertEquals(first, second);
        return first;
    }

    /** With the switch off there is still something to fight with, and never both. */
    @Test
    void everythingForFightsHasSomethingNormalInstead() {
        Map<String, String> replaced = offers(this.config.load(this.folder).groups()).stream()
                .filter(offer -> offer.without() != null)
                .collect(Collectors.toMap(ShopOffer::item, ShopOffer::without));
        assertEquals(
                Map.of(
                        "iron_sword", "energy_blade",
                        "shield", "energy_shield",
                        "bow", "laser_gun",
                        "arrow", "laser_gun",
                        "golden_apple", "med_kit",
                        "cooked_beef", "space_ration"),
                replaced);
    }

    @Test
    void theBundledBuyerHasANameAndALimit() {
        ShopCatalog.Buyer buyer = this.config.load(this.folder).buyer();
        assertEquals("Vega", buyer.name());
        assertEquals(DailyLimit.share(30), buyer.dailyLimit());
    }

    private DailyLimit limit(String purchases) throws IOException {
        Files.writeString(
                this.folder.resolve(ShopConfig.FILE_NAME), "{\"groups\": [], \"purchases\": {" + purchases + "}}");
        return this.config.load(this.folder).buyer().dailyLimit();
    }

    /** Only the number from before is replaced, and only once. */
    @Test
    void theOldLimitBecomesAShare() throws IOException {
        assertEquals(DailyLimit.share(30), limit("\"dailyLimit\": 500"));
        String written = Files.readString(this.folder.resolve(ShopConfig.FILE_NAME));
        assertTrue(written.contains("dailyLimitPercent") && !written.contains("\"dailyLimit\""), written);
        assertEquals(DailyLimit.fixed(800), limit("\"dailyLimit\": 800"));
        assertEquals(DailyLimit.share(50), limit("\"dailyLimitPercent\": 50"));

        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        Files.writeString(file, written.replace("\"dailyLimitPercent\": 30", "\"dailyLimit\": 500"));
        assertEquals(
                DailyLimit.fixed(500), this.config.load(this.folder).buyer().dailyLimit(), "wanted by the admin");
        assertEquals(List.of(), this.warnings);
        assertEquals(DailyLimit.share(30), limit("\"dailyLimit\": -1"));
        assertEquals(1, this.warnings.size());
    }

    @Test
    void theLimitFollowsTheDearestThing() {
        assertEquals(3000, DailyLimit.share(30).of(10_000));
        assertEquals(1200, DailyLimit.share(30).of(4000));
        assertEquals(1, DailyLimit.share(30).of(1));
        assertEquals(500, DailyLimit.share(30).of(0), "nothing is for sale");
        assertEquals(800, DailyLimit.fixed(800).of(10_000));
    }

    /** For the prices of an update: nothing of the own file is lost. */
    @Test
    void renewingKeepsTheOldFile() throws IOException {
        LocalDateTime now = LocalDateTime.of(2026, 12, 29, 14, 3, 5);
        assertEquals(Optional.empty(), this.config.renew(this.folder, now), "there was none");
        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        String own = "{\"groups\": [";
        Files.writeString(file, own);
        assertEquals(Optional.of("shop-2026-12-29_14-03-05.json"), this.config.renew(this.folder, now));
        assertEquals(own, Files.readString(this.folder.resolve("shop-2026-12-29_14-03-05.json")));
        assertEquals(11, this.config.load(this.folder).groups().size());
        assertEquals(List.of(), this.warnings);
        String renewed = Files.readString(file);
        assertThrows(IOException.class, () -> this.config.renew(this.folder, now), "would lose the copy");
        assertEquals(renewed, Files.readString(file));
    }

    @Test
    void stationsDecideWhereAGroupIs() {
        List<ShopGroup> groups = read("""
                {"groups": [
                  {"name": "A", "icon": "stone", "items": []},
                  {"name": "B", "icon": "stone", "items": [], "stations": ["moon", "mars"]},
                  {"name": "C", "icon": "stone", "items": [], "stations": ["moon", "venus"]},
                  {"name": "D", "icon": "stone", "items": [], "stations": ["Aurora", "tycho_2", "other"]}
                ]}""");
        assertEquals(ShopGroup.EVERYWHERE, groups.get(0).stations());
        assertEquals(Set.of(MOON, new ShopStation("mars")), groups.get(1).stations());
        assertEquals(Set.of(MOON), groups.get(2).stations());
        assertEquals(
                Set.of(new ShopStation("aurora"), new ShopStation("tycho_2"), ShopStation.OTHER),
                groups.get(3).stations());
        assertEquals(1, this.warnings.size(), this.warnings.toString());
    }

    @Test
    void theFileIsWrittenOnceAndThenDecides() throws IOException {
        this.config.load(this.folder);
        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        assertTrue(Files.readString(file).contains("ship_scout"));
        String own =
                "{\"groups\": [{\"name\": \"Obst\", \"icon\": \"apple\", \"items\": [{\"item\": \"apple\", \"price\": 2}]}]}";
        Files.writeString(file, own);
        List<ShopGroup> groups = this.config.load(this.folder).groups();
        assertEquals(
                new ShopGroup("Obst", "apple", List.of(new ShopOffer("apple", 1, 2)), ShopGroup.EVERYWHERE),
                groups.getFirst());
        assertEquals(
                List.of("Obst", "Mining", "Strom", "Entenmarkt"),
                groups.stream().map(ShopGroup::name).toList(),
                "only what is new");
        assertEquals(5, this.config.load(this.folder).buyer().groups().size(), "from before the shop bought anything");
        assertEquals(List.of(), this.warnings);
        assertEquals(
                JsonParser.parseString(own)
                        .getAsJsonObject()
                        .getAsJsonArray("groups")
                        .get(0),
                JsonParser.parseString(Files.readString(file))
                        .getAsJsonObject()
                        .getAsJsonArray("groups")
                        .get(0));
    }

    /** With a broken file the shop sells what is bundled, the file stays as it is. */
    @Test
    void aBrokenFileIsNotOverwritten() throws IOException {
        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        Files.writeString(file, "{\"groups\": [");
        assertEquals(11, this.config.load(this.folder).groups().size());
        assertEquals("{\"groups\": [", Files.readString(file));
        assertEquals(1, this.warnings.size());
    }

    @Test
    void brokenItemsAreSkippedAndTheOthersStay() {
        List<ShopGroup> groups = read("""
                {"groups": [{"name": "Test", "icon": "stone", "items": [
                  {"item": "bread", "amount": 16, "price": 8},
                  {"item": "bread", "amount": 0, "price": 8},
                  {"item": "bread", "amount": 2305, "price": 8},
                  {"item": "bread", "price": 0},
                  {"item": "bread", "price": -5},
                  {"item": "bread", "price": 1000001},
                  {"item": "bread", "price": "viel"},
                  {"item": "bread"},
                  {"price": 8},
                  {"item": "Brot!", "price": 8},
                  "bread",
                  null,
                  {"item": "future_ship", "price": 9}
                ]}]}""");
        assertEquals(List.of(new ShopOffer("bread", 16, 8), new ShopOffer("future_ship", 1, 9)), offers(groups));
        assertEquals(11, this.warnings.size(), this.warnings.toString());
    }

    @Test
    void brokenGroupsAreSkipped() {
        List<ShopGroup> groups = read("""
                {"groups": [
                  {"icon": "stone", "items": []},
                  {"name": " ", "icon": "stone", "items": []},
                  {"name": "A", "icon": "No Name", "items": []},
                  {"name": "B", "items": []},
                  {"name": "C", "icon": "stone"},
                  7,
                  {"name": "D", "icon": "minecraft:stone", "items": []}
                ]}""");
        assertEquals(List.of(new ShopGroup("D", "minecraft:stone", List.of(), ShopGroup.EVERYWHERE)), groups);
        assertEquals(6, this.warnings.size(), this.warnings.toString());
    }
}
