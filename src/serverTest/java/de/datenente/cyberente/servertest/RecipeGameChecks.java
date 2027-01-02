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

import static de.datenente.cyberente.servertest.RecipeChecks.stack;
import static de.datenente.cyberente.servertest.RecipeChecks.world;
import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.money.MoneyService;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The world with random recipes as a game: coming and going, where players are in it, and the recipes of every week. */
final class RecipeGameChecks {

    private static final PlayMode MODE = new PlayMode("random_recipes");
    private static final NamespacedKey SHUFFLES = new NamespacedKey("cyberente", "recipe_shuffles");
    private static final String NEWS = "neu gemischt";

    private final SpaceServerTest server;

    RecipeGameChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static PlayModes modes() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getPlayModes();
    }

    private static WorldsConfig worlds() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getWorldsConfig();
    }

    /** Takes the world out of its mode and back. */
    static void inMode(SpaceServerTest server, boolean isIn) throws Exception {
        server.onServer(() -> {
            if (isIn) worlds().addWorldGroup(MODE.id(), world().getName());
            else worlds().removeWorldGroup(MODE.id(), world().getName());
            return true;
        });
    }

    /** The other checks need it. */
    void starts(String lobby) {
        this.server.check("admins cannot take worlds that belong to something else", () -> {
            World main = this.server.onServer(() -> Bukkit.getWorlds().getFirst());
            // The lobby can be the main world
            for (String taken : Stream.of(main, SpaceServerTest.world(lobby))
                    .distinct()
                    .map(World::getName)
                    .toList()) {
                String answer = this.server.answer("game recipes admin reshuffle " + taken + " 1");
                isTrue(answer.contains("gehört schon"), taken + ": " + answer);
                isTrue(!worlds().hasRandomRecipes(taken), taken + " has random recipes");
            }
            String answer = this.server.answer("game recipes admin reshuffle nowhere");
            isTrue(answer.contains("gibt es nicht"), answer);
        });
        this.server.check("random recipes make a world a mode of its own", () -> {
            String name = world().getName();
            String answer = this.server.answer("game recipes admin reshuffle " + name + " 7");
            isTrue(answer.contains(NEWS), answer);
            isTrue(this.server.onServer(() -> MODE.equals(modes().ofWorld(name))), "in no mode");
            isTrue(worlds().getWorldGroup(worlds().getWorldGroupKey(name)).equals(List.of(name)), "not alone");
        });
    }

    void run(String lobby) {
        this.server.check("with normal recipes the game is closed", () -> {
            RecipeChecks.normal();
            try (TestPlayer player = TestPlayer.joined(this.server, "Frueh")) {
                command(player, "game recipes");
                eventually(() -> player.act(player::chat).contains("geschlossen"), "it is open");
            }
            this.server.answer("recipes reshuffle " + world().getName() + " 7");
        });
        this.server.check("Tilda stands in the games corner", () -> {
            new GameChecks(this.server).host(lobby, 1, "tilda");
            new BaseMenuChecks(this.server).waits("Tilda (Zufallsrezepte)");
        });
        this.server.check("players come with empty hands, and stand where they were when they come back", this::visit);
        this.server.check("who dies wakes up at the spawn or in the bed of there", this::dies);
        new RoundChecks(this.server).recipes(world());
        this.server.check("there is nothing of Space, and the purse is another one", this::closed);
        this.server.check("every week the recipes are others, in the middle of crafting, too", this::newWeek);
        this.server.check("who was away hears of the new recipes when he comes, once", this::hearsLater);
    }

    /** Folia changes the items up to a second after the world. What he picks up before that is gone. */
    static void hasItemsOfThere(TestPlayer player) throws Exception {
        eventually(() -> MODE.equals(modes().of(player.player())), "he still has other items");
    }

    private static void command(TestPlayer player, String command) throws Exception {
        player.act(() -> {
            player.forgetPackets();
            return player.player().performCommand(command);
        });
    }

    private static boolean isThere(TestPlayer player) {
        return player.player().getWorld().equals(world());
    }

    /** Waits for the game and for the client, which the game waits for. */
    private static void enter(TestPlayer player) throws Exception {
        command(player, "game recipes");
        BaseChecks.patiently(() -> isThere(player), "/game recipes leads nowhere");
        player.arrived();
    }

    private static void leave(TestPlayer player) throws Exception {
        command(player, "game leave");
        BaseChecks.patiently(() -> !isThere(player), "/game leave leads nowhere");
        player.arrived();
    }

    // region Coming and going
    private void visit() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Tueftlerin")) {
            player.act(() -> player.player().getInventory().addItem(stack(Material.NETHER_STAR, 1)));
            enter(player);
            eventually(() -> player.act(player::chat).contains("Jedes Rezept ergibt"), "no welcome");
            isTrue(
                    player.act(() -> player.player()
                            .getLocation()
                            .subtract(0, 0.5, 0)
                            .getBlock()
                            .getType()
                            .isSolid()),
                    "he falls");
            eventually(
                    () -> player.act(() -> player.count(stack(Material.NETHER_STAR, 1))) == 0, "his items came along");
            Location far = platform(60);
            player.teleport(far);
            player.act(() -> player.player().getInventory().addItem(stack(Material.DIAMOND, 1)));
            leave(player);
            eventually(() -> player.act(() -> player.count(stack(Material.NETHER_STAR, 1))) == 1, "his items are gone");
            isTrue(player.act(() -> player.count(stack(Material.DIAMOND, 1))) == 0, "the diamond came along");
            enter(player);
            eventually(
                    () -> player.act(() -> isAt(player, far)),
                    "he is somewhere else: " + player.player().getLocation());
            eventually(() -> player.act(() -> player.count(stack(Material.DIAMOND, 1))) == 1, "the diamond is gone");
        }
    }

    private static boolean isAt(TestPlayer player, Location place) {
        Location here = player.player().getLocation();
        return here.getWorld().equals(place.getWorld()) && here.distance(place) < 2;
    }

    /** High above everything. */
    private Location platform(int x) throws Exception {
        Location place = new Location(world(), x + 0.5, RecipeChecks.HEIGHT, 40.5);
        this.server.at(place, () -> {
            for (int side = -3; side <= 3; side++) {
                for (int z = -3; z <= 3; z++)
                    place.getBlock().getRelative(side, -1, z).setType(Material.OBSIDIAN);
            }
            return true;
        });
        return place;
    }

    private void dies() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Pechvogel")) {
            Location spawn = this.server.onServer(() -> world().getSpawnLocation());
            Location far = platform(90);
            player.teleport(far);
            player.die();
            player.respawn();
            eventually(
                    () -> player.act(() -> isThere(player) && near(player, spawn)),
                    "not at the spawn: " + player.player().getLocation());

            player.teleport(far);
            Location space = player.act(() -> player.player().getRespawnLocation());
            Block bed = far.getBlock().getRelative(2, 0, 0);
            player.act(() -> {
                bed.setType(Material.RED_BED, false);
                PlayerSetSpawnEvent event = new PlayerSetSpawnEvent(
                        player.player(),
                        PlayerSetSpawnEvent.Cause.BED,
                        bed.getLocation(),
                        false,
                        true,
                        Component.text("Bett"));
                event.callEvent();
                isTrue(event.isCancelled(), "it is his bed in Space, too");
                return true;
            });
            isTrue(Objects.equals(space, player.act(() -> player.player().getRespawnLocation())), "another bed");
            player.teleport(platform(60));
            player.die();
            player.respawn();
            eventually(
                    () -> player.act(() ->
                            isThere(player) && player.player().getLocation().distance(bed.getLocation()) < 5),
                    "not beside the bed: " + player.player().getLocation());

            player.act(() -> {
                bed.setType(Material.AIR, false);
                return true;
            });
            player.die();
            player.respawn();
            eventually(
                    () -> player.act(() -> isThere(player) && near(player, spawn)), "not at the spawn without the bed");
        }
    }

    private static boolean near(TestPlayer player, Location spawn) {
        Location here = player.player().getLocation();
        return Math.hypot(here.getX() - spawn.getX(), here.getZ() - spawn.getZ()) < 5;
    }

    private void closed() throws Exception {
        this.server.space("enable shop");
        eventually(() -> this.server.isUsable("shop"), "no /shop");
        try (TestPlayer player = TestPlayer.joined(this.server, "Haendler")) {
            player.teleport(platform(60));
            eventually(() -> MODE.equals(modes().of(player.player())), "not in the mode");
            command(player, "shop");
            eventually(() -> player.act(player::chat).contains("nur in Space"), "/shop is open");
            if (SpaceServerTest.DATABASE) {
                MoneyService space =
                        JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();
                MoneyService here = space.of(player.id());
                isTrue(here.mode().equals(MODE), "the purse is that of " + here.mode());
                long before = await(space.balance(player.id()));
                await(here.deposit(player.id(), 7, "test"));
                isTrue(await(space.balance(player.id())) == before, "the coins came to Space");
            }
        } finally {
            this.server.space("disable shop");
        }
    }
    // endregion

    // region Weeks
    /** The calendar of the plugin, as it is before the next Monday. */
    private static Object calendar() throws ReflectiveOperationException {
        Object listener = Arrays.stream(PrepareItemCraftEvent.getHandlerList().getRegisteredListeners())
                .map(registered -> (Object) registered.getListener())
                .filter(registered -> registered.getClass().getSimpleName().equals("RandomRecipeListener"))
                .findFirst()
                .orElseThrow();
        return value(value(listener, "recipes"), "calendar");
    }

    private static Object value(Object owner, String name) throws ReflectiveOperationException {
        return field(owner, name).get(owner);
    }

    private static Field field(Object owner, String name) throws ReflectiveOperationException {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private void newWeek() throws Exception {
        Object calendar = calendar();
        Field week = field(calendar, "monday");
        LocalDate monday = (LocalDate) week.get(calendar);
        try (TestPlayer player = TestPlayer.joined(this.server, "Bauer")) {
            Location place = platform(60);
            Block table = place.getBlock().getRelative(1, 0, 0);
            this.server.at(place, () -> {
                table.setType(Material.CRAFTING_TABLE);
                return true;
            });
            player.teleport(place);
            eventually(() -> MODE.equals(modes().of(player.player())), "not in the mode");
            CraftingHand hand = new CraftingHand(player, table);
            Map<Integer, ItemStack> logs = Map.of(5, stack(Material.OAK_LOG, 10));
            Material now = player.act(() -> shown(hand, logs));
            // On Folia the week can turn back while he crafts
            Material before = now;
            for (int tries = 0; before == now && tries < 20; tries++) {
                before = player.act(() -> {
                    week.set(calendar, monday.minusWeeks(1));
                    Material shown = shown(hand, logs);
                    player.forgetPackets();
                    hand.click(CraftingHand.Click.shift(CraftingHand.RESULT));
                    hand.lay(logs);
                    return shown;
                });
            }
            isTrue(before != now, "the same recipes in another week");
            eventually(() -> monday.equals(week.get(calendar)), "the week does not turn");
            eventually(
                    () -> player.act(() -> hand.result().orElseThrow().getType()) == now,
                    "the old result stays in the grid");
            isTrue(player.act(player::chat).contains(NEWS), "nobody tells him");
            player.act(() -> {
                isTrue(hand.discoveries().isEmpty(), "he still knows " + hand.discoveries());
                int laid = hand.player()
                        .getOpenInventory()
                        .getTopInventory()
                        .getItem(5)
                        .getAmount();
                isTrue(laid == 10, laid + " logs in the grid");
                player.forgetPackets();
                return true;
            });
            TimeUnit.SECONDS.sleep(3);
            isTrue(!player.act(player::chat).contains(NEWS), "mixed twice");
            isTrue(player.act(() -> hand.result().orElseThrow().getType()) == now, "other recipes in the same week");
            player.act(() -> {
                hand.clear();
                return true;
            });
        }
    }

    private static Material shown(CraftingHand hand, Map<Integer, ItemStack> grid) throws ReflectiveOperationException {
        hand.clear();
        hand.open(true);
        hand.lay(grid);
        return hand.result().orElseThrow().getType();
    }

    private void hearsLater() throws Exception {
        try (TestPlayer player = TestPlayer.joined(this.server, "Urlauberin")) {
            player.act(() -> {
                player.player()
                        .getPersistentDataContainer()
                        .set(SHUFFLES, PersistentDataType.LIST.strings(), List.of(world().getName() + ":123"));
                return true;
            });
            enter(player);
            eventually(() -> player.act(player::chat).contains(NEWS), "nobody tells her");
            leave(player);
            enter(player);
            eventually(() -> player.act(player::chat).contains("Jedes Rezept ergibt"), "no welcome");
            isTrue(!player.act(player::chat).contains(NEWS + "!"), "she hears it twice");
        }
    }
    // endregion
}
