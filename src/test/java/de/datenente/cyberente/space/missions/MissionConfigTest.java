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
package de.datenente.cyberente.space.missions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.combat.DefeatTask;
import de.datenente.cyberente.space.missions.explore.ExploreTask;
import de.datenente.cyberente.space.missions.explore.HideoutTask;
import de.datenente.cyberente.space.missions.haul.HaulTask;
import de.datenente.cyberente.space.missions.rescue.CampTask;
import de.datenente.cyberente.space.missions.site.RepairTask;
import de.datenente.cyberente.space.missions.site.SignalTask;
import de.datenente.cyberente.space.missions.transport.TransportTask;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MissionConfigTest {

    private static final Map<String, MissionItem> ITEMS = Stream.of(
                    "cyberente:moon_crystal",
                    "cyberente:mars_ore",
                    "cyberente:glow_resin",
                    "iron_ingot",
                    "gold_ingot",
                    "diamond",
                    "bread",
                    "torch",
                    "golden_carrot",
                    "redstone",
                    "copper_ingot",
                    "coal",
                    "cooked_beef",
                    "golden_apple",
                    "arrow",
                    "ender_pearl",
                    "cyberente:pillow",
                    "cyberente:reed_basket",
                    "cyberente:water_lily_tea",
                    "cyberente:pond_biscuits",
                    "cyberente:brass_gear",
                    "cyberente:copper_spring",
                    "cyberente:clockwork")
            .collect(Collectors.toMap(key -> key, key -> mock(MissionItem.class)));

    private static final MissionTask RESCUE = task(MissionType.RESCUE);
    private static final MissionTask PROBE = task(MissionType.SALVAGE);
    private static final List<String> BUNDLED = List.of(
            "moon_crystal",
            "mars_ore",
            "rescue_cows",
            "recover_probe",
            "repair_masts",
            "clear_pirates",
            "repair_rovers",
            "free_prisoners",
            "defeat_guards",
            "freight",
            "two_planets",
            "signals",
            "supply_moon_base",
            "supply_mars_base",
            "haul_container",
            "haul_engine",
            "haul_satellite",
            "earth_probe",
            "earth_weather",
            "earth_bandits",
            "earth_container",
            "verdania_resin",
            "verdania_poachers",
            "verdania_animals",
            "verdania_last_ones",
            "quakenburg_tea",
            "quakenburg_guests",
            "quakenburg_errands",
            "quakenburg_letters",
            "quakenburg_feathers",
            "quakenburg_race",
            "quakenburg_repairs",
            "explore_quakenburg",
            "explore_moon",
            "explore_mars",
            "pirate_hideout");

    private static final String STAGES = "\"stages\": [{\"amount\": 1}]";
    private static final String TASK = "\"task\": {\"type\": \"deliver\", \"item\": \"diamond\"}";

    private static MissionTask task(MissionType type) {
        MissionTask task = mock();
        when(task.defaultType()).thenReturn(type);
        when(task.defaultLeaders()).thenReturn(Set.of(Leader.LUNA));
        return task;
    }

    @TempDir
    Path folder;

    private static final Map<String, TaskSettings.Factory> KINDS = Map.ofEntries(
            Map.entry("rescue_animals", TaskSettings.Factory.always(CampTask.animals(mock(), mock()))),
            Map.entry("deliver", settings -> new DeliverTask(mock(Messages.class), settings.items())),
            Map.entry("rescue_cows", TaskSettings.Factory.always(RESCUE)),
            Map.entry("recover_probe", TaskSettings.Factory.always(PROBE)),
            Map.entry("repair", RepairTask.factory(mock(), mock())),
            Map.entry("defeat", DefeatTask.factory(mock(), mock(), run -> List.of())),
            Map.entry("explore", ExploreTask.factory(mock(), mock())),
            Map.entry("hideout", HideoutTask.factory(mock(), mock(), mock(), run -> List.of())),
            Map.entry("rescue_people", TaskSettings.Factory.always(CampTask.people(mock(), mock()))),
            Map.entry("haul", HaulTask.factory(new HaulTask.Services(mock(), mock(), mock(), () -> true))),
            Map.entry("transport", TaskSettings.Factory.always(new TransportTask(mock(), mock()))),
            Map.entry("signal", TaskSettings.Factory.always(new SignalTask(mock(), mock()))),
            Map.entry("town_letters", TaskSettings.Factory.always(task(MissionType.TRANSPORT))),
            Map.entry("town_errand", TaskSettings.Factory.always(task(MissionType.TRANSPORT))),
            Map.entry("town_search", TaskSettings.Factory.always(task(MissionType.TRANSPORT))),
            Map.entry("pond_race", TaskSettings.Factory.always(task(MissionType.TRANSPORT))),
            Map.entry("town_repair", TaskSettings.Factory.always(task(MissionType.TRANSPORT))));

    private final MissionConfig config = new MissionConfig(
            Logger.getLogger(MissionConfigTest.class.getName()),
            key -> Optional.ofNullable(ITEMS.get(key)),
            type -> Optional.ofNullable(KINDS.get(type)).map(factory -> new MissionKind(type, factory)));

    @Test
    void theFileIsWrittenOnce() throws IOException {
        List<Mission> missions = this.config.load(this.folder);
        assertEquals(BUNDLED, ids(missions));
        assertSame(RESCUE, missions.get(2).task());
        assertSame(PROBE, missions.get(3).task());
        Mission crystals = missions.getFirst();
        assertEquals("moon_crystal", crystals.id());
        assertTrue(crystals.repeatLast());
        assertEquals(
                List.of(8, 16, 32),
                crystals.stages().stream().map(MissionStage::goal).toList());
        assertEquals(
                List.of(25, 50, 100),
                crystals.stages().stream().map(MissionStage::coins).toList());
        assertEquals(
                new MissionStage.Reward(ITEMS.get("iron_ingot"), 8),
                crystals.stages().getFirst().rewards().getFirst());

        String written = Files.readString(file());
        assertEquals(BUNDLED, ids(this.config.load(this.folder)));
        assertEquals(written, Files.readString(file()));
    }

    @Test
    void newMissionsAreAddedToAnOldFileOnce() throws IOException {
        String crystals =
                mission("moon_crystal", TASK, STAGES.replace("1", "5")).replace("\"x\"", "\"Meine\"");
        String own = mission("rescue_cows", TASK, STAGES);
        Files.writeString(file(), "{\"missions\": [" + own + "," + crystals + "], \"note\": \"mine\"}");

        List<Mission> missions = this.config.load(this.folder);

        assertEquals(
                Stream.concat(Stream.of("rescue_cows", "moon_crystal"), BUNDLED.stream())
                        .distinct()
                        .toList(),
                ids(missions));
        assertEquals("Meine", missions.get(1).name());
        assertEquals(5, missions.get(1).stages().getFirst().goal());
        assertInstanceOf(DeliverTask.class, missions.getFirst().task());
        assertTrue(Files.readString(file()).contains("\"note\": \"mine\""));

        // Deleted by the admin: they stay away
        JsonObject json = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        json.add("missions", new JsonArray());
        Files.writeString(file(), json.toString());
        assertTrue(this.config.load(this.folder).isEmpty());
        assertEquals(json.toString(), Files.readString(file()));
    }

    /** As it is on the servers: everything up to Verdania is known, the admin has changed one and deleted one. */
    @Test
    void theMissionsOfTheTownComeIntoAFileFromBefore() throws IOException {
        this.config.load(this.folder);
        JsonObject old = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        old.getAsJsonArray("missions")
                .asList()
                .removeIf(entry -> isNew(entry.getAsJsonObject().get("id").getAsString()));
        old.getAsJsonArray("known").asList().removeIf(id -> isNew(id.getAsString()));
        old.getAsJsonArray("missions").remove(1);
        old.getAsJsonArray("missions").get(0).getAsJsonObject().addProperty("name", "Meine");
        Files.writeString(file(), old.toString());

        List<Mission> missions = this.config.load(this.folder);

        assertEquals(BUNDLED.stream().filter(id -> !id.equals("mars_ore")).toList(), ids(missions));
        assertEquals("Meine", missions.getFirst().name());
        assertEquals(Set.of(Leader.LUNA), missions.getLast().leaders());
        assertEquals(ids(missions), ids(this.config.load(this.folder)));
    }

    private static boolean isNew(String id) {
        return BUNDLED.indexOf(id) >= BUNDLED.indexOf("quakenburg_tea");
    }

    @Test
    void theOldMissionDoesNotComeBack() throws IOException {
        Files.writeString(file(), "{\"missions\": []}");
        assertEquals(BUNDLED.subList(1, BUNDLED.size()), ids(this.config.load(this.folder)));
    }

    private Path file() {
        return this.folder.resolve(MissionConfig.FILE_NAME);
    }

    private static List<String> ids(List<Mission> missions) {
        return missions.stream().map(Mission::id).toList();
    }

    @Test
    void aBrokenFileStays() throws IOException {
        Path file = this.folder.resolve(MissionConfig.FILE_NAME);
        Files.writeString(file, "{ broken");
        assertEquals(BUNDLED, ids(this.config.load(this.folder)));
        assertEquals("{ broken", Files.readString(file));
    }

    @Test
    void mistakesOnlyCostTheirMission() {
        List<Mission> missions = read(
                mission("good", TASK, STAGES),
                mission("good", TASK, STAGES),
                mission("Bad Id", TASK, STAGES),
                mission("no_stages", TASK, "\"stages\": []"),
                mission("no_task", "\"x\": 1", STAGES),
                mission("kind", TASK.replace("deliver", "rescue"), STAGES),
                mission("item", TASK.replace("diamond", "diamnd"), STAGES),
                mission("zero", TASK, STAGES.replace("1", "0")),
                mission("words", TASK, STAGES.replace("1", "\"many\"")),
                mission("reward", TASK, "\"stages\": [{\"amount\": 1, \"items\": {\"diamond\": 0}}]"),
                "null",
                "5",
                mission("last", TASK, STAGES + ", \"repeatLast\": false"));
        assertEquals(List.of("good", "last"), ids(missions));
        assertTrue(missions.getFirst().repeatLast());
        assertFalse(missions.getLast().repeatLast());
    }

    private static String mission(String id, String task, String stages) {
        return "{\"id\": \"" + id + "\", \"name\": \"x\", " + task + ", " + stages + "}";
    }

    private List<Mission> read(String... missions) {
        String json = "{\"missions\": [" + String.join(",", missions) + "]}";
        return this.config.read(JsonParser.parseString(json).getAsJsonObject());
    }

    /** Every bundled mission can be read, says who has it, and can be reached. */
    @Test
    void theBundledMissionsFitTogether() {
        MissionRules rules = new MissionRules(this.config.load(this.folder));
        assertEquals(BUNDLED, ids(rules.missions()));
        for (Mission mission : rules.missions()) {
            assertEquals(1, mission.leaders().size(), mission.id());
            assertEquals(mission.repeatLast() ? 3 : 1, mission.stages().size(), mission.id());
        }
        assertEquals(Set.of(Leader.ORION), rules.byId("freight").orElseThrow().leaders());
        assertEquals(
                MissionType.COMBAT, rules.byId("defeat_guards").orElseThrow().type());
        assertEquals(
                Map.of("rescue_cows", 3),
                rules.byId("clear_pirates").orElseThrow().requirement().missions());

        // Finish what is unlocked again and again: in the end nothing may be locked
        Map<String, MissionProgress> all = new HashMap<>();
        for (int round = 0; round < 10; round++) {
            for (Mission mission : rules.missions()) {
                if (rules.missing(mission, all).isEmpty()) {
                    all.put(
                            mission.id(),
                            TestMissions.finished(
                                    MissionRules.progress(all, mission).completed() + 1));
                }
            }
        }
        assertEquals(BUNDLED.size(), all.size());
    }

    @Test
    void anEntryFromBeforeKeepsItsLeaders() {
        List<Mission> missions = read(
                mission("own", TASK, STAGES),
                mission("set", TASK + ", \"leader\": \"orion\", \"type\": \"combat\"", STAGES),
                mission("nobody", TASK + ", \"leader\": \"bob\"", STAGES),
                mission("nothing", TASK + ", \"type\": \"sleep\"", STAGES));
        assertEquals(List.of("own", "set"), ids(missions));
        assertEquals(Leader.stationed(), missions.getFirst().leaders());
        assertEquals(MissionType.MINING, missions.getFirst().type());
        assertEquals(Requirement.NONE, missions.getFirst().requirement());
        assertEquals(Set.of(Leader.ORION), missions.getLast().leaders());
        assertEquals(MissionType.COMBAT, missions.getLast().type());
    }

    @Test
    void whatIsMissingInTheFileIsNotRequired() {
        String requires = ", \"requires\": {\"level\": 2, \"missions\": {\"first\": 3, \"deleted\": 1}}";
        List<Mission> missions = read(
                mission("first", TASK, STAGES),
                mission("second", TASK + requires, STAGES),
                mission("level", TASK + ", \"requires\": {\"level\": 11}", STAGES),
                mission("never", TASK + ", \"requires\": {\"missions\": {\"first\": 0}}", STAGES));
        assertEquals(List.of("first", "second"), ids(missions));
        assertEquals(new Requirement(2, Map.of("first", 3)), missions.getLast().requirement());
    }

    @Test
    void aTaskNeedsItsSettings() {
        List<Mission> missions = read(
                mission("target", "\"task\": {\"type\": \"defeat\", \"target\": \"cows\"}", STAGES),
                mission("none", "\"task\": {\"type\": \"defeat\"}", STAGES),
                mission("material", "\"task\": {\"type\": \"repair\", \"target\": \"rover\"}", STAGES),
                mission("items", "\"task\": {\"type\": \"deliver\"}", STAGES),
                mission("good", "\"task\": {\"type\": \"defeat\", \"target\": \"pirates\"}", STAGES));
        assertEquals(List.of("good"), ids(missions));
        assertEquals(Set.of(Leader.LUNA), missions.getFirst().leaders());
    }

    @Test
    void aMissionSaysWhenItFails() {
        List<Mission> missions = read(
                mission("never", TASK, STAGES),
                mission("time", TASK, STAGES + ", \"fail\": {\"minutes\": 1.5}"),
                mission(
                        "both",
                        TASK,
                        STAGES + ", \"fail\": {\"minutes\": 5, \"on\": [\"player_died\", \"rescue_died\"]}"),
                mission("zero", TASK, STAGES + ", \"fail\": {\"minutes\": 0}"),
                mission("reason", TASK, STAGES + ", \"fail\": {\"on\": [\"rain\"]}"),
                mission("stopped", TASK, STAGES + ", \"fail\": {\"on\": [\"stopped\"]}"));
        assertEquals(List.of("never", "time", "both"), ids(missions));
        assertEquals(Failing.NEVER, missions.getFirst().failing());
        assertEquals(new Failing(90_000, Set.of()), missions.get(1).failing());
        assertEquals(
                new Failing(300_000, Set.of(FailReason.PLAYER_DIED, FailReason.RESCUE_DIED)),
                missions.getLast().failing());
    }

    /** An old file keeps its missions as they are: none of them fails. */
    @Test
    void onlyNewEntriesFail() throws IOException {
        Files.writeString(file(), "{\"missions\": [" + mission("rescue_cows", TASK, STAGES) + "]}");
        List<Mission> missions = this.config.load(this.folder);
        assertEquals(Failing.NEVER, missions.getFirst().failing());
        Mission prisoners = missions.stream()
                .filter(mission -> mission.id().equals("free_prisoners"))
                .findFirst()
                .orElseThrow();
        assertTrue(prisoners.failing().hasLimit() && prisoners.failing().isOn(FailReason.RESCUE_DIED));
    }

    @Test
    void aMissionWaitsForItsKind() {
        Map<String, MissionKind> kinds = new HashMap<>();
        MissionConfig late = new MissionConfig(
                Logger.getLogger(MissionConfigTest.class.getName()),
                key -> Optional.empty(),
                type -> Optional.ofNullable(kinds.get(type)));
        String ping = mission("ping", "\"task\": {\"type\": \"ping\"}", STAGES);
        String pong =
                mission("pong", "\"requires\": {\"missions\": {\"ping\": 1}}, \"task\": {\"type\": \"pong\"}", STAGES);
        kinds.put("pong", new MissionKind("pong", TaskSettings.Factory.always(PROBE)));
        List<Mission> missions = late.read(JsonParser.parseString("{\"missions\": [" + ping + "," + pong + "]}")
                .getAsJsonObject());
        assertEquals(List.of("pong"), ids(missions));
        assertEquals(Map.of("ping", 1), missions.getFirst().requirement().missions(), "it can still come");
        assertTrue(late.retry().isEmpty());

        FieldWork work = (player, assignment) -> {};
        kinds.put("ping", new MissionKind("ping", TaskSettings.Factory.always(RESCUE), work));
        List<Mission> found = late.retry();
        assertEquals(List.of("ping"), ids(found));
        assertSame(work, found.getFirst().work());
        assertTrue(late.retry().isEmpty(), "only once");
    }

    // region Far stages and items with money
    private Mission stages(String more, String stages) {
        return this.config.mission(JsonParser.parseString(
                "{\"id\": \"a\", \"name\": \"A\", " + more + TASK + ", \"stages\": [" + stages + "]}"));
    }

    @Test
    void aStageSaysHowFarItIs() {
        Mission mission = stages("", "{\"amount\": 1}, {\"amount\": 1, \"distance\": [300, 500]}");
        assertNull(mission.stages().getFirst().distance());
        assertEquals(new Distance(300, 500), mission.stages().getLast().distance());
        for (String wrong : List.of("[300]", "[500, 300]", "[1, 300]", "[300, 90000]", "[300, null]", "[1, 2, 3]")) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> stages("", "{\"amount\": 1, \"distance\": " + wrong + "}"),
                    wrong);
        }
    }

    @Test
    void onlyTheLastStageHasAnItemWithMoney() {
        String stages = "{\"amount\": 1, \"coins\": 10}, {\"amount\": 1, \"coins\": 25}";
        assertEquals(
                List.of(0, 13),
                stages("", stages).stages().stream().map(MissionStage::coinItem).toList());
        assertEquals(40, stages("\"coinItem\": 40, ", stages).stages().getLast().coinItem());
        assertEquals(0, stages("\"coinItem\": 0, ", stages).stages().getLast().coinItem());
        assertThrows(IllegalArgumentException.class, () -> stages("\"coinItem\": -1, ", stages));
    }

    @Test
    void theFirstStageOfEveryBundledMissionIsNear() {
        List<Mission> missions = this.config.load(this.folder);
        assertTrue(missions.stream()
                .allMatch(mission -> mission.stages().getFirst().distance() == null));
        assertTrue(
                missions.stream().allMatch(mission -> mission.stages().getLast().coinItem() > 0));
        List<Distance> far = missions.stream()
                .flatMap(mission -> mission.stages().stream())
                .map(MissionStage::distance)
                .filter(Objects::nonNull)
                .toList();
        assertTrue(far.size() > 15 && far.stream().allMatch(it -> it.from() >= 300 && it.to() <= 1000));
    }

    /** As it is on the servers: the missions are known, nothing says how far they are. */
    @Test
    void anOldFileGetsTheDistancesOnce() throws IOException {
        this.config.load(this.folder);
        Path file = this.folder.resolve("missions.json");
        String old = Files.readString(file)
                .replaceAll("\\s*\"distances\": true,", "")
                .replaceAll("(?s)\\s*\"distance\": \\[[^]]*],", "")
                .replaceAll("\\s*\"coinItems\": true,", "")
                .replaceAll("\\s*\"coinItem\": \\d+,", "")
                .replace("Funkmasten reparieren", "Meine Masten");
        assertFalse(old.contains("distance"));
        Files.writeString(file, old);
        Mission masts = byId(this.config.load(this.folder), "repair_masts");
        assertEquals("Meine Masten", masts.name());
        assertEquals(new Distance(500, 800), masts.stages().getLast().distance());
        assertEquals(43, masts.stages().getLast().coinItem());

        // An admin does not want them
        Files.writeString(file, Files.readString(file).replaceAll("(?s)\\s*\"distance\": \\[[^]]*]", " \"near\": 1"));
        assertNull(byId(this.config.load(this.folder), "repair_masts")
                .stages()
                .getLast()
                .distance());
    }

    /** Half of the coins would be 50, 60 and 115. */
    @Test
    void anOldFileGetsTheItemsWithMoneyOnce() throws IOException {
        this.config.load(this.folder);
        Path file = this.folder.resolve("missions.json");
        String old = Files.readString(file)
                .replaceAll("\\s*\"coinItems\": true,", "")
                .replaceAll("\\s*\"coinItem\": \\d+,", "")
                .replace(
                        "\"coins\": 120,\n          \"experience\": 350",
                        "\"coins\": 200,\n          \"experience\": 350");
        assertFalse(old.contains("coinItem"));
        Files.writeString(file, old);
        List<Mission> missions = this.config.load(this.folder);
        assertEquals(30, byId(missions, "moon_crystal").stages().getLast().coinItem());
        assertEquals(100, byId(missions, "mars_ore").stages().getLast().coinItem(), "the admin pays more");
        assertEquals(55, byId(missions, "two_planets").stages().getLast().coinItem());

        // An admin does not want them
        Files.writeString(file, Files.readString(file).replaceAll("\\s*\"coinItem\": \\d+", " \"none\": 1"));
        missions = this.config.load(this.folder);
        assertEquals(50, byId(missions, "moon_crystal").stages().getLast().coinItem());
    }

    private static Mission byId(List<Mission> missions, String id) {
        return missions.stream()
                .filter(mission -> mission.id().equals(id))
                .findFirst()
                .orElseThrow();
    }
    // endregion
}
