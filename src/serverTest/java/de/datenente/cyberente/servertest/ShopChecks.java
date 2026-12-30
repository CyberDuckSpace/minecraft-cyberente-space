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
import static de.datenente.cyberente.servertest.SpaceServerTest.nearby;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.shop.SalesBook;
import de.datenente.cyberente.space.shop.SalesDatabase;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** {@code /shop} and the figures of Nova. */
final class ShopChecks {

    /** Of the NPCs in the stations: the job, and the place in the format of Core. */
    private static final NamespacedKey NPC = new NamespacedKey("cyberente", "station_npc");

    private static final NamespacedKey NPC_PLACE = new NamespacedKey("cyberente", "network_npc_place");

    /** Of the NPCs of Core, and of a figure in the place of one. */
    private static final NamespacedKey CORE_NPC = new NamespacedKey("cyberente", "npc");

    private static final NamespacedKey CORE_STAND_IN = new NamespacedKey("cyberente", "npc_stand_in");

    private static final int[] LOBBY_MIDDLE = {0, 100, 0};

    /** One with the skin of the pack and one without. */
    private static final int FIGURES = 2;

    /** At the same time. */
    private static final int SALES = 20;

    private static final int LOAD_TRIES = 12;
    private static final long LOAD_PAUSE_MILLIS = 200;

    private final SpaceServerTest server;

    ShopChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** Nova where an admin has placed her, as saved with the world; switches the shop on and off. */
    void placed() {
        World world = this.server.getServer().getWorlds().getFirst();
        Location place = new Location(world, 8.5, 200, 24.5);
        this.server.check("/shop is off", () -> isTrue(!this.server.isUsable("shop"), "usable"));
        this.server.check("the shop is written and has no mistakes", () -> {
            Path folder =
                    JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(Files.readString(folder.resolve("shop.json")).contains("ship_scout"), "shop.json is not complete");
            isTrue(!Files.readString(Path.of("logs/latest.log")).contains("shop.json: "), "a bundled mistake");
        });
        this.server.check("/shop is switched on", () -> {
            this.server.space("enable shop");
            eventually(() -> this.server.isUsable("shop"), "still off");
        });
        this.server.check("the bundled prices are taken over, and the old file is kept", this::reset);
        this.server.check("all of our items with an own look have a picture for the menus", this::pictures);
        this.server.check("a Nova of /shop npc becomes an NPC of Core with a figure for each kind of player", () -> {
            this.server.onServer(() -> {
                world.setChunkForceLoaded(0, 1, true);
                return true;
            });
            this.server.at(
                    place,
                    () -> world.spawn(place, Mannequin.class, nova -> {
                        nova.getPersistentDataContainer().set(NPC, PersistentDataType.STRING, "nova");
                        nova.getPersistentDataContainer()
                                .set(
                                        NPC_PLACE,
                                        PersistentDataType.LIST.doubles(),
                                        List.of(place.x(), place.y(), place.z()));
                    }));
            placedNovas(place, FIGURES);
            this.server.at(place, () -> {
                for (Mannequin nova : nearby(place, Mannequin.class)) {
                    figure(nova);
                    isTrue(!nova.getPersistentDataContainer().has(NPC), "still has the old mark");
                }
                return true;
            });
        });
        this.server.check("the second figure goes with the first one", () -> {
            this.server.at(place, () -> {
                nearby(place, Mannequin.class).stream()
                        .filter(Entity::isVisibleByDefault)
                        .forEach(Entity::remove);
                return true;
            });
            placedNovas(place, 0);
        });
        this.server.check("the shop is switched off", () -> {
            this.server.space("disable shop");
            eventually(() -> !this.server.isUsable("shop"), "still on");
        });
    }

    /** Two servers with the same database: no sale counts twice and nobody earns more than allowed. */
    void database(TradeWorld world) {
        LocalDate day = LocalDate.of(2026, 12, 29);
        SalesDatabase a = new SalesDatabase(() -> world.database, TradeWorld.SCOPE);
        SalesDatabase b = new SalesDatabase(() -> world.database, TradeWorld.SCOPE);
        this.server.check("a sale is written down once, also from two servers at the same time", () -> {
            UUID player = world.player(0);
            String key = "test:" + UUID.randomUUID();
            List<CompletableFuture<SalesBook.Entry>> tries = new ArrayList<>();
            for (int i = 0; i < SALES; i++) tries.add((i % 2 == 0 ? a : b).reserve(player, day, 10, key, 200));
            for (SalesBook.Entry entry : TradeWorld.awaitAll(tries)) isTrue(entry.isAccepted(), "refused");
            TradeWorld.is(10, a.earned(player, day).get(), "earned");
        });
        this.server.check("two servers together do not pass the limit of a day", () -> {
            UUID player = world.player(0);
            List<CompletableFuture<SalesBook.Entry>> tries = new ArrayList<>();
            for (int i = 0; i < SALES; i++) {
                tries.add((i % 2 == 0 ? a : b).reserve(player, day, 30, "test:" + UUID.randomUUID(), 200));
            }
            long accepted = TradeWorld.awaitAll(tries).stream()
                    .filter(SalesBook.Entry::isAccepted)
                    .count();
            TradeWorld.is(6, accepted, "accepted");
            TradeWorld.is(180, b.earned(player, day).get(), "earned");
            TradeWorld.is(0, b.earned(player, day.plusDays(1)).get(), "earned on the next day");
        });
        this.server.check("a sale that is taken back stays refused", () -> {
            UUID player = world.player(0);
            String key = "test:" + UUID.randomUUID();
            isTrue(a.reserve(player, day, 50, key, 200).get().isAccepted(), "refused");
            TradeWorld.awaitAll(List.of(a.takeBack(key), b.takeBack(key), a.takeBack(key)));
            TradeWorld.is(0, a.earned(player, day).get(), "earned");
            isTrue(!b.reserve(player, day, 50, key, 200).get().isAccepted(), "accepted again");
        });
    }

    /** From the console. The own price has to be gone at once and to stay in the copy. */
    private void reset() throws Exception {
        Path folder = JavaPlugin.getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
        Path file = folder.resolve("shop.json");
        String own = Files.readString(file).replace("\"price\": 10000", "\"price\": 9999");
        Files.writeString(file, own);
        console("shop admin reset");
        isTrue(Files.readString(file).equals(own), "changed without a confirmation");
        console("shop admin reset confirm");
        eventually(() -> Files.readString(file).contains("\"price\": 10000"), "the own file is still there");
        try (Stream<Path> files = Files.list(folder)) {
            List<Path> copies = files.filter(
                            copy -> copy.getFileName().toString().startsWith("shop-"))
                    .toList();
            isTrue(copies.size() == 1, copies.size() + " copies");
            isTrue(Files.readString(copies.getFirst()).equals(own), "the copy is different");
        }
        // Prices are checked against the recipes of the server
        isTrue(!Files.readString(Path.of("logs/latest.log")).contains("is not bought"), "a bundled price is too high");
    }

    private void console(String command) throws Exception {
        this.server.onServer(() ->
                this.server.getServer().dispatchCommand(this.server.getServer().getConsoleSender(), command));
    }

    private void pictures() throws Exception {
        Set<String> known;
        try (InputStream file = CyberEnteCore.class.getResourceAsStream("/own-menu-icons.txt")) {
            known = Set.copyOf(new String(file.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .toList());
        }
        ExtraItems items = JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems();
        List<String> looks = items.ids().stream()
                .flatMap(id -> items.create(id).stream())
                .map(item -> MenuIcon.of(item).look())
                .filter(Objects::nonNull)
                .toList();
        isTrue(!looks.isEmpty(), "nothing has an own look");
        List<String> missing =
                looks.stream().filter(look -> !known.contains(look)).toList();
        isTrue(missing.isEmpty(), "no picture of " + missing);
    }

    /** Nova where she stands by herself, see LobbyBlueprint, PadBlueprint and StationBlueprint. */
    void stations(String lobby, String moon, String mars) {
        this.server.check("Nova and Vega stand in the lobby and in both stations while they are on", () -> {
            this.server.space("enable shop");
            loadCalmly(List.of(
                    place(lobby, world -> LOBBY_MIDDLE, -7, 5),
                    place(mars, saved("landing_pad"), -4, 17),
                    place(moon, saved("moon_station"), -6, 6)));
            standingNova(lobby, world -> LOBBY_MIDDLE, -7, 5);
            standingNova(mars, saved("landing_pad"), -4, 17);
            standingNova(moon, saved("moon_station"), -6, 6);
            this.server.space("enable selling");
            loadCalmly(List.of(
                    place(lobby, world -> LOBBY_MIDDLE, -5, 7),
                    place(mars, saved("landing_pad"), -4, 19),
                    place(moon, saved("moon_station"), -4, 8)));
            standing("vega", lobby, world -> LOBBY_MIDDLE, -5, 7);
            standing("vega", mars, saved("landing_pad"), -4, 19);
            standing("vega", moon, saved("moon_station"), -4, 8);
            this.server.space("disable selling");
            this.server.space("disable shop");
            eventually(
                    () -> this.server.onServer(() -> this.server.getServer().getWorlds().stream()
                            .allMatch(world ->
                                    world.getEntitiesByClass(Mannequin.class).isEmpty())),
                    "somebody is left");
        });
    }

    /** The middle of a station, as saved on its world. */
    private static Function<World, int[]> saved(String key) {
        return world -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", key), PersistentDataType.INTEGER_ARRAY);
    }

    private void figures(String person, Location place, int count) throws Exception {
        eventually(
                () -> this.server.at(
                                place,
                                () -> nearby(place, Mannequin.class).stream()
                                        .filter(nova -> nova.getPersistentDataContainer()
                                                .getOrDefault(NPC, PersistentDataType.STRING, "")
                                                .startsWith(person))
                                        .count())
                        == count,
                "not " + count + " figures");
    }

    private void placedNovas(Location place, int count) throws Exception {
        eventually(
                () -> this.server.at(
                                place,
                                () -> nearby(place, Mannequin.class).stream()
                                        .filter(nova -> nova.getPersistentDataContainer()
                                                .has(nova.isVisibleByDefault() ? CORE_NPC : CORE_STAND_IN))
                                        .count())
                        == count,
                "not " + count + " figures");
    }

    /** Players without the pack would see a missing texture, so only the plain one is shown to everybody at first. */
    private static void figure(Mannequin nova) {
        boolean plain = nova.isVisibleByDefault();
        String skin = String.valueOf(nova.getProfile().skinPatch().body());
        isTrue(skin.equals(plain ? "minecraft:entity/player/wide/kai" : "cyberente:entity/npc/nova"), "skin " + skin);
        Material worn = nova.getEquipment().getChestplate().getType();
        isTrue(worn == (plain ? Material.LEATHER_CHESTPLATE : Material.AIR), "wears " + worn);
        isTrue(nova.customName() != null && nova.isCustomNameVisible(), "no name");
        isTrue(nova.getDescription() != null, "no description");
        isTrue(plain || !nova.isPersistent(), "the second figure is saved");
    }

    /** She stands in her place while the shop is on, comes back when somebody kills her and is never saved. */
    private void standingNova(String name, Function<World, int[]> middle, int x, int z) throws Exception {
        standing("nova", name, middle, x, z);
    }

    private Location place(String name, Function<World, int[]> middle, int x, int z) throws Exception {
        World world = Objects.requireNonNull(
                this.server.onServer(() -> this.server.getServer().getWorld(name)));
        int[] station = this.server.onServer(() -> middle.apply(world));
        return new Location(world, station[0] + x + 0.5, station[1] + 1, station[2] + z + 0.5);
    }

    /** Loaded, but nothing moves there yet: no figure for every second of it. */
    private static void loadCalmly(List<Location> places) throws Exception {
        for (int i = 0; i < LOAD_TRIES; i++) {
            for (Location place : places) {
                place.getWorld().getChunkAtAsync(place).get(30, TimeUnit.SECONDS);
            }
            Thread.sleep(LOAD_PAUSE_MILLIS);
        }
    }

    private void standing(String person, String name, Function<World, int[]> middle, int x, int z) throws Exception {
        Location place = place(name, middle, x, z);
        this.server.onServer(() -> {
            place.getChunk().setForceLoaded(true);
            return true;
        });
        figures(person, place, FIGURES);
        isTrue(this.server.at(place, () -> place.getBlock().getType()) == Material.AIR, "she stands in a block");
        isTrue(
                this.server.at(
                        place, () -> nearby(place, Mannequin.class).stream().noneMatch(Entity::isPersistent)),
                "saved with the world");
        List<Entity> killed = this.server.at(place, () -> {
            List<Entity> all = List.copyOf(nearby(place, Mannequin.class));
            all.forEach(Entity::remove);
            return all;
        });
        eventually(
                () -> this.server.at(
                        place, () -> nearby(place, Mannequin.class).stream().noneMatch(killed::contains)),
                "the old ones are still there");
        figures(person, place, FIGURES);
    }
}
