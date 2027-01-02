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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.configuration.WorldsConfig;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.modes.PlayMode;
import de.datenente.cyberente.modes.PlayModes;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lucky.LuckyItem;
import de.datenente.cyberente.space.lucky.LuckyLook;
import de.datenente.cyberente.space.lucky.LuckyOutcome;
import de.datenente.cyberente.space.lucky.LuckyOutcomes;
import de.datenente.cyberente.space.lucky.Opening;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The Lucky Block islands: way in and out, opening, falling, and that nothing leaves them. */
final class LuckyChecks {

    private static final String WORLD = "test_lucky";
    private static final PlayMode MODE = new PlayMode("lucky_block");
    private static final String SWITCH = Feature.LUCKY_ISLANDS.word();

    /** Around the start island, see StartIsland. */
    private static final int START = 9;

    /** Far away from the start, where the outcomes can rage. */
    private static final int FIELD = 200;

    private static final int FIELD_RADIUS = 6;

    private static final int BRIGHTEST = 15;

    /** The last anvils and lightnings fall after four seconds. */
    private static final long LAST_TASKS_SECONDS = 6;

    private final SpaceServerTest server;

    LuckyChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(String lobby) {
        this.server.check("the Lucky Block islands are off", () -> {
            isTrue(!this.server.isUsable("game lucky"), "/game lucky is there");
            isTrue(SpaceServerTest.extraItems().create("lucky_block").isEmpty(), "can be given");
        });
        this.server.check("the Lucky Block islands are switched on", () -> {
            this.server.space("enable " + SWITCH);
            eventually(() -> this.server.isUsable("game lucky"), "no /game lucky");
            isTrue(SpaceServerTest.extraItems().create("lucky_block").isPresent(), "cannot be given");
        });
        this.server.checkMaking("/worlds makes the Lucky Block islands", () -> {
            this.server.space("enable worlds");
            this.server.answer("worlds generate " + WORLD + " normal LUCKY_ISLANDS");
            eventually(() -> this.server.onServer(() -> world()) != null, "the world is missing");
            this.server.space("disable worlds");
        });
        this.server.check("the start island has four Lucky Blocks, and other islands follow", this::islands);
        this.server.check("the islands are a mode of their own", () -> {
            String name = world().getName();
            isTrue(this.server.onServer(() -> MODE.equals(modes().ofWorld(name))), "in no mode");
            String group = worlds().getWorldGroupKey(name);
            isTrue(group != null && worlds().getWorldGroup(group).equals(List.of(name)), "in " + group);
        });
        this.server.check(
                "Felix stands in the games corner", () -> new GameChecks(this.server).host(lobby, 0, "felix"));
        this.server.check("players come with empty hands and leave without the loot", this::visit);
        this.server.check("Lucky Blocks keep look and light beside each other, nothing else becomes one", this::places);
        this.server.check("a Lucky Block opens, the start island stays", this::opens);
        this.server.check("every outcome happens without an error", this::outcomes);
        this.server.check("who falls comes back to the start", this::falls);
        this.server.check("who dies comes back to the start", this::dies);
        new RoundChecks(this.server).lucky(world());
        this.server.check("there is nothing of Space, and the purse is another one", this::closed);
        this.server.check("nothing opens while the islands are in no mode", this::withoutMode);
        this.server.check("nothing opens after switching it off", () -> {
            this.server.space("disable " + SWITCH);
            eventually(() -> !this.server.isUsable("game lucky"), "still on");
            try (TestPlayer player = visitor("Spaeter")) {
                staysShut(player);
            }
        });
    }

    private static World world() {
        return SpaceServerTest.world(WORLD);
    }

    private static WorldsConfig worlds() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getWorldsConfig();
    }

    private static PlayModes modes() {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getPlayModes();
    }

    private static Location start() {
        return new Location(world(), 0.5, 101, 0.5);
    }

    // region World
    private void islands() throws Exception {
        int lucky = this.server.at(start(), () -> {
            int count = 0;
            for (int x = -START; x <= START; x++) {
                for (int z = -START; z <= START; z++) {
                    if (LuckyItem.isLuckyBlock(world().getBlockAt(x, 101, z))) count++;
                }
            }
            return count;
        });
        isTrue(lucky == 4, lucky + " at the start");
        // The test server has a pack with everything
        eventually(
                () -> this.server.at(start(), () -> isShining(startBlock())), "no light or not the look of the pack");
        Location east = new Location(world(), 20, 100, 0);
        isTrue(count(east, 8) > 0, "no Lucky Block on the next island");
        isTrue(this.server.at(start(), () -> world().getBlockAt(0, 50, 0).isEmpty()), "ground below the islands");
    }

    private int count(Location middle, int radius) throws Exception {
        return this.server.at(middle, () -> {
            int count = 0;
            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (LuckyItem.isLuckyBlock(middle.getBlock().getRelative(x, y, z))) count++;
                    }
                }
            }
            return count;
        });
    }

    /** All blocks of the start island except the Lucky Blocks. */
    private Map<String, Material> startIsland() throws Exception {
        return this.server.at(start(), () -> {
            Map<String, Material> types = new HashMap<>();
            for (int x = -START; x <= START; x++) {
                for (int z = -START; z <= START; z++) {
                    // In the corners the next islands begin, where grass grows
                    if (Math.hypot(x, z) > START) continue;
                    for (int y = 85; y <= 100; y++) types.put(x + "/" + y + "/" + z, world().getType(x, y, z));
                }
            }
            return types;
        });
    }
    // endregion

    // region Coming and going
    private TestPlayer visitor(String name) throws Exception {
        TestPlayer player = TestPlayer.joined(this.server, name);
        player.teleport(start());
        // Folia changes the items up to a second after the world
        eventually(() -> modes().of(player.player()).equals(modes().of(world())), "he still has other items");
        return player;
    }

    private void visit() throws Exception {
        ItemStack own = ItemStack.of(Material.NETHER_STAR);
        ItemStack loot = ItemStack.of(Material.DIAMOND);
        try (TestPlayer player = TestPlayer.joined(this.server, "Glueckspilz")) {
            give(player, own);
            player.act(() -> {
                player.forgetPackets();
                return player.player().performCommand("game lucky");
            });
            eventually(() -> player.player().getWorld().equals(world()), "/game lucky leads nowhere");
            player.teleport(start());
            eventually(() -> has(player, own) == 0, "the own items came along");
            eventually(() -> player.act(player::chat).contains("Lucky-Block-Inseln"), "no welcome");
            give(player, loot);
            player.act(() -> player.player().performCommand("game leave"));
            eventually(() -> !player.player().getWorld().equals(world()), "/game leave leads nowhere");
            player.teleport(player.player().getLocation());
            eventually(() -> has(player, own) == 1, "the own items are gone");
            isTrue(has(player, loot) == 0, "the loot came along");
            player.teleport(start());
            eventually(() -> has(player, loot) == 1, "the loot is gone");
            isTrue(has(player, own) == 0, "the own items came along the second time");
        }
    }

    private static void give(TestPlayer player, ItemStack item) throws Exception {
        player.act(() -> player.player().getInventory().addItem(item));
    }

    private static int has(TestPlayer player, ItemStack item) throws Exception {
        return player.act(() -> player.count(item));
    }

    private void falls() throws Exception {
        try (TestPlayer player = visitor("Faller")) {
            Location edge = start().add(15, 0, 0);
            player.teleport(edge);
            player.act(() ->
                    new PlayerMoveEvent(player.player(), edge, edge.clone().subtract(0, 45, 0)).callEvent());
            eventually(() -> isAtStart(player), "he falls on");
        }
    }

    private void dies() throws Exception {
        try (TestPlayer player = visitor("Pechvogel")) {
            player.die();
            player.respawn();
            eventually(() -> isAtStart(player), "he is in another place");
        }
    }

    private static boolean isAtStart(TestPlayer player) throws Exception {
        return player.act(() -> player.player().getWorld().equals(world())
                && player.player().getLocation().distance(start()) < 3);
    }
    // endregion

    // region Placing
    /** With the look of the pack and the light above it, which another block may have taken. */
    private static boolean isShining(Block block) {
        return block.getType() == Material.RED_MUSHROOM_BLOCK
                && LuckyItem.isLuckyBlock(block)
                && block.getRelative(BlockFace.UP).getLightFromBlocks() == BRIGHTEST;
    }

    private void places() throws Exception {
        Location field = new Location(world(), FIELD + 0.5, 101, FIELD + 0.5);
        ItemStack lucky = new LuckyItem(this.server.texts(), new LuckyLook(() -> true)).create();
        try (TestPlayer player = visitor("Setzer")) {
            this.server.at(field, () -> ground(field.getBlock()));
            player.teleport(field);
            Block first = field.clone().add(2, 0, 0).getBlock();
            Block east = first.getRelative(BlockFace.EAST);
            Block north = first.getRelative(BlockFace.NORTH);
            Block second = first.getRelative(BlockFace.UP);
            Block third = second.getRelative(BlockFace.UP);
            List<Block> all = List.of(first, east, north, second, third);
            for (Block place : all) {
                use(player, lucky, place.getRelative(BlockFace.DOWN));
                eventually(() -> player.act(() -> LuckyItem.isLuckyBlock(place)), "not placed: " + place.getLocation());
            }
            keepLook(player, all);
            for (Block place : List.of(east, north, third)) {
                eventually(() -> player.act(() -> isShining(place)), "no light above " + place.getLocation());
            }
            // Later changes beside them, as by a command or in the build mode
            Block beside = first.getRelative(BlockFace.WEST);
            for (Material material : List.of(Material.RED_MUSHROOM_BLOCK, Material.STONE, Material.AIR)) {
                player.act(() -> {
                    beside.setType(material);
                    return true;
                });
                keepLook(player, all);
            }
            Block lid = east.getRelative(BlockFace.UP);
            use(player, ItemStack.of(Material.STONE), east);
            isTrue(player.act(() -> lid.getType() == Material.STONE), "nothing can be put on one");
            player.act(() -> player.player().breakBlock(lid));
            eventually(() -> player.act(() -> isShining(east)), "its light does not come back");
            Block other = first.getRelative(-1, 0, 2);
            for (Material ordinary : List.of(Material.RED_MUSHROOM_BLOCK, Material.OCHRE_FROGLIGHT)) {
                use(player, ItemStack.of(ordinary), other.getRelative(BlockFace.DOWN));
                isTrue(player.act(other::isEmpty), ordinary + " can be placed");
            }
            player.act(() -> player.player().breakBlock(third));
            // What comes out may already stand there
            isTrue(player.act(() -> third.getRelative(BlockFace.UP).getType() != Material.LIGHT), "its light stays");
            eventually(() -> player.act(() -> isShining(second) || isPrize(third)), "no light above the one below");
            keepLook(player, List.of(first, east, north, second));
        } finally {
            TimeUnit.SECONDS.sleep(LAST_TASKS_SECONDS);
            this.server.at(field, () -> ground(field.getBlock()));
            clean(field);
        }
    }

    /** Some open to a block that stands in their place: then there is no room for light. */
    private static boolean isPrize(Block opened) {
        return !opened.isEmpty() && opened.getType() != Material.LIGHT;
    }

    /** What takes the look away does so at once, so there is nothing to wait for. */
    private static void keepLook(TestPlayer player, List<Block> blocks) throws Exception {
        List<String> lost = player.act(() -> blocks.stream()
                .filter(block -> !LuckyItem.isLuckyBlock(block))
                .map(block -> block.getLocation().toVector() + " "
                        + block.getBlockData().getAsString())
                .toList());
        isTrue(lost.isEmpty(), "they lost their look: " + lost);
    }

    private static void use(TestPlayer player, ItemStack item, Block ground) throws Exception {
        player.act(() -> {
            player.player().getInventory().setItemInMainHand(item.clone());
            player.rightClick(ground);
            return true;
        });
    }
    // endregion

    // region Opening
    private static Block startBlock() {
        return world().getBlockAt(5, 101, 0);
    }

    private void opens() throws Exception {
        Map<String, Material> before = startIsland();
        try (TestPlayer player = visitor("Oeffner")) {
            fillStart();
            player.act(() -> {
                isTrue(!player.player().breakBlock(world().getBlockAt(0, 100, 0)), "the ground breaks");
                isTrue(player.player().breakBlock(startBlock()), "it does not open");
                return true;
            });
            isTrue(player.act(() -> startBlock().isEmpty()), "it is still there");
            eventually(
                    () -> player.act(() -> !startBlock()
                                    .getLocation()
                                    .getNearbyEntitiesByType(Item.class, 8)
                                    .isEmpty()
                            || !player.player().getInventory().isEmpty()),
                    "nothing to build with");
            player.act(() -> world().createExplosion(start().add(0, 0, 4), 6, true, true));
            isUnharmed(before);
        }
        clean(start());
    }

    private void isUnharmed(Map<String, Material> before) throws Exception {
        List<String> changed = startIsland().entrySet().stream()
                // A bridge out of a Lucky Block begins right beside the island
                .filter(block -> !before.get(block.getKey()).isAir())
                .filter(block -> block.getValue() != before.get(block.getKey()))
                .map(block -> block.getKey() + ": " + before.get(block.getKey()) + " is " + block.getValue())
                .toList();
        isTrue(changed.isEmpty(), "the start island is damaged: " + changed);
    }

    private void fillStart() throws Exception {
        this.server.at(start(), () -> {
            startBlock().setType(LuckyItem.BLOCK);
            return true;
        });
    }

    private void outcomes() throws Exception {
        Map<String, Material> before = startIsland();
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this.server);
        LuckyItem item = new LuckyItem(this.server.texts(), new LuckyLook(() -> true));
        Location field = new Location(world(), FIELD + 0.5, 101, FIELD + 0.5);
        try (TestPlayer player = visitor("Tester")) {
            for (LuckyOutcome outcome : LuckyOutcomes.all()) {
                this.server.at(field, () -> ground(field.getBlock()));
                player.teleport(field);
                player.act(() -> {
                    Block block = field.getBlock().getRelative(2, 0, 0);
                    outcome.effect().apply(new Opening(player.player(), block, new Random(1), item, scheduler));
                    return true;
                });
            }
            TimeUnit.SECONDS.sleep(LAST_TASKS_SECONDS);
        } finally {
            clean(field);
            scheduler.shutdown();
        }
        isUnharmed(before);
    }

    private static boolean ground(Block middle) {
        for (int x = -FIELD_RADIUS; x <= FIELD_RADIUS; x++) {
            for (int z = -FIELD_RADIUS; z <= FIELD_RADIUS; z++) {
                middle.getRelative(x, -1, z).setType(Material.STONE);
                for (int y = 0; y < 5; y++) middle.getRelative(x, y, z).setType(Material.AIR);
            }
        }
        return true;
    }

    private void clean(Location place) throws Exception {
        this.server.at(place, () -> {
            place.getNearbyEntities(40, 60, 40).stream()
                    .filter(entity -> !(entity instanceof Player))
                    .forEach(Entity::remove);
            return true;
        });
    }

    private void withoutMode() throws Exception {
        String lucky = world().getName();
        String group = worlds().getWorldGroupKey(lucky);
        this.server.onServer(() -> {
            worlds().removeWorldGroup(group, lucky);
            return true;
        });
        try (TestPlayer player = visitor("Teiler")) {
            staysShut(player);
        } finally {
            this.server.onServer(() -> {
                worlds().addWorldGroup(group, lucky);
                return true;
            });
        }
    }

    private void staysShut(TestPlayer player) throws Exception {
        fillStart();
        player.act(() -> {
            isTrue(!player.player().breakBlock(startBlock()), "it opens");
            isTrue(LuckyItem.isLuckyBlock(startBlock()), "it is gone");
            return true;
        });
    }
    // endregion

    private void closed() throws Exception {
        this.server.space("enable shop");
        eventually(() -> this.server.isUsable("shop"), "no /shop");
        try (TestPlayer player = visitor("Haendler")) {
            eventually(() -> MODE.equals(modes().of(player.player())), "not in the mode");
            player.act(() -> {
                player.forgetPackets();
                return player.player().performCommand("shop");
            });
            eventually(() -> player.act(player::chat).contains("nur in Space"), "/shop is open");
            if (SpaceServerTest.DATABASE) ownCoins(player.player().getUniqueId());
        } finally {
            this.server.space("disable shop");
        }
    }

    private static void ownCoins(UUID player) throws Exception {
        MoneyService space =
                JavaPlugin.getPlugin(CyberEnteCore.class).getMoney().orElseThrow();
        MoneyService here = space.of(player);
        isTrue(here.mode().equals(MODE), "the purse is that of " + here.mode());
        long before = await(space.balance(player));
        long own = await(here.balance(player));
        await(here.deposit(player, 7, "test"));
        isTrue(await(here.balance(player)) == own + 7, "nothing paid");
        isTrue(await(space.balance(player)) == before, "the coins came to Space");
    }
}
