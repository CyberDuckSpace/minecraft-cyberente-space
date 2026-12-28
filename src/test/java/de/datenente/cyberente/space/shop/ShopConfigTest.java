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

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShopConfigTest {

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
        this.config = new ShopConfig(logger, name -> Optional.ofNullable(Material.matchMaterial(name)));
    }

    private List<ShopGroup> read(String json) {
        return this.config.read(JsonParser.parseString(json).getAsJsonObject());
    }

    private static List<ShopOffer> offers(List<ShopGroup> groups) {
        return groups.stream().flatMap(group -> group.offers().stream()).toList();
    }

    @Test
    void theBundledShopHasNoMistakesAndSellsTheShips() {
        List<ShopGroup> groups = this.config.load(this.folder);
        assertEquals(List.of(), this.warnings);
        assertEquals(
                List.of("Raumschiffe", "Missionen", "Kampf", "Raumanzug"),
                groups.stream().map(ShopGroup::name).toList());
        Map<String, Integer> ships =
                groups.getFirst().offers().stream().collect(Collectors.toMap(ShopOffer::item, ShopOffer::price));
        assertEquals(
                Map.of("ufo", 300, "ship_scout", 400, "ship_rescue", 500, "ship_freighter", 600, "ship_fighter", 800),
                ships);
        List<String> items = offers(groups).stream().map(ShopOffer::item).toList();
        assertEquals(items.size(), items.stream().distinct().count(), "sold twice");
        // Missions pay for these: whoever could buy them would make money with it
        assertFalse(items.contains("moon_crystal") || items.contains("mars_ore") || items.contains("probe_data"));
    }

    @Test
    void theFileIsWrittenOnceAndThenDecides() throws IOException {
        this.config.load(this.folder);
        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        assertTrue(Files.readString(file).contains("ship_scout"));
        String own =
                "{\"groups\": [{\"name\": \"Obst\", \"icon\": \"apple\", \"items\": [{\"item\": \"apple\", \"price\": 2}]}]}";
        Files.writeString(file, own);
        assertEquals(
                List.of(new ShopGroup("Obst", Material.APPLE, List.of(new ShopOffer("apple", 1, 2)))),
                this.config.load(this.folder));
        assertEquals(own, Files.readString(file));
    }

    /** With a broken file the shop sells what is bundled, the file stays as it is. */
    @Test
    void aBrokenFileIsNotOverwritten() throws IOException {
        Path file = this.folder.resolve(ShopConfig.FILE_NAME);
        Files.writeString(file, "{\"groups\": [");
        assertEquals(4, this.config.load(this.folder).size());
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
                  {"name": "A", "icon": "nothing", "items": []},
                  {"name": "B", "items": []},
                  {"name": "C", "icon": "stone"},
                  7,
                  {"name": "D", "icon": "minecraft:stone", "items": []}
                ]}""");
        assertEquals(List.of(new ShopGroup("D", Material.STONE, List.of())), groups);
        assertEquals(6, this.warnings.size(), this.warnings.toString());
        assertEquals(List.of(), read("{}"));
    }
}
