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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.servertest.CraftingHand.Click;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Random recipes: everything a player can do with a crafting grid is done with normal and with random recipes, and has to end
 * the same, except for the item.
 */
final class RecipeChecks {

    static final String WORLD = "test_recipes";
    static final int HEIGHT = 200;
    private static final int STORAGE = 36;
    private static final int STACK = 64;
    private static final int SEEDS = 200;
    private static final Material FILLER = Material.BEDROCK;

    /** What the recipes below give in the game. */
    private static final List<Material> RESULTS =
            List.of(Material.OAK_PLANKS, Material.STICK, Material.BIRCH_BUTTON, Material.SUGAR, Material.HONEY_BLOCK);

    /** What can also be crafted and is there anyway. */
    private static final List<Material> OTHERS = List.of(Material.BIRCH_PLANKS, Material.GLASS_BOTTLE);

    /** Ingredients for a result, in the slots of the window; enough for some crafts. */
    private record Layout(String name, boolean isTable, Map<Integer, ItemStack> grid, Material result, String recipe) {}

    @FunctionalInterface
    private interface Action {
        void run(CraftingHand hand) throws ReflectiveOperationException;
    }

    @FunctionalInterface
    private interface Check {
        void run(TestPlayer client, CraftingHand hand) throws Exception;
    }

    private static final List<Layout> LAYOUTS = List.of(
            new Layout("logs", true, Map.of(5, stack(Material.OAK_LOG, 10)), Material.OAK_PLANKS, "oak_planks"),
            new Layout(
                    "logs in the own grid",
                    false,
                    Map.of(4, stack(Material.OAK_LOG, 10)),
                    Material.OAK_PLANKS,
                    "oak_planks"),
            // One is used up first: what is left makes buttons
            new Layout(
                    "planks",
                    true,
                    Map.of(2, stack(Material.BIRCH_PLANKS, 5), 5, stack(Material.BIRCH_PLANKS, 3)),
                    Material.STICK,
                    "stick"),
            // Empty bottles stay
            new Layout(
                    "a honey bottle",
                    false,
                    Map.of(1, stack(Material.HONEY_BOTTLE, 7)),
                    Material.SUGAR,
                    "sugar_from_honey_bottle"),
            new Layout(
                    "honey bottles",
                    true,
                    Map.of(
                            1, stack(Material.HONEY_BOTTLE, 16),
                            2, stack(Material.HONEY_BOTTLE, 1),
                            4, stack(Material.HONEY_BOTTLE, 3),
                            5, stack(Material.HONEY_BOTTLE, 2)),
                    Material.HONEY_BLOCK,
                    "honey_block"));

    private static final Map<String, Action> ACTIONS = actions();

    private final SpaceServerTest server;

    /** With random recipes what comes instead of {@link #RESULTS}. */
    private final Map<Material, Material> swapped = new HashMap<>();

    RecipeChecks(SpaceServerTest server) {
        this.server = server;
    }

    static ItemStack stack(Material item, int amount) {
        return ItemStack.of(item, amount);
    }

    private static Map<String, Action> actions() {
        Map<String, Action> actions = new LinkedHashMap<>();
        Click shift = Click.shift(CraftingHand.RESULT);
        Click left = Click.left(CraftingHand.RESULT);
        actions.put("shift click", hand -> hand.click(shift));
        actions.put("shift click with the right button", hand -> hand.click(new Click(0, 1, "QUICK_MOVE")));
        actions.put("two shift clicks with lag", hand -> hand.clickLagging(List.of(shift, shift)));
        actions.put("click", hand -> hand.click(left));
        actions.put("clicks with lag", hand -> hand.clickLagging(List.of(left, left, left, shift)));
        actions.put("right click", hand -> hand.click(new Click(0, 1, "PICKUP")));
        actions.put("double click", hand -> {
            hand.click(left);
            hand.click(new Click(0, 0, "PICKUP_ALL"));
        });
        actions.put("double click on something else", hand -> {
            hand.click(left);
            hand.click(new Click(9, 0, "PICKUP_ALL"));
        });
        actions.put("number key", hand -> hand.click(new Click(0, 4, "SWAP")));
        actions.put("number key of a used slot", hand -> hand.click(new Click(0, 3, "SWAP")));
        actions.put("off hand", hand -> hand.click(new Click(0, 40, "SWAP")));
        actions.put("drop", hand -> hand.click(new Click(0, 0, "THROW")));
        actions.put("drop all", hand -> hand.click(new Click(0, 1, "THROW")));
        actions.put("drag", hand -> {
            hand.click(left);
            hand.drag(0, 1, 2, 3);
        });
        actions.put("shift click with something in the hand", hand -> {
            hand.click(left);
            hand.click(shift);
        });
        return actions;
    }

    void run(String lobby) {
        this.server.check("random recipes are switched on", () -> {
            this.server.space("enable recipes");
            eventually(() -> this.server.isUsable("game recipes admin reshuffle nowhere 1"), "still off");
            isTrue(this.server.isUsable("recipes reshuffle nowhere 1"), "/recipes from before does not work any more");
        });
        this.server.checkMaking("/worlds makes a usual world", () -> {
            this.server.space("enable worlds");
            this.server.answer("worlds generate " + WORLD + " normal none");
            eventually(() -> this.server.onServer(() -> world()) != null, "the world is missing");
            this.server.space("disable worlds");
        });
        RecipeGameChecks game = new RecipeGameChecks(this.server);
        game.starts(lobby);
        with("crafting with random recipes is like in the game", this::likeTheGame);
        with("a shift click with results that do not stack", this::unstackable);
        with("another plugin can forbid it", this::cancelled);
        with("crafting from the recipe book", this::recipeBook);
        this.server.check("Bedrock players craft as Geyser does it for them", () -> {
            try (TestPlayer client = TestPlayer.onBedrock(this.server, "BedrockBauer")) {
                at(client, this::recipeBook);
                at(client, this::bedrock);
            }
        });
        RecipeWorldChecks around = new RecipeWorldChecks(this.server, this);
        with("special recipes keep what the items have", around::special);
        with("a crafter gives the other item", around::crafter);
        String portals = "nobody and nothing leaves through a portal";
        if (Bukkit.getAllowNether()) with(portals, around::portals);
        else this.server.skip(portals, "no portal of the game leads anywhere here");
        game.run(lobby);
        this.server.check("random recipes are switched off again", () -> {
            this.server.space("disable recipes");
            eventually(() -> !this.server.isUsable("recipes reshuffle nowhere 1"), "still on");
            isTrue(!this.server.isUsable("game recipes"), "/game recipes is still there");
        });
    }

    // region Around it
    static World world() {
        return SpaceServerTest.world(WORLD);
    }

    static void normal() {
        config().setRandomRecipes(world().getName(), false, null);
    }

    /** What comes instead of it, since the last {@link #shuffle}. */
    Material swapped(Material result) {
        return this.swapped.get(result);
    }

    private static WorldsConfig config() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getWorldsConfig();
    }

    private void with(String name, Check check) {
        this.server.check(name, () -> {
            try (TestPlayer client = TestPlayer.joined(this.server, "Bauer")) {
                at(client, check);
            }
        });
    }

    /** On a floor high above everything, with a crafting table. */
    private void at(TestPlayer client, Check check) throws Exception {
        Location place = new Location(world(), 40.5, HEIGHT + 1, 8.5);
        Block table = place.getBlock().getRelative(1, 0, 0);
        this.server.at(place, () -> {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++)
                    place.getBlock().getRelative(x, -1, z).setType(Material.OBSIDIAN);
            }
            table.setType(Material.CRAFTING_TABLE);
            return true;
        });
        normal();
        client.teleport(place);
        RecipeGameChecks.hasItemsOfThere(client);
        CraftingHand hand = new CraftingHand(client, table);
        try {
            client.act(() -> {
                client.player().setGameMode(GameMode.SURVIVAL);
                hand.clear();
                return true;
            });
            check.run(client, hand);
        } finally {
            normal();
            client.act(() -> {
                hand.clear();
                return true;
            });
        }
    }

    /** The results stack as often as those of the game; or planks become something that does not stack at all. */
    void shuffle(CraftingHand hand, boolean isStackable) throws ReflectiveOperationException {
        for (long seed = 1; seed <= SEEDS; seed++) {
            isTrue(config().setRandomRecipes(world().getName(), true, seed), "no world");
            this.swapped.clear();
            for (Layout layout : LAYOUTS)
                this.swapped.put(layout.result(), shown(hand, layout.isTable(), layout.grid()));
            this.swapped.put(Material.BIRCH_BUTTON, shown(hand, false, Map.of(1, stack(Material.BIRCH_PLANKS, 1))));
            if (fits(isStackable)) return;
        }
        throw new AssertionError("no seed for it");
    }

    private boolean fits(boolean isStackable) {
        for (Map.Entry<Material, Material> entry : this.swapped.entrySet()) {
            isTrue(entry.getKey() != entry.getValue(), entry.getKey() + " is not swapped");
            int size = entry.getValue().getMaxStackSize();
            if (isStackable && size != entry.getKey().getMaxStackSize()) return false;
            // Otherwise nobody knows where it comes from
            if (RESULTS.contains(entry.getValue()) || OTHERS.contains(entry.getValue())) return false;
        }
        return isStackable || swapped(Material.OAK_PLANKS).getMaxStackSize() == 1;
    }

    private static Material shown(CraftingHand hand, boolean isTable, Map<Integer, ItemStack> grid)
            throws ReflectiveOperationException {
        hand.open(isTable);
        hand.lay(grid);
        Material shown = hand.result().orElseThrow().getType();
        hand.clear();
        return shown;
    }

    /** What the results are called in both. */
    private static Map<Material, String> names(Map<Material, Material> results) {
        Map<Material, String> names = new HashMap<>();
        for (Material result : RESULTS) names.put(results.getOrDefault(result, result), "made " + result);
        return names;
    }
    // endregion

    // region As in the game
    /** Empty, with started stacks, with little room and without any. */
    private static Map<String, Map<Integer, ItemStack>> storages(Material result) {
        int size = result.getMaxStackSize();
        Map<Integer, ItemStack> tight = new HashMap<>();
        for (int slot = 0; slot < STORAGE; slot++) tight.put(slot, stack(FILLER, STACK));
        Map<Integer, ItemStack> full = Map.copyOf(tight);
        tight.put(5, stack(result, size - 6));
        tight.put(20, stack(result, size - 1));
        return Map.of(
                "an empty inventory",
                Map.of(),
                "started stacks",
                Map.of(3, stack(result, size - 4), 20, stack(result, 9), 30, stack(FILLER, 1)),
                "little room",
                tight,
                "no room",
                full);
    }

    private Map<String, String> outcomes(CraftingHand hand, Map<Material, Material> results)
            throws ReflectiveOperationException {
        Map<String, String> outcomes = new TreeMap<>();
        Map<Material, String> names = names(results);
        for (Layout layout : LAYOUTS) {
            Material result = results.getOrDefault(layout.result(), layout.result());
            for (var storage : storages(result).entrySet()) {
                for (var action : ACTIONS.entrySet()) {
                    String name = action.getKey() + ", " + layout.name() + ", " + storage.getKey();
                    hand.clear();
                    storage.getValue().forEach(hand.player().getInventory()::setItem);
                    hand.open(layout.isTable());
                    hand.lay(layout.grid());
                    outcomes.put(name, outcome(hand, names, layout.recipe(), action.getValue()));
                }
            }
        }
        hand.clear();
        return outcomes;
    }

    /** Statistics, the recipe book and the discoveries belong to it. */
    private static String outcome(CraftingHand hand, Map<Material, String> names, String used, Action action)
            throws ReflectiveOperationException {
        NamespacedKey recipe = NamespacedKey.minecraft(used);
        hand.player().undiscoverRecipe(recipe);
        Map<String, Integer> before = hand.statistics(names);
        action.run(hand);
        Map<String, Integer> crafted = CraftingHand.difference(before, hand.statistics(names));
        long made = crafted.values().stream().filter(count -> count > 0).count();
        int expected = config().hasRandomRecipes(world().getName()) ? (int) made : 0;
        isTrue(hand.discoveries().size() == expected, "crafted " + crafted + ", but knows " + hand.discoveries());
        boolean isKnown = hand.player().hasDiscoveredRecipe(recipe);
        return hand.belongings(names) + ", crafted " + new TreeMap<>(crafted) + ", in the book " + isKnown;
    }

    private void likeTheGame(TestPlayer client, CraftingHand hand) throws Exception {
        Map<String, String> normal = client.act(() -> outcomes(hand, Map.of()));
        client.act(() -> {
            shuffle(hand, true);
            return true;
        });
        Map<String, String> random = client.act(() -> outcomes(hand, this.swapped));
        List<String> wrong = new ArrayList<>();
        normal.forEach((name, outcome) -> {
            if (!outcome.equals(random.get(name))) wrong.add(name + ": " + random.get(name) + " instead of " + outcome);
        });
        isTrue(wrong.isEmpty(), wrong.size() + " of " + normal.size() + ": " + String.join("\n", wrong));
        // The comparison would also be happy if nothing happened at all
        String most = normal.get("shift click, logs, an empty inventory");
        isTrue(most.startsWith("8: made OAK_PLANKSx40, floor {}"), "not all planks: " + most);
        this.server.getLogger().info("Compared " + normal.size() + " ways to craft");
    }
    // endregion

    // region Only with random recipes
    private void unstackable(TestPlayer client, CraftingHand hand) throws Exception {
        client.act(() -> {
            shuffle(hand, false);
            Material item = swapped(Material.OAK_PLANKS);
            // From the last slot of the hotbar, then from the end of the rest
            takes(hand, item, 0, List.of(8, 7, 6, 5, 4, 3, 2, 1, 0, 35));
            takes(hand, item, STORAGE - 3, List.of(35, 34, 33));
            takes(hand, item, STORAGE, List.of());
            layLogs(hand, 0);
            hand.click(new Click(0, 1, "THROW"));
            isTrue(hand.dropped().size() == 10 && hand.count(item) == 10, hand.belongings(Map.of()));
            return true;
        });
    }

    private static void layLogs(CraftingHand hand, int filled) throws ReflectiveOperationException {
        hand.clear();
        for (int slot = 0; slot < filled; slot++) hand.player().getInventory().setItem(slot, stack(FILLER, STACK));
        hand.open(true);
        hand.lay(Map.of(1, stack(Material.OAK_LOG, 10)));
    }

    private static void takes(CraftingHand hand, Material item, int filled, List<Integer> slots)
            throws ReflectiveOperationException {
        layLogs(hand, filled);
        hand.click(Click.shift(CraftingHand.RESULT));
        Inventory own = hand.player().getInventory();
        for (int slot : slots) {
            ItemStack taken = own.getItem(slot);
            isTrue(
                    taken != null && taken.getType() == item && taken.getAmount() == 1,
                    "slot " + slot + ": " + hand.belongings(Map.of()));
        }
        isTrue(hand.count(item) == slots.size(), "not " + slots.size() + ": " + hand.belongings(Map.of()));
        hand.player().closeInventory();
        isTrue(hand.count(Material.OAK_LOG) == 10 - slots.size(), "logs: " + hand.belongings(Map.of()));
    }

    private void cancelled(TestPlayer client, CraftingHand hand) throws Exception {
        Listener other = new Listener() {
            @EventHandler
            public void onCraft(CraftItemEvent event) {
                event.setCancelled(true);
            }
        };
        client.act(() -> {
            shuffle(hand, true);
            this.server.getServer().getPluginManager().registerEvents(other, this.server);
            try {
                for (String action :
                        List.of("shift click", "click", "drop all", "number key", "two shift clicks with lag")) {
                    layLogs(hand, 0);
                    String before = hand.belongings(Map.of());
                    ACTIONS.get(action).run(hand);
                    String after = hand.belongings(Map.of());
                    isTrue(before.equals(after), action + ": " + after + " instead of " + before);
                    isTrue(hand.discoveries().isEmpty(), action + ": knows " + hand.discoveries());
                }
            } finally {
                HandlerList.unregisterAll(other);
            }
            return true;
        });
    }

    /** The server lays everything into the grid, then comes a shift click. */
    private void recipeBook(TestPlayer client, CraftingHand hand) throws Exception {
        client.act(() -> {
            for (boolean isTable : new boolean[] {true, false}) {
                normal();
                String normal = fromBook(hand, isTable, Material.OAK_PLANKS);
                shuffle(hand, true);
                String random = fromBook(hand, isTable, swapped(Material.OAK_PLANKS));
                isTrue(normal.equals(random), random + " instead of " + normal);
                isTrue(random.contains("madex80"), "not everything: " + random);
                isTrue(hand.discoveries().size() == 1, "knows " + hand.discoveries());
            }
            return true;
        });
    }

    private static String fromBook(CraftingHand hand, boolean isTable, Material result)
            throws ReflectiveOperationException {
        hand.clear();
        hand.player().getInventory().addItem(stack(Material.OAK_LOG, 20));
        hand.open(isTable);
        hand.placeRecipe("oak_planks", true);
        isTrue(hand.result().orElseThrow().getType() == result, "shown: " + hand.result());
        hand.click(Click.shift(CraftingHand.RESULT));
        isTrue(hand.count(Material.OAK_LOG) == 0, "logs are left: " + hand.belongings(Map.of()));
        return hand.count(result) == 80 ? "madex80" : hand.belongings(Map.of());
    }

    /**
     * The client believes in the recipe of the game and wants four planks each time; Geyser takes the result and puts it down,
     * as often as he wants.
     */
    private void bedrock(TestPlayer client, CraftingHand hand) throws Exception {
        client.act(() -> {
            for (boolean isStackable : new boolean[] {true, false}) {
                shuffle(hand, isStackable);
                Material item = swapped(Material.OAK_PLANKS);
                int each = Math.min(4, item.getMaxStackSize());
                layLogs(hand, 0);
                int target = client.ownSlot(8);
                for (int i = 0; i < 5; i++) {
                    hand.click(Click.left(CraftingHand.RESULT));
                    hand.click(Click.left(target));
                }
                hand.player().closeInventory();
                int used = 10 - hand.count(Material.OAK_LOG);
                isTrue(used > 0 && hand.count(item) == used * each, used + " logs: " + hand.belongings(Map.of()));
                isTrue(!isStackable || used == 5, "only " + used + " logs used");
            }
            return true;
        });
    }
    // endregion
}
