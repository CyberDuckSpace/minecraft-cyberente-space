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

import static de.datenente.cyberente.servertest.ServerTestPlugin.DATABASE;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.space.bases.BaseGrid;
import de.datenente.cyberente.space.bases.BaseKind;
import de.datenente.cyberente.space.moon.air.AirBlock;
import de.datenente.cyberente.space.moon.station.RoomAir;
import de.datenente.cyberente.space.moon.station.RoomAir.Breath;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.block.Sign;
import org.bukkit.block.TileState;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The wings of the main stations, side bases and broken bases. */
final class BaseChecks {

    static final String NEW_WORLD = "test_bases";
    private static final NamespacedKey SMALL_BASES = key("small_bases");
    private static final int RADIUS = 16;

    /** So far a base may be from its first place. */
    private static final int SHIFT = 24;

    /** Four of five spots get a base. */
    private static final int MAX_SPOTS = 6;

    /** The bases before it in the queue come first. */
    private static final int SPOT_SECONDS = 15;

    /** Chunks are generated for it, that takes a while. */
    private static final long PATIENCE_SECONDS = 120;

    /** See StationWing: the doors of the two wings of the moon station, with the pad in the east. */
    private static final int WEST_GATE = -39;

    private static final int NORTH_GATE = -42;

    /** See StationMarker.Version. */
    private static final int SMALL = 2;

    private final SpaceServerTest server;
    private final RoomAir air = new RoomAir(() -> true);

    BaseChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** What the world remembers of a side base. */
    private record Side(World world, String name, int x, int floor, int z, boolean isDone) {

        Location at(int dx, int dy, int dz) {
            return new Location(this.world, this.x + dx, this.floor + dy, this.z + dz);
        }
    }

    static NamespacedKey key(String name) {
        return new NamespacedKey("cyberente", name);
    }

    // region Finished stations
    /** Stations that were finished before the switch, with a block of a player where a wing should stand. */
    void stations(String moon, String mars) {
        this.server.check("without the switch there are no wings and no small bases", () -> {
            isTrue(SpaceServerTest.config().contains("\"bases\": false"), "it is on");
            for (String world : List.of(moon, mars)) {
                for (String wing : List.of("wing_supply", "wing_science", "wing_living", "wing_operations")) {
                    isTrue(mark(world, wing) == null, wing + " in " + world);
                }
                World found = world(world);
                isTrue(
                        this.server.onServer(
                                () -> !found.getPersistentDataContainer().has(SMALL_BASES)),
                        "bases in " + world);
            }
        });
        this.server.check("a station that an older version began is finished as a small one", () -> {
            create();
            beginSmall();
            this.server.built(() -> isDone(NEW_WORLD, "moon_station"), "no station");
            int[] station = mark(NEW_WORLD, "moon_station");
            isTrue(station[station.length - 1] == SMALL, "another version: " + station[station.length - 1]);
            Location crystals = new Location(world(NEW_WORLD), station[0] + 31, station[1] + 2, station[2] - 28);
            load(crystals);
            isTrue(type(crystals) != Material.AMETHYST_BLOCK, "there is a dome of the large one");
            this.server.built(() -> isDone(NEW_WORLD, "landing_pad"), "no pad");
        });
        this.server.check("small stations get their wings, but not where players have built", () -> {
            String old = NEW_WORLD;
            int[] station = mark(old, "moon_station");
            Location house = new Location(world(old), station[0] + 5, station[1] + 3, station[2] - 60);
            load(house);
            this.server.at(house, () -> {
                house.getBlock().setType(Material.BRICKS);
                // What becomes of the grass under the wall of the greenhouse
                house.getWorld()
                        .getBlockAt(station[0] - 2, station[1], station[2] - 41)
                        .setType(Material.DIRT);
                return true;
            });
            this.server.space("enable bases");
            this.server.built(() -> isDone(old, "wing_supply"), "no first wing on the moon");
            Location gate = new Location(world(old), station[0], station[1] + 1, station[2] + NORTH_GATE);
            isTrue(mark(old, "wing_science") == null, "a wing on the house");
            isTrue(type(house) == Material.BRICKS, "the house is gone");
            isTrue(type(gate) != Material.IRON_DOOR, "a door to nowhere");

            this.server.at(house, () -> {
                house.getBlock().setType(Material.AIR);
                return true;
            });
            this.server.space("disable bases");
            this.server.space("enable bases");
            this.server.built(() -> isDone(old, "wing_science"), "no second wing");
            isTrue(type(gate) == Material.IRON_DOOR, "no door");
            isTrue(mark(moon, "wing_supply") == null, "the large station grew");
        });
        this.server.check("the large stations work with their lasers and signs", () -> {
            int[] station = mark(moon, "moon_station");
            works(new Location(world(moon), station[0] + 17, station[1] + 14, station[2] + 17));
            works(new Location(world(moon), station[0] - 25, station[1] + 14, station[2] - 28));
            reads(new Location(world(moon), station[0] - 31, station[1] + 4, station[2] + 7), "Sternwarte");
            int[] fortress = mark(mars, "landing_pad");
            for (int x : new int[] {-18, 18}) {
                works(new Location(world(mars), fortress[0] + x, fortress[1] + 14, fortress[2] + 26));
            }
            reads(new Location(world(mars), fortress[0] + 26, fortress[1] + 5, fortress[2] + 11), "Marsfestung");
            Location gate = new Location(world(mars), fortress[0] + 26, fortress[1] + 1, fortress[2] + 12);
            isTrue(type(gate) == Material.CRIMSON_FENCE_GATE && isProtected(gate), "no gate");
        });
        this.server.check("every room of the large stations has air", () -> {
            wings(moon);
            for (int[] room : new int[][] {{28, -28}, {31, -14}, {-31, 14}, {-34, 31}}) {
                breathes(world(moon), mark(moon, "moon_station"), room[0], room[1]);
            }
            int[] middle = mark(mars, "landing_pad");
            // See MarsFortress: south of the dome, and on both sides of that
            int[][] rooms = {
                {3, 47}, {0, 64}, {20, 44}, {-20, 44}, {-38, 47}, {-41, 24}, {-41, 64}, {-61, 44}, {41, 24}, {41, 64},
                {61, 44}
            };
            for (int[] room : rooms) breathes(world(mars), middle, room[0], room[1]);
        });
        this.server.check("the wings are protected", () -> {
            int[] station = mark(moon, "moon_station");
            isTrue(isProtected(new Location(world(moon), station[0] - 53, station[1], station[2])), "the moon");
            int[] small = mark(mars, "landing_pad");
            isTrue(isProtected(new Location(world(mars), small[0], small[1], small[2] + 64)), "Mars");
        });
        this.server.check("side bases are built on moon and Mars", () -> {
            for (String world : List.of(moon, mars)) {
                this.server.built(() -> sides(world(world)).stream().anyMatch(Side::isDone), "none in " + world);
                works(sides(world(world)).getFirst());
            }
            isTrue(!names(world(moon)).equals(names(world(mars))), "the same names");
        });
        this.server.check(
                "the warp to a side base waits for somebody who finds it",
                () -> isTrue(
                        SpaceServerTest.warps().find("base_aurora").isEmpty()
                                && SpaceServerTest.warps().find("base_olympus").isEmpty(),
                        "it is there already"));
    }

    private void works(Location laser) throws Exception {
        load(laser);
        isTrue(
                this.server.at(
                        laser,
                        () -> laser.getBlock().getState(false) instanceof TileState state
                                && state.getPersistentDataContainer().has(key("moon_laser"))),
                "no laser at " + laser);
    }

    private void reads(Location sign, String text) throws Exception {
        load(sign);
        String found = this.server.at(
                sign,
                () -> sign.getBlock().getState() instanceof Sign written
                        ? written.getSide(org.bukkit.block.sign.Side.FRONT).lines().stream()
                                .map(PlainTextComponentSerializer.plainText()::serialize)
                                .collect(Collectors.joining(" "))
                        : "no sign");
        isTrue(found.contains(text), found);
    }

    /**
     * As if the server had stopped while an older version built the station of the new world. On Folia the world is there from
     * the start, so this comes before the station is switched on.
     */
    void beginSmall() throws Exception {
        World world = world(NEW_WORLD);
        Location spawn = this.server.onServer(world::getSpawnLocation);
        load(spawn);
        int floor = this.server.at(spawn, () -> world.getHighestBlockYAt(spawn));
        this.server.onServer(() -> {
            if (world.getPersistentDataContainer().has(key("moon_station"))) return false;
            int[] mark = {spawn.getBlockX(), floor, spawn.getBlockZ(), 1, 0};
            world.getPersistentDataContainer().set(key("moon_station"), PersistentDataType.INTEGER_ARRAY, mark);
            return true;
        });
    }

    /** After {@link #stations}: the menus of the moon station and of a side base that nobody has visited. */
    void menus(String moon) {
        new BaseMenuChecks(this.server).stations(new BaseMenuChecks.Moon() {
            @Override
            public Location station() throws Exception {
                int[] middle = mark(moon, "moon_station");
                return new Location(world(moon), middle[0] + 0.5, middle[1] + 1, middle[2] + 0.5);
            }

            @Override
            public String sideName() throws Exception {
                return side().name().toLowerCase(Locale.ROOT);
            }

            @Override
            public Location sideBase() throws Exception {
                return side().at(0, 1, 0).add(0.5, 0, 0.5);
            }

            private Side side() throws Exception {
                return sides(world(moon)).stream()
                        .filter(Side::isDone)
                        .findFirst()
                        .orElseThrow();
            }
        });
    }

    private void wings(String moon) throws Exception {
        int[] middle = mark(moon, "moon_station");
        int[][] rooms = {{-50, 3}, {-53, 20}, {-53, -20}, {-73, 2}, {3, -53}, {20, -56}, {-20, -56}, {2, -76}};
        for (int[] room : rooms) breathes(world(moon), middle, room[0], room[1]);
        Location west = new Location(world(moon), middle[0] + WEST_GATE, middle[1] + 1, middle[2]);
        isTrue(type(west) == Material.IRON_DOOR, "no door in the west");
    }

    /** How many side bases stand in a world. */
    int finished(String world) throws Exception {
        return (int) sides(world(world)).stream().filter(Side::isDone).count();
    }

    /** After something has been added to them. */
    void stillWork(String world) throws Exception {
        works(sides(world(world)).getFirst());
    }

    /** Protected, with air, storage and loot. */
    private void works(Side base) throws Exception {
        isTrue(isProtected(base.at(0, 0, 0)) && isProtected(base.at(0, 0, 30)), "not protected");
        // On one side there may be another base, but not on both
        isTrue(!isProtected(base.at(0, 0, 80)) || !isProtected(base.at(0, 0, -80)), "far away is protected as well");
        Block generator = only(base, AirBlock.GENERATOR);
        isTrue(
                count(base, Material.CHEST) == 1
                        && count(base, Material.TRAPPED_CHEST) == 1
                        && count(base, Material.ENDER_CHEST) == 1,
                "no storage");
        for (Material type : List.of(Material.CHEST, Material.ENDER_CHEST)) {
            BaseStorageChecks.isAssigned(this.server, only(base, type).getLocation());
        }
        Block barrel = only(base, Material.BARREL);
        isTrue(this.server.at(barrel.getLocation(), () -> ((Barrel) barrel.getState(false)).hasLootTable()), "no loot");
        this.server.at(generator.getLocation(), () -> {
            around(generator.getLocation());
            ensure(AirBlock.isGenerator(generator), "a plain crafter");
            Breath breath = this.air.breathe(
                    UUID.randomUUID(),
                    generator.getLocation().toCenterLocation().add(0, 1, 0));
            ensure(breath == Breath.AIR, "no air: " + breath);
            return true;
        });
    }
    // endregion

    // region New world
    /** It is there since {@link #stations}. */
    void newWorld() {
        this.server.check("the other moon gets its wings and side bases", () -> {
            create();
            for (String part : List.of("moon_station", "landing_pad", "wing_supply", "wing_science")) {
                this.server.built(() -> isDone(NEW_WORLD, part), "no " + part);
            }
            wings(NEW_WORLD);
            this.server.built(
                    () -> sides(world(NEW_WORLD)).stream().filter(Side::isDone).count() >= 3,
                    "only " + sides(world(NEW_WORLD)));
        });
        this.server.check("a broken base has loot and is not protected", () -> broken(false));
        if (DATABASE) this.server.check("a chest of a broken base gives a Space Coin once", () -> broken(true));
        this.server.checkMaking("the side bases are still known when the world comes back", () -> {
            List<Side> before = sides(world(NEW_WORLD));
            this.server.onServer(() -> this.server.getServer().unloadWorld(NEW_WORLD, true));
            create();
            patiently(() -> isProtected(sides(world(NEW_WORLD)).getFirst().at(0, 0, 0)), "not protected any more");
            isTrue(
                    sides(world(NEW_WORLD)).stream()
                            .map(Side::name)
                            .toList()
                            .equals(before.stream().map(Side::name).toList()),
                    "others: " + sides(world(NEW_WORLD)));
        });
        this.server.check("without the switch new land stays empty", () -> {
            this.server.space("disable bases");
            int before = sides(world(NEW_WORLD)).size();
            BaseGrid.Spot spot = spot(BaseKind.BROKEN, 2 * MAX_SPOTS);
            load(new Location(world(NEW_WORLD), spot.x(), 100, spot.z()));
            Thread.sleep(3_000);
            // Other chests belong to natural structures of the moon
            for (Block chest : chests(spot)) isTrue(!has(chest, "loot_coins"), "a base");
            isTrue(sides(world(NEW_WORLD)).size() == before, "a new side base");
            isTrue(isProtected(sides(world(NEW_WORLD)).getFirst().at(0, 0, 0)), "the old ones are not protected");
        });
    }

    /** On Folia it is there from the start and gets everything with its switch, like the other moon. */
    private void create() throws Exception {
        if (SpaceServerTest.FOLIA) return;
        World world = this.server.onServer(
                () -> this.server.getServer().createWorld(new WorldCreator(NEW_WORLD).generator("CyberEnte:MOON")));
        isTrue(world != null, "no world");
    }

    private void broken(boolean withCoins) throws Exception {
        if (withCoins) {
            isTrue(JavaPlugin.getPlugin(CyberEnteCore.class).getCoins().isPresent(), "coins are off");
        }
        Block chest = coinChest(withCoins ? MAX_SPOTS : 0);
        Location place = chest.getLocation();
        isTrue(!isProtected(place), "protected");
        isTrue(this.server.at(place, () -> ((Chest) chest.getState(false)).hasLootTable()), "no loot");
        // Opens it as a player would
        fill(chest);
        if (!withCoins) return;
        patiently(() -> coins(chest) == 1, "no coin");
        this.server.at(place, () -> {
            Chest again = (Chest) chest.getState();
            again.setLootTable(LootTables.SIMPLE_DUNGEON.getLootTable());
            return again.update();
        });
        fill(chest);
        Thread.sleep(2_000);
        isTrue(coins(chest) == 1, "money out of nothing: " + coins(chest));
    }

    /**
     * Of the first broken base from this spot on: where the ground is too steep there is none. Hills differ from world to
     * world.
     */
    private Block coinChest(int first) throws Exception {
        for (int index = first; index < first + MAX_SPOTS; index++) {
            BaseGrid.Spot spot = spot(BaseKind.BROKEN, index);
            load(new Location(world(NEW_WORLD), spot.x(), 100, spot.z()));
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SPOT_SECONDS);
            while (System.nanoTime() < end) {
                for (Block chest : chests(spot)) if (has(chest, "loot_coins")) return chest;
                Thread.sleep(500);
            }
        }
        throw new AssertionError("no chest with coins at " + MAX_SPOTS + " spots");
    }

    /** A hopper below takes something out: then the chest is filled. */
    private void fill(Block chest) throws Exception {
        // Hoppers only work where the world is awake
        this.server.onServer(() -> {
            chest.getWorld().setChunkForceLoaded(chest.getX() >> 4, chest.getZ() >> 4, true);
            return true;
        });
        this.server.at(chest.getLocation(), () -> {
            chest.getRelative(0, -1, 0).setType(Material.HOPPER);
            return true;
        });
        patiently(
                () -> this.server.at(chest.getLocation(), () -> !((Chest) chest.getState(false)).hasLootTable()),
                "nobody opens the chest");
    }

    /** In the chest, in the hopper below and on the ground. */
    private int coins(Block chest) throws Exception {
        return this.server.at(chest.getLocation(), () -> {
            int coins = 0;
            for (Block block : List.of(chest, chest.getRelative(0, -1, 0))) {
                BlockState state = block.getState(false);
                if (state instanceof Container container) {
                    coins += (int) Arrays.stream(container.getInventory().getContents())
                            .filter(BaseChecks::isCoin)
                            .count();
                }
            }
            return coins
                    + (int) chest.getWorld().getNearbyEntities(chest.getLocation(), 4, 4, 4).stream()
                            .filter(entity -> entity instanceof Item item && isCoin(item.getItemStack()))
                            .count();
        });
    }

    private static boolean isCoin(ItemStack item) {
        return item != null
                && !item.isEmpty()
                && item.getPersistentDataContainer().getKeys().stream()
                        .anyMatch(key -> key.getKey().contains("coin"));
    }

    /** One that nobody has seen, outside of the land around the first side bases. */
    private BaseGrid.Spot spot(BaseKind kind, int index) throws Exception {
        World world = world(NEW_WORLD);
        return this.server.onServer(() -> {
            Location spawn = world.getSpawnLocation();
            BaseGrid grid = new BaseGrid(world.getSeed(), spawn.getBlockX(), spawn.getBlockZ());
            int found = 0;
            for (int cell = 10; cell < 80; cell++) {
                BaseGrid.Spot spot = grid.inCell(cell, 10).orElse(null);
                if (spot != null && spot.kind() == kind && found++ == index) return spot;
            }
            throw new IllegalStateException("no spot");
        });
    }

    private List<Block> chests(BaseGrid.Spot spot) throws Exception {
        int reach = RADIUS + SHIFT;
        return blocks(new Location(world(NEW_WORLD), spot.x(), 0, spot.z()), reach, Material.CHEST);
    }
    // endregion

    // region World
    World world(String name) throws Exception {
        return Objects.requireNonNull(this.server.onServer(() -> SpaceServerTest.world(name)), name);
    }

    int[] mark(String name, String key) throws Exception {
        World world = world(name);
        return this.server.onServer(
                () -> world.getPersistentDataContainer().get(key(key), PersistentDataType.INTEGER_ARRAY));
    }

    boolean isDone(String world, String key) throws Exception {
        int[] mark = mark(world, key);
        return mark != null && mark[4] > 0;
    }

    /** How many finished side bases have a pad: a ring of yellow around a lamp in front of the door. */
    int sidePads(String name) throws Exception {
        int pads = 0;
        for (Side base : sides(world(name))) {
            if (base.isDone() && hasPad(base)) pads++;
        }
        return pads;
    }

    private boolean hasPad(Side base) throws Exception {
        Location middle = base.at(0, 0, 0);
        load(middle);
        return this.server.at(middle, () -> {
            around(middle);
            for (int away = 12; away <= 30; away++) {
                for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (isPad(base.at(way[0] * away, 0, way[1] * away).getBlock())) return true;
                }
            }
            return false;
        });
    }

    /** The ring has its yellow beside the lamps, see SmallPad. */
    private static boolean isPad(Block middle) {
        return middle.getType() == Material.SEA_LANTERN
                && middle.getRelative(6, 0, 0).getType() == Material.SEA_LANTERN
                && middle.getRelative(-6, 0, 0).getType() == Material.SEA_LANTERN
                && middle.getRelative(5, 0, 2).getType() == Material.YELLOW_CONCRETE;
    }

    /** As the registry saves them. */
    private List<Side> sides(World world) throws Exception {
        return this.server.onServer(() -> world
                .getPersistentDataContainer()
                .getOrDefault(SMALL_BASES, PersistentDataType.LIST.dataContainers(), List.of())
                .stream()
                .filter(base -> "SIDE".equals(base.get(key("kind"), PersistentDataType.STRING)))
                .map(base -> side(world, base))
                .toList());
    }

    private static Side side(World world, PersistentDataContainer base) {
        int[] numbers = base.get(key("numbers"), PersistentDataType.INTEGER_ARRAY);
        String name = base.get(key("name"), PersistentDataType.STRING);
        return new Side(world, name, numbers[0], numbers[1], numbers[2], numbers[4] == 1);
    }

    private List<String> names(World world) throws Exception {
        return sides(world).stream().map(Side::name).toList();
    }

    private void breathes(World world, int[] middle, int x, int z) throws Exception {
        Location eyes = new Location(world, middle[0] + x + 0.5, middle[1] + 2.5, middle[2] + z + 0.5);
        load(eyes);
        this.server.at(eyes, () -> {
            around(eyes);
            around(new Location(world, middle[0], middle[1], middle[2]));
            this.air.changed();
            Breath breath = this.air.breathe(UUID.randomUUID(), eyes);
            ensure(breath == Breath.AIR, world.getName() + " " + x + " " + z + ": " + breath);
            return true;
        });
    }

    /** On the server: it hands on only exceptions to the thread of the checks. */
    private static void ensure(boolean condition, String otherwise) {
        if (!condition) throw new IllegalStateException(otherwise);
    }

    /** On Paper, where everything is one region. */
    private static void around(Location middle) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                middle.getWorld()
                        .getChunkAt((middle.getBlockX() >> 4) + dx, (middle.getBlockZ() >> 4) + dz)
                        .load();
            }
        }
    }

    /** Fire is one of the things that cannot harm a protected block. */
    boolean isProtected(Location place) throws Exception {
        load(place);
        return this.server.at(place, () -> {
            BlockBurnEvent event = new BlockBurnEvent(place.getBlock(), null);
            this.server.getServer().getPluginManager().callEvent(event);
            return event.isCancelled();
        });
    }

    private Block only(Side base, Material type) throws Exception {
        List<Block> found = blocks(base.at(0, 0, 0), RADIUS, type);
        isTrue(found.size() == 1, found.size() + " of " + type);
        return found.getFirst();
    }

    private int count(Side base, Material type) throws Exception {
        return blocks(base.at(0, 0, 0), RADIUS, type).size();
    }

    /** Blocks with a state of their own around a place. */
    private List<Block> blocks(Location middle, int reach, Material type) throws Exception {
        load(middle);
        return this.server.at(middle, () -> {
            World world = middle.getWorld();
            List<Block> found = new ArrayList<>();
            for (int x = (middle.getBlockX() - reach) >> 4; x <= (middle.getBlockX() + reach) >> 4; x++) {
                for (int z = (middle.getBlockZ() - reach) >> 4; z <= (middle.getBlockZ() + reach) >> 4; z++) {
                    Chunk chunk = world.getChunkAt(x, z);
                    for (BlockState state : chunk.getTileEntities()) {
                        if (state.getType() == type
                                && Math.abs(state.getX() - middle.getBlockX()) <= reach
                                && Math.abs(state.getZ() - middle.getBlockZ()) <= reach) found.add(state.getBlock());
                    }
                }
            }
            return found;
        });
    }

    private boolean has(Block block, String key) {
        try {
            return this.server.at(
                    block.getLocation(),
                    () -> ((Chest) block.getState(false))
                            .getPersistentDataContainer()
                            .has(key(key)));
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    Material type(Location place) throws Exception {
        load(place);
        return this.server.at(place, () -> place.getBlock().getType());
    }

    private static void load(Location place) throws Exception {
        CompletableFuture<Chunk> chunk = place.getWorld().getChunkAtAsync(place);
        chunk.get(PATIENCE_SECONDS, TimeUnit.SECONDS);
    }

    static void patiently(Callable<Boolean> condition, String otherwise) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(PATIENCE_SECONDS);
        while (!condition.call()) {
            isTrue(System.nanoTime() < end, otherwise);
            Thread.sleep(200);
        }
    }
    // endregion
}
