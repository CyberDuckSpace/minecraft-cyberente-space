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
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartyMember;
import de.datenente.cyberente.party.PartyRole;
import de.datenente.cyberente.party.PartySetting;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionDatabase;
import de.datenente.cyberente.space.missions.MissionProgress;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.MissionRules;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.PartyDatabase;
import de.datenente.cyberente.space.storage.RewardStorage;
import java.lang.reflect.Method;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Shares missions with parties that only exist here, on the real tables. What it calls is not public in the plugin, and a
 * plugin of its own cannot see that: so by its name.
 */
final class PartyMissionChecks {

    private static final int ROUNDS = 10;

    private final Missions missions;
    private final PartyDatabase database;

    PartyMissionChecks(SpaceServerTest test, Missions missions, RewardStorage storage) {
        this.missions = missions;
        CyberEnteCore core = JavaPlugin.getPlugin(CyberEnteCore.class);
        this.database = new PartyDatabase(
                core.getDatabases().openFor(test, MissionDatabase.ENTITIES),
                new MissionRules(List.copyOf(missions.all())),
                core.getCoreConfig().getDataScopes().key(DataKind.MISSIONS),
                core.getCoreConfig().getServerId(),
                Clock.systemDefaultZone(),
                storage);
    }

    // region Not public
    private static Object call(Object target, String name, Object... values) throws Exception {
        Method method = Arrays.stream(target.getClass().getDeclaredMethods())
                .filter(found -> found.getName().equals(name) && found.getParameterCount() == values.length)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no method " + name));
        method.setAccessible(true);
        return method.invoke(target, values);
    }

    @SuppressWarnings("unchecked")
    private static <T> T get(Object target, String name) throws Exception {
        return (T) call(target, name);
    }

    @SuppressWarnings("unchecked")
    private CompletableFuture<Object> ask(String name, Object... values) throws Exception {
        return (CompletableFuture<Object>) call(this.database, name, values);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object mode(String name) throws Exception {
        Class type = Class.forName(
                "de.datenente.cyberente.space.missions.PartyMode", true, PartyDatabase.class.getClassLoader());
        return Enum.valueOf(type, name);
    }
    // endregion

    private static Party party(UUID... players) {
        List<PartyMember> members = Arrays.stream(players)
                .map(player -> new PartyMember(
                        player, "P", player.equals(players[0]) ? PartyRole.LEADER : PartyRole.MEMBER, false))
                .toList();
        return new Party(UUID.randomUUID(), members, Set.of(PartySetting.MISSIONS));
    }

    private Mission mission() {
        return this.missions.find("ping").orElseThrow();
    }

    /** The own mission of a player who has just accepted it. */
    private Assignment accepted(UUID player) throws Exception {
        isTrue(await(this.missions.give(player, mission())) == MissionResult.DONE, "not accepted");
        return own(player);
    }

    private Assignment own(UUID player) throws Exception {
        // Refused, but it tells how everything stands
        Object answer = await(ask("share", party(player), of(player, 99, 0), mode("ALONE"), 0L, null));
        isTrue(!PartyMissionChecks.<Boolean>get(answer, "isDone"), "shared a stage nobody has");
        Map<String, MissionProgress> all = get(answer, "progress");
        return Assignment.of(player, mission(), all.get(mission().id()));
    }

    private Assignment of(UUID player, int completed, int delivered) {
        return Assignment.of(
                player, mission(), new MissionProgress(completed, true, delivered, 0, 0, 0, true, 0, false));
    }

    private CompletableFuture<Object> share(Party party, Assignment own, String mode) throws Exception {
        return ask("share", party, own, mode(mode), 1000L, null);
    }

    void shares() throws Exception {
        for (String mode : List.of("TOGETHER", "ALONE")) {
            UUID anna = UUID.randomUUID();
            UUID ben = UUID.randomUUID();
            Party party = party(anna, ben);
            Assignment before = accepted(anna);
            Object answer = await(share(party, before, mode));
            isTrue(get(answer, "isDone"), "not shared");
            Object run = get(answer, "run");
            isTrue(PartyMissionChecks.<Long>get(run, "usedMillis") == 1000, "the time starts again");
            isTrue(!own(anna).progress().active(), "she still has it alone");
            Assignment shared = assignment(run, anna);
            isTrue(shared.stepId().equals(before.stepId()), "her things are not good any more");
            isTrue(!PartyMissionChecks.<Boolean>get(await(share(party, before, mode)), "isDone"), "shared twice");

            Object done = await(ask("advance", party, shared, shared.missing(), true, null, null));
            List<UUID> finished = get(done, "finished");
            isTrue(finished.equals(mode.equals("TOGETHER") ? List.of(anna, ben) : List.of(anna)), "paid " + finished);
            isTrue(own(anna).progress().completed() == 0, "counted although it is locked for her");
            isTrue(await(this.missions.finish(anna, mission())) == MissionResult.NOT_ACCEPTED, "finished twice");
            await(ask("dissolve", party.id()));
        }
    }

    @SuppressWarnings("unchecked")
    private Assignment assignment(Object run, UUID player) throws Exception {
        return ((Optional<Assignment>) call(run, "assignment", player, mission())).orElseThrow();
    }

    void sharesOnce() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            UUID anna = UUID.randomUUID();
            UUID ben = UUID.randomUUID();
            Party party = party(anna, ben);
            // The row of the party is there already: a new one is guarded by its key
            await(share(party, accepted(anna), "ALONE"));
            Object ended = await(share(party, of(anna, 99, 0), "ALONE"));
            await(ask("cancel", party.id(), assignment(get(ended, "run"), anna)));
            CompletableFuture<Object> first = share(party, accepted(anna), "TOGETHER");
            CompletableFuture<Object> second = share(party, accepted(ben), "TOGETHER");
            boolean isFirst = get(await(first), "isDone");
            boolean isSecond = get(await(second), "isDone");
            isTrue(isFirst != isSecond, "shared by " + isFirst + " and " + isSecond);
            isTrue(own(anna).progress().active() == isSecond, "the mission of the first one");
            isTrue(own(ben).progress().active() == isFirst, "the mission of the second one");
            await(ask("dissolve", party.id()));
        }
    }

    void sharesOrFinishes() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            UUID anna = UUID.randomUUID();
            Party party = party(anna, UUID.randomUUID());
            Assignment before = accepted(anna);
            CompletableFuture<Object> shared = share(party, before, "TOGETHER");
            CompletableFuture<MissionResult> finished = this.missions.finish(anna, mission());
            boolean isShared = get(await(shared), "isDone");
            boolean isFinished = await(finished) == MissionResult.DONE;
            isTrue(isShared != isFinished, "shared " + isShared + ", finished " + isFinished);
            await(ask("dissolve", party.id()));
        }
    }
}
