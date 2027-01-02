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

import com.google.gson.JsonParser;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.hibernate.PluginDatabase;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.party.PartyRole;
import de.datenente.cyberente.party.PartySetting;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionKind;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.storage.SQLCompartment;
import de.datenente.cyberente.space.storage.SQLDelivery;
import de.datenente.cyberente.space.storage.StoredItems;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.TileState;
import org.bukkit.command.CommandException;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Which chests open the own storage of a base, and the rewards of missions that go into it. */
final class BaseStorageChecks {

    private static final String NAME = "StorageGuest";
    private static final String PERMISSION = "cyberente.bases.admin";
    private static final String DIALOG = "ClientboundShowDialogPacket";

    /** See StorageRoom: an own chest and the ender chest, from the middle of the moon station; both are CHEST_UP higher. */
    private static final int[][] BUILT = {{5, 15}, {-3, -39}};

    /** Still in the building, on the floor. */
    private static final int BESIDE = 2;

    /** Far away from every building. */
    private static final int OUTSIDE = 330;

    private static final double CHEST_TOP = 0.875;
    private static final int DIAMONDS = 4;
    private static final int FIRST_PAGE = 27;

    private final SpaceServerTest server;
    private final Missions missions = JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions();

    BaseStorageChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(String moon) {
        this.server.check("the chests a station was built with open the storage, each is assigned once", () -> {
            Location middle = middle(moon);
            for (int[] place : BUILT) assignedOnce(middle.clone().add(place[0], 1, place[1]));
        });
        if (!ServerTestPlugin.DATABASE) return;
        this.server.check("an admin makes a chest to a storage and back, players cannot break it", () -> chests(moon));
        this.server.check("a mission finished outside pays into the storage of the base once", () -> pays(moon));
        this.server.check("without a storage the reward waits and comes at the next join", () -> waits(moon));
        this.server.check("a full storage keeps the rest of a reward", () -> isFull(moon));
        this.server.check("everybody in the party gets a share into their own storage", () -> shares(moon));
    }

    // region Chests
    private Location middle(String name) throws Exception {
        World world = Objects.requireNonNull(this.server.onServer(() -> SpaceServerTest.world(name)));
        int[] mark = this.server.onServer(() -> world.getPersistentDataContainer()
                .get(BaseChecks.key("moon_station"), PersistentDataType.INTEGER_ARRAY));
        return new Location(world, mark[0], mark[1], mark[2]);
    }

    /** What the chest says about its base. On its region. */
    static String base(Block block) {
        return block.getState(false) instanceof TileState chest
                ? chest.getPersistentDataContainer().get(BaseChecks.key("storage_base"), PersistentDataType.STRING)
                : null;
    }

    private void assignedOnce(Location place) throws Exception {
        isAssigned(this.server, place);
        mark(place, null);
        // It looks once a second
        Thread.sleep(2_500);
        isTrue(this.server.at(place, () -> base(place.getBlock()) == null), "what an admin has changed is gone");
        mark(place, "here");
    }

    /** Somebody has to be there: the plugin only looks at loaded chunks. */
    static void isAssigned(SpaceServerTest server, Location place) throws Exception {
        World world = place.getWorld();
        int x = place.getBlockX() >> 4;
        int z = place.getBlockZ() >> 4;
        server.at(place, () -> world.addPluginChunkTicket(x, z, server));
        try {
            eventually(() -> server.at(place, () -> "here".equals(base(place.getBlock()))), "not assigned: " + place);
        } finally {
            server.at(place, () -> world.removePluginChunkTicket(x, z, server));
        }
    }

    private void mark(Location place, String base) throws Exception {
        this.server.at(place, () -> {
            TileState chest = (TileState) place.getBlock().getState();
            if (base == null) chest.getPersistentDataContainer().remove(BaseChecks.key("storage_base"));
            else
                chest.getPersistentDataContainer().set(BaseChecks.key("storage_base"), PersistentDataType.STRING, base);
            return chest.update();
        });
    }

    private void set(Location place, Material type) throws Exception {
        await(place.getWorld().getChunkAtAsync(place));
        this.server.at(place, () -> {
            place.getBlock().setType(type);
            return true;
        });
    }

    /** On the chest, looking down at it. */
    private static void standsOn(TestPlayer guest, Location chest) throws Exception {
        Location top = chest.clone().add(0.5, CHEST_TOP, 0.5);
        top.setPitch(90);
        guest.teleport(top);
    }

    private static String runs(TestPlayer guest, String command) throws Exception {
        guest.act(() -> {
            guest.forgetPackets();
            return guest.player().performCommand(command);
        });
        eventually(() -> !guest.act(guest::chat).isEmpty(), "no answer to " + command);
        return guest.act(guest::chat);
    }

    /** Whether a click opens the block itself, and not the storage. */
    private static boolean isOrdinary(TestPlayer guest, Location chest) throws Exception {
        guest.act(() -> {
            guest.player().closeInventory();
            guest.forgetPackets();
            guest.rightClick(chest.getBlock());
            return true;
        });
        boolean isChest = guest.act(() -> guest.window().getHolder(false) instanceof Chest);
        if (!isChest) eventually(() -> guest.act(() -> guest.got(DIALOG)), "neither a chest nor the storage");
        guest.act(() -> {
            guest.player().closeInventory();
            return true;
        });
        return isChest;
    }

    private void chests(String moon) throws Exception {
        this.server.space("enable storage");
        Location inside = middle(moon).add(BESIDE, 1, BESIDE);
        Location outside = middle(moon).add(OUTSIDE, 0, OUTSIDE);
        outside.setY(200);
        Material before = this.server.at(inside, () -> inside.getBlock().getType());
        try (TestPlayer guest = TestPlayer.joined(this.server, NAME)) {
            set(inside, Material.CHEST);
            standsOn(guest, inside);
            isTrue(isOrdinary(guest, inside), "a chest of a player opens the storage");

            guest.act(() -> {
                try {
                    return guest.player().performCommand("bases admin chest assign moon_station");
                } catch (CommandException refused) {
                    // The game does not know the word for him
                    return false;
                }
            });
            isTrue(this.server.at(inside, () -> base(inside.getBlock()) == null), "without the permission");
            guest.act(() -> guest.player().addAttachment(this.server, PERMISSION, true));
            String answer = runs(guest, "bases admin chest assign moon_station");
            isTrue(answer.contains("Lager"), answer);
            isTrue(!isOrdinary(guest, inside), "the chest does not open the storage");
            answer = runs(guest, "bases admin chest release");
            isTrue(answer.contains("normale Kiste"), answer);
            isTrue(isOrdinary(guest, inside), "it still opens the storage");

            set(outside, Material.CHEST);
            standsOn(guest, outside);
            runs(guest, "bases admin chest assign moon_station");
            guest.act(() -> guest.player().breakBlock(outside.getBlock()));
            isTrue(this.server.at(outside, () -> base(outside.getBlock()) != null), "a player has broken it");
            runs(guest, "bases admin chest release");
            guest.act(() -> guest.player().breakBlock(outside.getBlock()));
            isTrue(this.server.at(outside, () -> outside.getBlock().isEmpty()), "an ordinary chest is protected");
        } finally {
            set(inside, before);
            set(outside, Material.AIR);
            this.server.space("disable storage");
        }
    }
    // endregion

    // region Rewards
    /** Another one for each check, so there is no break. */
    private Mission mission(String id) throws Exception {
        this.server.onServer(() -> {
            if (this.missions.find("stored_once").isEmpty()) {
                this.missions.registerKind(
                        new MissionKind("stored", TaskSettings.Factory.always(new MissionChecks.PingTask())));
            }
            this.missions.registerMission(
                    JsonParser.parseString("""
                            {"id": "%s", "name": "%s", "leader": "luna", "repeatLast": true, "task": {"type": "stored"},
                             "stages": [{"amount": 2, "coins": 5, "experience": 7, "items": {"diamond": %d}}]}
                            """.formatted(id, id, DIAMONDS)).getAsJsonObject());
            return true;
        });
        return this.missions.find(id).orElseThrow();
    }

    /** With both switches, and a player in the station who leaves it once the mission is accepted there. */
    private interface Trip {
        void go(TestPlayer guest, String base) throws Exception;
    }

    private void trip(String moon, Mission mission, Trip trip) throws Exception {
        Location station = middle(moon).add(0.5, 1, 0.5);
        Location outside = middle(moon).add(OUTSIDE, 0, OUTSIDE);
        outside.setY(200);
        this.server.space("enable storage");
        this.server.space("enable missions");
        try (TestPlayer guest = TestPlayer.joined(this.server, NAME)) {
            guest.teleport(station);
            String base = baseAt(station);
            isTrue(base.equals(station.getWorld().getKey().asString()), "the base is " + base);
            isTrue(baseAt(outside).isEmpty(), "a base out there: " + baseAt(outside));
            String fromOutside = (String) call(field(database(), "storage"), "baseForAccepted", outside);
            // There are several moons in the tests, any of their stations will do
            isTrue(
                    Planet.of(Bukkit.getWorld(NamespacedKey.fromString(fromOutside)))
                            .filter(Planet.MOON::equals)
                            .isPresent(),
                    "accepted outside it goes to " + fromOutside);
            Object accepted = await(
                    future(database(), "accept", guest.id(), mission, Leader.LUNA, constant("Tracking", "NOW"), base));
            isTrue(!(boolean) call(accepted, "isRefused"), "not accepted: " + accepted);
            guest.act(() -> {
                guest.forgetPackets();
                return true;
            });
            trip.go(guest, base);
        } finally {
            this.server.space("disable missions");
            this.server.space("disable storage");
        }
    }

    private String baseAt(Location place) throws Exception {
        return (String) call(field(database(), "storage"), "baseAt", place);
    }

    private void finishes(TestPlayer guest, Mission mission, String told) throws Exception {
        isTrue(await(this.missions.finish(guest.id(), mission)) == MissionResult.DONE, "not finished");
        eventually(() -> guest.act(guest::chat).contains(told), "not told: " + told);
    }

    private static int diamonds(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.count(ItemStack.of(Material.DIAMOND)));
    }

    private void pays(String moon) throws Exception {
        Mission mission = mission("stored_once");
        trip(moon, mission, (guest, base) -> {
            finishes(guest, mission, "Deine Items liegen im Lager");
            isStored(guest.id(), base, DIAMONDS);
            isTrue(diamonds(guest) == 0, "the items are in the hands as well");
            eventually(() -> openGrants(guest.id()).isEmpty(), "the grant is still open");
            // Nothing is due any more, also not at the next join
            guest.quit();
            guest.join();
            Thread.sleep(2_000);
            isStored(guest.id(), base, DIAMONDS);
            isTrue(rewards(await(future(database(), "payStored", guest.id()))).isEmpty(), "paid twice");
        });
    }

    private void waits(String moon) throws Exception {
        Mission mission = mission("stored_later");
        trip(moon, mission, (guest, base) -> {
            this.server.space("disable storage");
            finishes(guest, mission, "Hol dir deine Belohnung");
            isStored(guest.id(), base, 0);
            isTrue(diamonds(guest) == 0, "already paid");
            guest.quit();
            this.server.space("enable storage");
            guest.join();
            eventually(() -> stored(guest.id(), base) == DIAMONDS, "nothing came at the join");
            isTrue(diamonds(guest) == 0, "paid twice");
        });
    }

    private void isFull(String moon) throws Exception {
        Mission mission = mission("stored_full");
        trip(moon, mission, (guest, base) -> {
            await(tables().supplyAsync("fill a storage", session -> {
                SQLCompartment row = new SQLCompartment();
                row.setScope(scope());
                row.setPlayerUuid(guest.id().toString());
                row.setBase(base);
                row.setCompartment(1);
                row.setSlots(FIRST_PAGE);
                row.setStacks(FIRST_PAGE);
                row.setContents(StoredItems.write(Collections.nCopies(FIRST_PAGE, ItemStack.of(Material.STONE, 64))
                        .toArray(ItemStack[]::new)));
                session.persist(row);
                return null;
            }));
            finishes(guest, mission, "Dein Lager ist voll");
            isStored(guest.id(), base, DIAMONDS);
        });
    }

    private void shares(String moon) throws Exception {
        Mission mission = mission("stored_party");
        trip(moon, mission, (guest, base) -> {
            Object parties = field(field(field(this.missions, "control"), "runs"), "database");
            UUID anna = UUID.randomUUID();
            UUID ben = UUID.randomUUID();
            Party party = new Party(
                    UUID.randomUUID(),
                    List.of(
                            new PartyMember(anna, "Anna", PartyRole.LEADER, false),
                            new PartyMember(ben, "Ben", PartyRole.MEMBER, false)),
                    Set.of(PartySetting.MISSIONS));
            Object together = constant("PartyMode", "TOGETHER");
            Object run = call(
                    await(future(parties, "accept", party, anna, mission, Leader.LUNA, together, null, base)), "run");
            Assignment shown = ((Optional<Assignment>) call(run, "assignment", anna, mission)).orElseThrow();
            await(future(parties, "advance", party, shown, shown.missing(), true, null, null));
            for (UUID player : List.of(anna, ben)) {
                // At the same moment on two servers
                CompletableFuture<Object> first = future(database(), "payStored", player);
                CompletableFuture<Object> second = future(database(), "payStored", player);
                int paid = rewards(await(first)).size() + rewards(await(second)).size();
                isTrue(paid == 1, "paid " + paid + " times");
                isStored(player, base, DIAMONDS / 2);
            }
            await(future(parties, "dissolve", party.id()));
        });
    }

    private static List<?> rewards(Object payment) throws Exception {
        return (List<?>) call(call(payment, "grant"), "rewards");
    }

    private List<?> openGrants(UUID player) throws Exception {
        return (List<?>) await(future(database(), "openGrants", player));
    }

    private void isStored(UUID player, String base, int expected) throws Exception {
        int stored = stored(player, base);
        isTrue(stored == expected, stored + " in the storage instead of " + expected);
    }

    private PluginDatabase tables() {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getDatabases()
                .openFor(this.server, SQLDelivery.class, SQLCompartment.class);
    }

    private static String scope() {
        return JavaPlugin.getPlugin(CyberEnteCore.class)
                .getCoreConfig()
                .getDataScopes()
                .key(DataKind.SPACE);
    }

    /** What waits for the player there: nobody has opened the storage since. */
    private int stored(UUID player, String base) throws Exception {
        return await(tables().supplyAsync(
                        "look into a storage",
                        session -> session
                                .createSelectionQuery(
                                        "FROM SQLDelivery row WHERE row.scope = :scope AND row.playerUuid = :player"
                                                + " AND row.base = :base",
                                        SQLDelivery.class)
                                .setParameter("scope", scope())
                                .setParameter("player", player.toString())
                                .setParameter("base", base)
                                .list()
                                .stream()
                                .flatMap(row -> StoredItems.list(row.getItems()).stream())
                                .mapToInt(ItemStack::getAmount)
                                .sum()));
    }
    // endregion

    // region Not public
    private Object database() throws Exception {
        return field(field(this.missions, "control"), "database");
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Object call(Object target, String name, Object... values) throws Exception {
        Method method = Arrays.stream(target.getClass().getDeclaredMethods())
                .filter(found -> found.getName().equals(name) && found.getParameterCount() == values.length)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no method " + name));
        method.setAccessible(true);
        try {
            return method.invoke(target, values);
        } catch (InvocationTargetException problem) {
            throw new AssertionError(name + ": " + problem.getCause(), problem.getCause());
        }
    }

    @SuppressWarnings("unchecked")
    private static CompletableFuture<Object> future(Object target, String name, Object... values) throws Exception {
        return (CompletableFuture<Object>) call(target, name, values);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object constant(String type, String name) throws Exception {
        Class found =
                Class.forName("de.datenente.cyberente.space.missions." + type, true, Missions.class.getClassLoader());
        return Enum.valueOf(found, name);
    }
    // endregion
}
