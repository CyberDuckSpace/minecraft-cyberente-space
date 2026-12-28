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

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * The missions of {@code missions.json}. The file is written with the bundled ones when it is missing. A mission with a
 * mistake is left out and logged, the others stay; if the whole file cannot be read the bundled ones are used.
 *
 * <p>Missions that are new in an update are added to an existing file once. {@code known} in the file remembers them, so
 * one that an admin deletes stays away.
 */
public final class MissionConfig {

    static final String FILE_NAME = "missions.json";

    private static final String MISSIONS = "missions";
    private static final String KNOWN = "known";

    /** In the files from before {@link #KNOWN}. */
    private static final Set<String> FIRST_MISSIONS = Set.of("moon_crystal");

    /** Fits into the column of the database. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,64}");

    /** A full inventory. */
    private static final int MAX_ITEMS = 36 * 64;

    private static final int MAX_VALUE = 1_000_000;

    private final Logger logger;
    private final Function<String, Optional<MissionItem>> items;
    private final Map<String, TaskSettings.Factory> tasks;
    private final Gson gson = new Gson();

    /**
     * @param items finds an item by its key
     * @param tasks the kinds of tasks by their type
     */
    public MissionConfig(
            Logger logger, Function<String, Optional<MissionItem>> items, Map<String, TaskSettings.Factory> tasks) {
        this.logger = logger;
        this.items = items;
        this.tasks = Map.copyOf(tasks);
    }

    public List<Mission> load(Path dataDirectory) {
        JsonObject bundled = JsonFiles.resource(MissionConfig.class, FILE_NAME, this.logger)
                .orElseThrow(() -> new IllegalStateException(FILE_NAME + " is missing in the jar"));
        Path file = dataDirectory.resolve(FILE_NAME);
        if (!file.toFile().exists()) {
            JsonFiles.write(file, bundled, this.logger);
            return read(bundled);
        }
        JsonObject own = JsonFiles.file(file, this.logger).orElse(null);
        if (own == null) return read(bundled);
        if (addNew(own, bundled)) JsonFiles.write(file, own, this.logger);
        return read(own);
    }

    /** Adds bundled missions the file does not know yet, at the end. Whether something changed. */
    static boolean addNew(JsonObject own, JsonObject bundled) {
        if (!(own.get(MISSIONS) instanceof JsonArray missions)) return false;
        Set<String> known = own.get(KNOWN) instanceof JsonArray ids ? texts(ids) : new LinkedHashSet<>(FIRST_MISSIONS);
        boolean changed = false;
        for (JsonElement mission : bundled.getAsJsonArray(MISSIONS)) {
            String id = id(mission);
            if (!known.add(id)) continue;
            changed = true;
            // The admin has made one with this id
            if (missions.asList().stream().noneMatch(entry -> id.equals(id(entry)))) missions.add(mission);
        }
        if (!changed) return false;
        JsonArray ids = new JsonArray();
        known.forEach(ids::add);
        own.add(KNOWN, ids);
        return true;
    }

    private static Set<String> texts(JsonArray array) {
        Set<String> texts = new LinkedHashSet<>();
        for (JsonElement element : array) {
            if (element.isJsonPrimitive()) texts.add(element.getAsString());
        }
        return texts;
    }

    private static @Nullable String id(JsonElement mission) {
        return mission instanceof JsonObject entry && entry.get("id") instanceof JsonPrimitive id
                ? id.getAsString()
                : null;
    }

    List<Mission> read(JsonObject json) {
        List<Mission> missions = new ArrayList<>();
        if (!(json.get(MISSIONS) instanceof JsonArray entries)) {
            this.logger.warning(FILE_NAME + " has no list \"missions\"");
            return missions;
        }
        for (JsonElement entry : entries) {
            try {
                Mission mission = mission(this.gson.fromJson(entry, Entry.class));
                check(missions.stream().noneMatch(other -> other.id().equals(mission.id())), "the id is there twice");
                missions.add(mission);
            } catch (JsonParseException | IllegalArgumentException ex) {
                this.logger.warning("Skipping a mission in " + FILE_NAME + ": " + ex.getMessage() + " in " + entry);
            }
        }
        return missions.stream().map(mission -> reachable(mission, missions)).toList();
    }

    /** A mission that is needed for another one can be deleted by the admin: then it is not needed any more. */
    private Mission reachable(Mission mission, List<Mission> all) {
        Map<String, Integer> needed = new HashMap<>(mission.requirement().missions());
        needed.keySet().retainAll(all.stream().map(Mission::id).toList());
        if (needed.size() == mission.requirement().missions().size()) return mission;
        this.logger.warning(mission.id() + " in " + FILE_NAME + " requires a mission that is not there, ignoring that");
        return mission.with(new Requirement(mission.requirement().level(), Map.copyOf(needed)));
    }

    private Mission mission(@Nullable Entry entry) {
        check(entry != null && entry.id != null && ID.matcher(entry.id).matches(), "\"id\" needs a-z, 0-9 and _");
        check(entry.name != null && !entry.name.isBlank(), "\"name\" is missing");
        check(entry.stages != null && !entry.stages.isEmpty(), "\"stages\" is empty");
        List<MissionStage> stages = new ArrayList<>();
        for (Stage stage : entry.stages) {
            check(stage != null, "a stage is empty");
            stages.add(stage(stages.size() + 1, stage));
        }
        MissionTask task = task(entry.task);
        return new Mission(
                entry.id,
                entry.name,
                entry.description == null ? "" : entry.description,
                entry.type == null ? task.defaultType() : type(entry.type),
                entry.leader == null ? task.defaultLeaders() : Set.of(leader(entry.leader)),
                requirement(entry.requires),
                task,
                !Boolean.FALSE.equals(entry.repeatLast),
                List.copyOf(stages));
    }

    private MissionTask task(@Nullable Task task) {
        check(task != null && task.type != null, "\"task\" has no \"type\"");
        TaskSettings.Factory factory = this.tasks.get(task.type);
        check(factory != null, "there is no task \"" + task.type + "\"");
        List<MissionStage.Reward> items = new ArrayList<>(items(task.items));
        if (task.item != null) items.add(new MissionStage.Reward(item(task.item), 1));
        return factory.create(new TaskSettings(List.copyOf(items), task.target, task.from, task.to));
    }

    private static MissionType type(String id) {
        return MissionType.byId(id).orElseThrow(() -> new IllegalArgumentException("there is no type \"" + id + "\""));
    }

    private static Leader leader(String id) {
        return Leader.byId(id).orElseThrow(() -> new IllegalArgumentException("there is no leader \"" + id + "\""));
    }

    private static Requirement requirement(@Nullable Requires requires) {
        if (requires == null) return Requirement.NONE;
        int level = requires.level == null ? 1 : requires.level;
        check(level >= 1 && level <= MissionLevel.MAX, "\"level\" is not between 1 and " + MissionLevel.MAX);
        Map<String, Integer> missions = requires.missions == null ? Map.of() : requires.missions;
        missions.values()
                .forEach(times -> check(times != null && times >= 1, "a number in \"requires\" is less than 1"));
        return new Requirement(level, Map.copyOf(missions));
    }

    private List<MissionStage.Reward> items(@Nullable Map<String, Integer> entries) {
        if (entries == null) return List.of();
        return entries.entrySet().stream()
                .map(entry -> new MissionStage.Reward(item(entry.getKey()), amount(entry.getValue())))
                .toList();
    }

    private MissionStage stage(int number, Stage stage) {
        check(stage.coins >= 0 && stage.coins <= MAX_VALUE, "\"coins\" is not between 0 and " + MAX_VALUE);
        check(
                stage.experience >= 0 && stage.experience <= MAX_VALUE,
                "\"experience\" is not between 0 and " + MAX_VALUE);
        return new MissionStage(number, amount(stage.amount), stage.coins, stage.experience, items(stage.items));
    }

    private MissionItem item(@Nullable String key) {
        return Optional.ofNullable(key)
                .flatMap(this.items)
                .orElseThrow(() -> new IllegalArgumentException("there is no item \"" + key + "\""));
    }

    private static int amount(@Nullable Integer amount) {
        check(amount != null && amount >= 1 && amount <= MAX_ITEMS, "an amount is not between 1 and " + MAX_ITEMS);
        return amount;
    }

    private static void check(boolean valid, String problem) {
        if (!valid) throw new IllegalArgumentException(problem);
    }

    // region File
    private static final class Entry {
        @Nullable String id;

        @Nullable String name;

        @Nullable String description;

        @Nullable String type;

        @Nullable String leader;

        @Nullable Requires requires;

        @Nullable Task task;

        // Missing = true
        @Nullable Boolean repeatLast;

        @Nullable List<@Nullable Stage> stages;
    }

    private static final class Task {
        @Nullable String type;

        // One of the two, both together is fine as well
        @Nullable String item;

        @Nullable Map<String, Integer> items;

        @Nullable String target;

        // Planets, with or without X and Z
        @Nullable String from;

        @Nullable String to;
    }

    private static final class Requires {
        @Nullable Integer level;

        @Nullable Map<String, Integer> missions;
    }

    private static final class Stage {
        @Nullable Integer amount;

        int coins;
        int experience;

        @Nullable Map<String, Integer> items;
    }
    // endregion
}
