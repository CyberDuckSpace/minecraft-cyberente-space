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
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.nio.file.Path;
import java.util.ArrayList;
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

    /** The kind that needs an item. */
    private static final String DELIVER = "deliver";

    /** Fits into the column of the database. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,64}");

    /** A full inventory. */
    private static final int MAX_ITEMS = 36 * 64;

    private static final int MAX_VALUE = 1_000_000;

    private final Logger logger;
    private final Messages messages;
    private final Function<String, Optional<MissionItem>> items;
    private final Map<String, MissionTask> tasks;
    private final Gson gson = new Gson();

    /**
     * @param items finds an item by its key
     * @param tasks the other kinds of tasks by their type
     */
    public MissionConfig(
            Logger logger,
            Messages messages,
            Function<String, Optional<MissionItem>> items,
            Map<String, MissionTask> tasks) {
        this.logger = logger;
        this.messages = messages;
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
        return List.copyOf(missions);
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
        String description = entry.description == null ? "" : entry.description;
        return new Mission(
                entry.id,
                entry.name,
                description,
                task(entry.task),
                !Boolean.FALSE.equals(entry.repeatLast),
                List.copyOf(stages));
    }

    private MissionTask task(@Nullable Task task) {
        check(task != null && task.type != null, "\"task\" has no \"type\"");
        if (DELIVER.equals(task.type)) return new DeliverTask(this.messages, item(task.item));
        MissionTask other = this.tasks.get(task.type);
        check(other != null, "there is no task \"" + task.type + "\"");
        return other;
    }

    private MissionStage stage(int number, Stage stage) {
        check(stage.coins >= 0 && stage.coins <= MAX_VALUE, "\"coins\" is not between 0 and " + MAX_VALUE);
        check(
                stage.experience >= 0 && stage.experience <= MAX_VALUE,
                "\"experience\" is not between 0 and " + MAX_VALUE);
        List<MissionStage.Reward> rewards = new ArrayList<>();
        if (stage.items != null) {
            stage.items.forEach((key, amount) -> rewards.add(new MissionStage.Reward(item(key), amount(amount))));
        }
        return new MissionStage(number, amount(stage.amount), stage.coins, stage.experience, List.copyOf(rewards));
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

        @Nullable Task task;

        // Missing = true
        @Nullable Boolean repeatLast;

        @Nullable List<@Nullable Stage> stages;
    }

    private static final class Task {
        @Nullable String type;

        @Nullable String item;
    }

    private static final class Stage {
        @Nullable Integer amount;

        int coins;
        int experience;

        @Nullable Map<String, Integer> items;
    }
    // endregion
}
