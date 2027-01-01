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

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Somebody who crafts at a table or in his own grid and tells what he has afterwards, so the same can be done with normal and
 * with random recipes. Everything on his thread.
 */
final class CraftingHand {

    private static final String PACKET = "net.minecraft.network.protocol.game.Serverbound";
    private static final NamespacedKey DISCOVERIES = new NamespacedKey("cyberente", "recipe_discoveries");
    private static final int STORAGE = 36;
    private static final double REACH = 6;

    /** The slot with the result, in both windows. */
    static final int RESULT = 0;

    /** Left of the first slot of the window: where a drag begins and ends. */
    private static final int OUTSIDE = -999;

    /** One click as the client reports it. */
    record Click(int slot, int button, String kind) {

        static Click left(int slot) {
            return new Click(slot, 0, "PICKUP");
        }

        static Click shift(int slot) {
            return new Click(slot, 0, "QUICK_MOVE");
        }
    }

    private final TestPlayer client;
    private final Block table;

    CraftingHand(TestPlayer client, Block table) {
        this.client = client;
        this.table = table;
    }

    Player player() {
        return this.client.player();
    }

    // region What he does
    /** Nothing in the hands, no window, nothing known; also nothing on the floor. */
    void clear() {
        Player player = player();
        player.closeInventory();
        player.getInventory().clear();
        player.setItemOnCursor(null);
        player.getPersistentDataContainer().remove(DISCOVERIES);
        dropped().forEach(Item::remove);
    }

    /** @param isTable with the table and its nine slots, otherwise with the four of his own */
    void open(boolean isTable) throws ReflectiveOperationException {
        player().closeInventory();
        if (isTable) this.client.rightClick(this.table);
        int slots = this.client.window().getSize();
        ServerTestPlugin.isTrue(slots == (isTable ? 10 : 5), "a window with " + slots + " slots");
    }

    void lay(Map<Integer, ItemStack> grid) {
        grid.forEach((slot, item) -> this.client.window().setItem(slot, item.clone()));
    }

    void click(Click click) throws ReflectiveOperationException {
        send(click, TestPlayer.call(menu(), "getStateId"));
    }

    /** All of them before he hears what came of the first one. */
    void clickLagging(List<Click> clicks) throws ReflectiveOperationException {
        Object state = TestPlayer.call(menu(), "getStateId");
        for (Click click : clicks) send(click, state);
    }

    /** Drags what he holds over these slots. */
    void drag(int... slots) throws ReflectiveOperationException {
        click(new Click(OUTSIDE, 0, "QUICK_CRAFT"));
        for (int slot : slots) click(new Click(slot, 1, "QUICK_CRAFT"));
        click(new Click(OUTSIDE, 2, "QUICK_CRAFT"));
    }

    /** Clicks a recipe in the recipe book; Geyser sends the same when somebody crafts from it. */
    void placeRecipe(String recipe, boolean isAsOftenAsPossible) throws ReflectiveOperationException {
        player().discoverRecipe(NamespacedKey.minecraft(recipe));
        Object server = TestPlayer.call(player().getServer(), "getServer");
        Object id = TestPlayer.call(
                Class.forName("net.minecraft.resources.ResourceKey"),
                "create",
                TestPlayer.constant("net.minecraft.core.registries.Registries", "RECIPE"),
                TestPlayer.call(Class.forName("net.minecraft.resources.Identifier"), "parse", recipe));
        Object[] shown = new Object[1];
        Consumer<Object> first = entry -> shown[0] = shown[0] == null ? entry : shown[0];
        TestPlayer.call(TestPlayer.call(server, "getRecipeManager"), "listDisplaysForRecipe", id, first);
        Object packet = TestPlayer.create(
                PACKET + "PlaceRecipePacket", window(), TestPlayer.call(shown[0], "id"), isAsOftenAsPossible);
        TestPlayer.call(this.client.listener(), "handlePlaceRecipe", packet);
    }

    private void send(Click click, Object state) throws ReflectiveOperationException {
        Object packet = TestPlayer.create(
                PACKET + "ContainerClickPacket",
                window(),
                state,
                (short) click.slot(),
                (byte) click.button(),
                TestPlayer.constant("net.minecraft.world.inventory.ContainerInput", click.kind()),
                TestPlayer.call(Class.forName("it.unimi.dsi.fastutil.ints.Int2ObjectMaps"), "emptyMap"),
                TestPlayer.constant("net.minecraft.network.HashedStack", "EMPTY"));
        TestPlayer.call(this.client.listener(), "handleContainerClick", packet);
    }

    private Object menu() throws ReflectiveOperationException {
        Object handle = this.client.handle();
        return TestPlayer.field(handle.getClass(), "containerMenu").get(handle);
    }

    private Object window() throws ReflectiveOperationException {
        Object menu = menu();
        return TestPlayer.field(menu.getClass(), "containerId").get(menu);
    }
    // endregion

    // region What he has
    Optional<ItemStack> result() {
        return Optional.ofNullable(this.client.window().getItem(RESULT)).filter(item -> !item.isEmpty());
    }

    /** How many of these he has, holds or has dropped; not what the window only shows. */
    int count(Material item) {
        Player player = player();
        int found = amount(player.getItemOnCursor(), item);
        for (ItemStack stack : player.getInventory().getContents()) found += amount(stack, item);
        for (Item stack : dropped()) found += amount(stack.getItemStack(), item);
        return found;
    }

    private static int amount(@Nullable ItemStack stack, Material item) {
        return stack == null || stack.getType() != item ? 0 : stack.getAmount();
    }

    Collection<Item> dropped() {
        Location place = player().getLocation();
        return place.getWorld().getNearbyEntitiesByType(Item.class, place, REACH);
    }

    List<String> discoveries() {
        return player().getPersistentDataContainer()
                .getOrDefault(DISCOVERIES, PersistentDataType.LIST.strings(), List.of());
    }

    int crafted(Material item) {
        return player().getStatistic(Statistic.CRAFT_ITEM, item);
    }

    /**
     * Every slot, the grid, what he holds and what lies around.
     *
     * @param names what to call some of the items; the same for what a recipe gives with normal and with random recipes
     */
    String belongings(Map<Material, String> names) {
        StringJoiner all = new StringJoiner(", ");
        Inventory own = player().getInventory();
        for (int slot = 0; slot < own.getSize(); slot++) {
            add(all, slot < STORAGE ? "" + slot : "worn " + slot, own.getItem(slot), names);
        }
        Inventory window = this.client.window();
        for (int slot = 0; slot < window.getSize(); slot++) {
            add(all, slot == RESULT ? "result" : "grid " + slot, window.getItem(slot), names);
        }
        add(all, "cursor", player().getItemOnCursor(), names);
        Map<String, Integer> floor = new TreeMap<>();
        for (Item item : dropped()) {
            floor.merge(name(item.getItemStack(), names), item.getItemStack().getAmount(), Integer::sum);
        }
        return all + ", floor " + floor;
    }

    private static void add(StringJoiner all, String place, @Nullable ItemStack item, Map<Material, String> names) {
        if (item != null && !item.isEmpty()) all.add(place + ": " + name(item, names) + "x" + item.getAmount());
    }

    private static String name(ItemStack item, Map<Material, String> names) {
        return names.getOrDefault(item.getType(), item.getType().name());
    }

    /** What the statistics counted up since {@code before}, see {@link #statistics}. */
    static Map<String, Integer> difference(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> difference = new HashMap<>();
        after.forEach((name, count) -> difference.put(name, count - before.getOrDefault(name, 0)));
        return difference;
    }

    Map<String, Integer> statistics(Map<Material, String> names) {
        Map<String, Integer> crafted = new HashMap<>();
        names.forEach((item, name) -> crafted.put(name, crafted(item)));
        return crafted;
    }
    // endregion
}
