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
import de.datenente.cyberente.space.shop.Costs.Crafting;
import de.datenente.cyberente.space.town.goods.TownGood;
import de.datenente.cyberente.space.town.inventions.Invention;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Whether earning and buying in the bundled files fit together, see {@code docs/economy.md}. */
class EconomyTest {

    private static final Logger LOGGER = Logger.getLogger(EconomyTest.class.getName());

    /** From {@code scripts/shop_recipes.py}: recipes, and what villagers give emeralds for. */
    private static final String RECIPES = "/shop-recipes.txt";

    private static final String BOUGHT = "bought: ";
    private static final Set<String> OWN_ITEMS = Set.of("moon_crystal", "mars_ore", "glow_resin");

    /** What everybody has on the first day, see the money of Core. */
    private static final int FIRST_MONEY = 110;

    private final ShopCatalog catalog = new ShopConfig(LOGGER)
            .read(JsonFiles.resource(ShopConfig.class, ShopConfig.FILE_NAME, LOGGER)
                    .orElseThrow());
    private final List<ShopOffer> sold = offers(this.catalog.groups());
    private final List<ShopOffer> bought = offers(this.catalog.buyer().groups());

    private static List<ShopOffer> offers(List<ShopGroup> groups) {
        return groups.stream().flatMap(group -> group.offers().stream()).toList();
    }

    // region No money out of nothing
    private static List<String> lines() throws IOException {
        try (InputStream file = EconomyTest.class.getResourceAsStream(RECIPES)) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.startsWith("#"))
                    .toList();
        }
    }

    /** {@code result amount = count item|item + count item}. */
    private static Crafting recipe(String line) {
        String[] sides = line.split(" = ");
        String[] result = sides[0].split(" ");
        List<Set<String>> ingredients = new ArrayList<>();
        for (String part : sides[1].split(" \\+ ")) {
            String[] words = part.split(" ");
            ingredients.addAll(Collections.nCopies(Integer.parseInt(words[0]), Set.of(words[1].split("\\|"))));
        }
        return new Crafting(result[0], Integer.parseInt(result[1]), ingredients);
    }

    @Test
    void nothingIsBoughtForMoreThanItCosts() throws IOException {
        List<String> lines = lines();
        Set<String> checked = Set.of(lines.getFirst().substring(BOUGHT.length()).split(" "));
        List<Crafting> recipes = lines.stream().skip(1).map(EconomyTest::recipe).toList();
        Costs costs = new Costs(this.sold, recipes);
        assertTrue(costs.of("emerald") < Double.POSITIVE_INFINITY, "villagers count");
        for (ShopOffer offer : this.bought) {
            assertTrue(costs.isSafe(offer), offer.item() + " costs only " + costs.of(offer.item()));
            String item = ShopOffer.plain(offer.item());
            assertTrue(OWN_ITEMS.contains(item) || checked.contains(item), "run scripts/shop_recipes.py for " + item);
        }
    }
    // endregion

    // region Missions
    private static List<JsonObject> missions() {
        return objects(JsonFiles.resource(ShopConfig.class, "missions.json", LOGGER)
                .orElseThrow()
                .getAsJsonArray("missions"));
    }

    private static List<JsonObject> objects(Iterable<JsonElement> list) {
        return StreamSupport.stream(list.spliterator(), false)
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    private static List<JsonObject> stages(JsonObject mission) {
        return objects(mission.getAsJsonArray("stages"));
    }

    private double worth(String item, int amount) {
        String id = item.replace("cyberente:", "");
        return this.bought.stream()
                .filter(offer -> offer.isFor(id))
                .mapToDouble(offer -> (double) amount * offer.price() / offer.amount())
                .findFirst()
                .orElse(0);
    }

    /** Coins and what the items are worth at Vega. */
    private double reward(JsonObject stage) {
        return stage.get("coins").getAsInt()
                + stage.getAsJsonObject("items").entrySet().stream()
                        .mapToDouble(
                                item -> worth(item.getKey(), item.getValue().getAsInt()))
                        .sum();
    }

    @Test
    void bringingItToTheLeaderPaysMoreThanSellingIt() {
        int checked = 0;
        for (JsonObject mission : missions()) {
            JsonObject task = mission.getAsJsonObject("task");
            if (!task.get("type").getAsString().equals("deliver")) continue;
            Map<String, Integer> parts = task.has("items")
                    ? task.getAsJsonObject("items").entrySet().stream()
                            .collect(Collectors.toMap(
                                    Map.Entry::getKey, part -> part.getValue().getAsInt()))
                    : Map.of(task.get("item").getAsString(), 1);
            int sum = parts.values().stream().mapToInt(Integer::intValue).sum();
            for (JsonObject stage : stages(mission)) {
                int amount = stage.get("amount").getAsInt();
                double sale = parts.entrySet().stream()
                        .mapToDouble(part -> worth(part.getKey(), amount * part.getValue() / sum))
                        .sum();
                assertTrue(reward(stage) > sale, mission.get("id") + " " + amount + ": " + sale);
                checked++;
            }
        }
        assertEquals(18, checked);
    }

    /** An invention costs about as much as a small module: more than an errand, less than an evening. */
    @ParameterizedTest
    @EnumSource
    void anInventionIsWorthAFewMissions(Invention invention) {
        int coins = invention.ingredients().stream()
                .filter(part -> part.good() != null)
                .mapToInt(part -> part.amount()
                        * this.sold.stream()
                                .filter(offer -> offer.isFor(part.good().id()) && offer.amount() == 1)
                                .findFirst()
                                .orElseThrow()
                                .price())
                .sum();
        assertTrue(coins >= 40 && coins <= 110, invention + " costs " + coins);
    }

    /** What the ducks sell is only good for their missions and for inventions. */
    @Test
    void theGoodsOfTheTownAreNoBusiness() throws IOException {
        List<String> lines = lines();
        List<Crafting> recipes = lines.stream().skip(1).map(EconomyTest::recipe).toList();
        List<ShopOffer> goods = Arrays.stream(TownGood.values())
                .map(good -> this.sold.stream()
                        .filter(offer -> offer.isFor(good.id()))
                        .findFirst()
                        .orElseThrow())
                .toList();
        for (ShopOffer good : goods) {
            assertTrue(this.bought.stream().noneMatch(offer -> offer.isFor(good.item())), "bought back: " + good);
        }
        // They are paper, and recipes and villagers cannot tell the difference
        List<ShopOffer> paper = goods.stream()
                .map(good -> new ShopOffer("paper", good.amount(), good.price()))
                .toList();
        Costs costs =
                new Costs(Stream.concat(this.sold.stream(), paper.stream()).toList(), recipes);
        assertTrue(costs.of("paper") < Double.POSITIVE_INFINITY);
        for (ShopOffer offer : this.bought) assertTrue(costs.isSafe(offer), offer.item());
    }

    /** Buying and handing in at once is worth it, but less than any mission with a way. */
    @Test
    void bringingTheGoodsOfTheTownPaysOnlyALittle() {
        Costs costs = new Costs(this.sold, List.of());
        int checked = 0;
        for (JsonObject mission : missions()) {
            JsonObject task = mission.getAsJsonObject("task");
            boolean isOfTheTown = mission.get("leader").getAsString().equals("mathilde");
            if (!isOfTheTown || !task.get("type").getAsString().equals("deliver")) continue;
            JsonObject parts = task.getAsJsonObject("items");
            for (JsonObject stage : stages(mission)) {
                double material = parts.keySet().stream()
                        .mapToDouble(
                                item -> cost(costs, item) * stage.get("amount").getAsInt() / parts.size())
                        .sum();
                double gain = reward(stage) + mission.get("coinItem").getAsInt() - material;
                assertTrue(gain > 0 && gain <= 25, mission.get("id") + ": " + gain);
                checked++;
            }
        }
        assertEquals(6, checked);
    }

    private static double cost(Costs costs, String item) {
        return costs.of(item.replace("cyberente:", ""));
    }

    /** Material for repairs may come from the shop. */
    @Test
    void buyingTheMaterialOfAMissionDoesNotEatTheReward() {
        Costs costs = new Costs(this.sold, List.of());
        for (JsonObject mission : missions()) {
            JsonObject task = mission.getAsJsonObject("task");
            if (!task.get("type").getAsString().endsWith("repair")) continue;
            // Copper is not for sale, everybody has it
            double material = task.getAsJsonObject("items").entrySet().stream()
                    .filter(part -> cost(costs, part.getKey()) < Double.POSITIVE_INFINITY)
                    .mapToDouble(
                            part -> cost(costs, part.getKey()) * part.getValue().getAsInt())
                    .sum();
            for (JsonObject stage : stages(mission)) {
                assertTrue(reward(stage) > material * stage.get("amount").getAsInt(), mission.get("id") + "");
            }
        }
    }
    // endregion

    // region Goals
    private int price(String item) {
        return this.sold.stream()
                .filter(offer -> offer.item().equals(item))
                .findFirst()
                .orElseThrow()
                .price();
    }

    /** The first two stages of what nobody has to unlock: about an evening of somebody new. */
    @Test
    void theFirstCarTakesAnEvening() {
        int evening = FIRST_MONEY
                + missions().stream()
                        .filter(mission -> !mission.has("requires"))
                        .flatMap(mission -> stages(mission).stream().limit(2))
                        .mapToInt(stage -> stage.get("coins").getAsInt())
                        .sum();
        assertTrue(price("vehicle:compact") > 2 * FIRST_MONEY, "a gift");
        assertTrue(price("vehicle:classic") <= evening, "only " + evening);
        assertFalse(price("ufo") <= evening, "a ship on the first evening: " + evening);
    }

    /** With the coin item of each last stage, the best way to earn. */
    @Test
    void theBestShipIsALongTermGoal() {
        double mean = missions().stream()
                // The others can be done once
                .filter(mission -> mission.has("coinItem"))
                .mapToInt(mission -> stages(mission).getLast().get("coins").getAsInt()
                        + mission.get("coinItem").getAsInt())
                .average()
                .orElseThrow();
        double stages = price("ship_fighter") / mean;
        assertTrue(stages > 50 && stages < 100, stages + " stages");
    }

    /** The user wants it like that: with a farm alone the best ship takes four days. */
    @Test
    void theLimitOfADayFollowsTheBestShip() {
        int dearest = this.sold.stream().mapToInt(ShopOffer::price).max().orElseThrow();
        assertEquals(price("ship_fighter"), dearest);
        long limit = this.catalog.buyer().dailyLimit().of(dearest);
        assertEquals(3000, limit);
        assertEquals(4, Math.ceilDiv(dearest, limit), "days");
    }
    // endregion
}
