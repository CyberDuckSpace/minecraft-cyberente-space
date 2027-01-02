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
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.missions.Distance;
import de.datenente.cyberente.space.missions.FailReason;
import de.datenente.cyberente.space.missions.Failing;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionArea;
import de.datenente.cyberente.space.missions.MissionKind;
import de.datenente.cyberente.space.missions.MissionListener;
import de.datenente.cyberente.space.missions.MissionPlaces;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.MissionStage;
import de.datenente.cyberente.space.missions.MissionTask;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.Planet;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.storage.RewardStorage;
import de.datenente.cyberente.space.waiting.GroupItems;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.java.JavaPlugin;

/** The missions as another plugin and an admin use them. The player is in the database, but not on the server. */
final class MissionChecks {

    private static final UUID PLAYER = new UUID(7, 7);
    private static final String NAME = "Testperson";

    private final SpaceServerTest test;
    private final Missions missions = JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions();
    private final List<String> events = new CopyOnWriteArrayList<>();

    MissionChecks(SpaceServerTest test) {
        this.test = test;
    }

    /** The task of another plugin: nothing to bring and nowhere to go. */
    static final class PingTask implements MissionTask {

        @Override
        public boolean isOpen() {
            return true;
        }

        @Override
        public Component goal(int amount) {
            return Component.text(amount + " Pings");
        }

        @Override
        public MissionType defaultType() {
            return MissionType.SALVAGE;
        }

        @Override
        public Set<Leader> defaultLeaders() {
            return Set.of(Leader.ORION);
        }
    }

    /** Hears everything in the order it happens. */
    private final class Ear implements MissionListener {

        private void hear(String what, UUID player, Mission mission) {
            if (player.equals(PLAYER)) MissionChecks.this.events.add(what + " " + mission.id());
        }

        @Override
        public void accepted(UUID player, Mission mission) {
            hear("accepted", player, mission);
        }

        @Override
        public void finished(UUID player, Mission mission, int stage) {
            hear("finished " + stage, player, mission);
        }

        @Override
        public void failed(UUID player, Mission mission, FailReason reason) {
            hear("failed " + reason, player, mission);
        }

        @Override
        public void cancelled(UUID player, Mission mission) {
            hear("cancelled", player, mission);
        }
    }

    void run() {
        this.test.check("an old missions.json keeps its missions and gets the new ones", this::oldFile);
        this.test.check("a far stage finds a place without loading chunks", this::farPlace);
        this.test.check("another plugin registers a kind, a leader and a mission", this::registers);
        this.test.check("items that are handed in are put aside with their number", this::putsAside);
        if (!ServerTestPlugin.DATABASE) return;
        this.test.check("a mission of another plugin starts, ends and is told", this::playsThrough);
        this.test.check("a claimed reward waits for the player file until it is there once", this::grants);
        this.test.check("items that are handed in are counted or not, also after a crash", this::handsIn);
        this.test.check("a mission fails for each reason and has a break", this::fails);
        this.test.check("/mission admin changes missions from the console", this::admin);
        this.test.check("/mission admin asks before something is lost", this::confirms);
        PartyMissionChecks party = new PartyMissionChecks(this.test, this.missions, storage());
        this.test.check("a shared mission keeps its progress and is paid once", party::shares);
        this.test.check("only one of two members shares at the same moment", party::sharesOnce);
        this.test.check("a mission is shared or finished, never both", party::sharesOrFinishes);
    }

    /** Of the plugin; here it is off. */
    private RewardStorage storage() {
        try {
            return (RewardStorage) field(field(field(this.missions, "control"), "database"), "storage");
        } catch (Exception problem) {
            throw new AssertionError(problem);
        }
    }

    private Mission mission(String id) {
        return this.missions.find(id).orElseThrow(() -> new AssertionError("no mission " + id));
    }

    private void oldFile() throws Exception {
        Mission cows = mission("rescue_cows");
        isTrue(cows.name().equals("Alte Mondk\u00FChe") && cows.stages().size() == 1, "the old entry has changed");
        isTrue(cows.failing().equals(Failing.NEVER), "an old mission can fail");
        isTrue(mission("free_prisoners").failing().hasLimit(), "a new one cannot fail");
        String file = Files.readString(JavaPlugin.getPlugin(CyberEnteSpace.class)
                .getDataFolder()
                .toPath()
                .resolve("missions.json"));
        isTrue(file.contains("Alte Mondk") && file.contains("free_prisoners"), "the file is not completed");
        isTrue(cows.stages().getLast().distance() == null, "the old entry leads somewhere else now");
        isTrue(cows.stages().getLast().coinItem() == 10, "no item with half of the coins");
        List<MissionStage> signals = mission("signals").stages();
        isTrue(signals.getFirst().distance() == null, "the first stage is far away");
        isTrue(new Distance(600, 1000).equals(signals.getLast().distance()), "the last stage is near");
    }

    /** The place of a far stage: inside the world, always the same, and nothing is loaded to find it. */
    private void farPlace() throws Exception {
        this.test.onServer(() -> {
            MissionPlaces places = this.missions.places();
            for (World world : Bukkit.getWorlds()) {
                Planet planet = Planet.of(world).orElse(null);
                if (planet == null || !places.areKnown(planet)) continue;
                int loaded = world.getLoadedChunks().length;
                Location station = places.station(planet, world).orElseThrow();
                Location place = far(places, planet, world);
                isTrue(place.equals(far(places, planet, world)), "another place each time");
                isTrue(world.getWorldBorder().isInside(place), "outside of the world");
                double away = Math.hypot(place.getX() - station.getX(), place.getZ() - station.getZ());
                isTrue(away > 400 && away < 1200, "it is " + away + " blocks away");
                isTrue(world.getLoadedChunks().length == loaded, "chunks were loaded");
            }
            return true;
        });
    }

    private static Location far(MissionPlaces places, Planet planet, World world) {
        return places.find(planet, world, MissionArea.WILDERNESS, new Distance(600, 1000), "server-test")
                .orElseThrow();
    }

    private void registers() throws Exception {
        this.test.onServer(() -> {
            this.missions.registerKind(new MissionKind("ping", TaskSettings.Factory.always(new PingTask())));
            this.missions.registerLeader(Leader.of("vega", Component.text("Vega"), Leader.Home.LOBBY, 3));
            for (String id : List.of("ping", "pong")) {
                this.missions.registerMission(
                        JsonParser.parseString("""
                                {"id": "%s", "name": "%s", "leader": "vega", "repeatLast": true,
                                 "requires": {"level": 3}, "task": {"type": "ping"},
                                 "stages": [{"amount": 2, "coins": 5}]}
                                """.formatted(id, id)).getAsJsonObject());
            }
            this.missions.addListener(new Ear());
            return true;
        });
        isTrue(this.missions.all().contains(mission("ping")), "not in the list");
    }

    private void isDone(MissionResult result) {
        isTrue(result == MissionResult.DONE, "answer " + result);
    }

    private void heard(String... expected) throws Exception {
        try {
            eventually(() -> this.events.equals(List.of(expected)), "told");
        } catch (AssertionError problem) {
            throw new AssertionError(problem.getMessage() + " " + this.events);
        }
        this.events.clear();
    }

    private void playsThrough() throws Exception {
        this.test.space("enable missions");
        eventually(() -> this.test.config().contains("\"missions\": true"), "missions are off");
        await(JavaPlugin.getPlugin(CyberEnteCore.class)
                .getDatabases()
                .getPlayerDatabase()
                .createOrUpdate(PLAYER, NAME));
        Mission ping = mission("ping");
        isDone(await(this.missions.give(PLAYER, ping)));
        isTrue(await(this.missions.give(PLAYER, ping)) == MissionResult.ALREADY_ACCEPTED, "accepted twice");
        isDone(await(this.missions.cancel(PLAYER, ping)));
        heard("accepted ping", "cancelled ping");
        Mission pong = mission("pong");
        isDone(await(this.missions.give(PLAYER, pong)));
        isDone(await(this.missions.finish(PLAYER, pong)));
        heard("accepted pong", "finished 1 pong");
        isTrue(await(this.missions.finish(PLAYER, pong)) == MissionResult.NOT_ACCEPTED, "finished twice");
        isTrue(await(this.missions.give(PLAYER, pong)) == MissionResult.REWARD_DUE, "the reward is lost");
    }

    /** The reward of pong is due. Claimed, it stays open for this server until the player file has it. */
    private void grants() throws Exception {
        Object database = field(field(this.missions, "control"), "database");
        Mission pong = mission("pong");
        Object claim = await(future(database, "claimReward", PLAYER, pong, 1));
        Object grant = call(claim, "grant");
        String id = (String) call(grant, "id");
        isTrue(((List<?>) call(grant, "rewards")).size() == 1, "nothing granted: " + grant);
        isTrue(openGrants(database).equals(List.of(id)), "not open: " + openGrants(database));
        // Not due any more: a second claim fails
        isTrue((int) call(call(claim, "progress"), "rewardDue") == 0, "still due: " + claim);
        await(future(database, "finishGrant", PLAYER, id));
        isTrue(openGrants(database).isEmpty(), "still open: " + openGrants(database));
    }

    private static List<String> openGrants(Object database) throws Exception {
        List<String> ids = new ArrayList<>();
        for (Object grant : (List<?>) await(future(database, "openGrants", PLAYER)))
            ids.add((String) call(grant, "id"));
        return ids;
    }

    /** What the player file asks for after a crash. */
    private void handsIn() throws Exception {
        Object database = field(field(this.missions, "control"), "database");
        Mission ping = mission("ping");
        isDone(await(this.missions.give(PLAYER, ping)));
        await(future(database, "advance", PLAYER, ping, "counted"));
        Set<String> asked = Set.of("counted", "lost");
        Object counted = await(future(database, "countedHandIns", PLAYER, asked));
        isTrue(counted.equals(Set.of("counted")), "counted " + counted);

        isDone(await(this.missions.cancel(PLAYER, ping)));
        heard("accepted ping", "cancelled ping");

        counted = await(future(database, "forgetHandIns", PLAYER, asked));
        isTrue(counted.equals(Set.of("counted")), "forgotten " + counted);
        await(future(database, "forgetHandIns", PLAYER, Set.of()));
        counted = await(future(database, "countedHandIns", PLAYER, asked));
        isTrue(counted.equals(Set.of()), "still there " + counted);
    }

    /** Written and read as in the file of a player. */
    private void putsAside() throws Exception {
        this.test.onServer(() -> {
            PersistentDataContainer data = ItemStack.of(Material.PAPER)
                    .getItemMeta()
                    .getPersistentDataContainer()
                    .getAdapterContext()
                    .newPersistentDataContainer();
            GroupItems items = new GroupItems("space", List.of(ItemStack.of(Material.DIAMOND, 3)));
            Class<?> type = Class.forName(
                    "de.datenente.cyberente.space.missions.HandIn", true, Missions.class.getClassLoader());
            Constructor<?> made = type.getDeclaredConstructor(String.class, GroupItems.class);
            made.setAccessible(true);
            call(made.newInstance("one", items), "add", data);
            call(made.newInstance("two", items), "add", data);
            Method remove = type.getDeclaredMethod("remove", PersistentDataContainer.class, String.class);
            remove.setAccessible(true);
            Object first = ((Optional<?>) remove.invoke(null, data, "one")).orElseThrow();
            isTrue(call(first, "items").equals(items), "read as " + first);
            isTrue(remove.invoke(null, data, "one").equals(Optional.empty()), "twice");
            isTrue(((Optional<?>) remove.invoke(null, data, "two")).isPresent() && data.isEmpty(), "still there");
            return true;
        });
    }

    // region Not public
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
        return method.invoke(target, values);
    }

    @SuppressWarnings("unchecked")
    private static CompletableFuture<Object> future(Object target, String name, Object... values) throws Exception {
        return (CompletableFuture<Object>) call(target, name, values);
    }
    // endregion

    private void fails() throws Exception {
        Mission ping = mission("ping");
        for (FailReason reason : FailReason.values()) {
            isDone(await(this.missions.give(PLAYER, ping)));
            isDone(await(this.missions.fail(PLAYER, ping, reason)));
            heard("accepted ping", "failed " + reason + " ping");
            isTrue(await(this.missions.fail(PLAYER, ping, reason)) == MissionResult.NOT_ACCEPTED, "failed twice");
        }
        says("show " + NAME, "Pause: ping");
    }

    private void says(String command, String expected) throws Exception {
        List<String> answers = new CopyOnWriteArrayList<>();
        this.test.onServer(() -> {
            CommandSender sender = this.test
                    .getServer()
                    .createCommandSender(line ->
                            answers.add(PlainTextComponentSerializer.plainText().serialize(line)));
            return this.test.getServer().dispatchCommand(sender, "mission admin " + command);
        });
        try {
            eventually(() -> String.join("\n", answers).contains(expected), command + " says");
        } catch (AssertionError problem) {
            throw new AssertionError(problem.getMessage() + " " + answers);
        }
    }

    private void admin() throws Exception {
        says("give " + NAME + " free_prisoners", "hat jetzt die Mission");
        says("give " + NAME + " free_prisoners", "schon angenommen");
        says("show " + NAME, "Angenommen: " + mission("free_prisoners").name());
        says("finish " + NAME + " free_prisoners", "geschafft");
        says("give " + NAME + " free_prisoners", "letzte Belohnung");
        this.events.clear();
        says("unlock " + NAME + " defeat_guards", "freigeschaltet");
        says(
                "show " + NAME,
                "Von einem Admin freigeschaltet: " + mission("defeat_guards").name());
        says("lock " + NAME + " defeat_guards", "wieder die");
        says("pause " + NAME + " ping 0", "jetzt 0 Minuten");
        says("pause " + NAME + " ping 9", "/mission admin");
        says("level " + NAME + " salvage 4", "Level 4");
        says("give Niemand ping", "war noch nie hier");
        says("give " + NAME + " nothing", "gibt es nicht");
        String log = Files.readString(Path.of("logs/latest.log"));
        isTrue(log.contains(": mission level " + NAME + " salvage 4"), "not in the log");
    }

    private void confirms() throws Exception {
        says("give " + NAME + " ping", "hat jetzt");
        says("cancel " + NAME + " ping", "/mission admin cancel " + NAME + " ping confirm");
        says("fail " + NAME + " ping", "confirm");
        says("show " + NAME, "Angenommen: ping");
        says("fail " + NAME + " ping confirm", "gescheitert");
        heard("accepted ping", "failed STOPPED ping");
        says("give " + NAME + " ping", "hat jetzt");
        says("cancel " + NAME + " ping confirm", "abgebrochen");
        says("cancel " + NAME + " ping confirm", "nicht angenommen");
        says("level " + NAME + " salvage 2", "confirm");
        says("level " + NAME + " salvage 2 confirm", "Level 2");
    }
}
