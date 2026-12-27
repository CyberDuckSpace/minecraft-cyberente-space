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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MissionConfigTest {

    private static final Map<String, MissionItem> ITEMS = Stream.of(
                    "cyberente:moon_crystal", "iron_ingot", "gold_ingot", "diamond")
            .collect(Collectors.toMap(key -> key, key -> mock(MissionItem.class)));

    private static final String STAGES = "\"stages\": [{\"amount\": 1}]";
    private static final String TASK = "\"task\": {\"type\": \"deliver\", \"item\": \"diamond\"}";

    @TempDir
    Path folder;

    private final MissionConfig config = new MissionConfig(
            Logger.getLogger(MissionConfigTest.class.getName()), key -> Optional.ofNullable(ITEMS.get(key)));

    @Test
    void theFileIsWrittenOnce() throws IOException {
        List<Mission> missions = this.config.load(this.folder);
        assertEquals(1, missions.size());
        Mission crystals = missions.getFirst();
        assertEquals("moon_crystal", crystals.id());
        assertTrue(crystals.repeatLast());
        assertEquals(
                List.of(8, 16, 32),
                crystals.stages().stream().map(MissionStage::goal).toList());
        assertEquals(
                List.of(10, 25, 60),
                crystals.stages().stream().map(MissionStage::coins).toList());
        assertEquals(
                new MissionStage.Reward(ITEMS.get("iron_ingot"), 8),
                crystals.stages().getFirst().rewards().getFirst());

        Files.writeString(this.folder.resolve(MissionConfig.FILE_NAME), "{\"missions\": []}");
        assertTrue(this.config.load(this.folder).isEmpty());
    }

    @Test
    void aBrokenFileStays() throws IOException {
        Path file = this.folder.resolve(MissionConfig.FILE_NAME);
        Files.writeString(file, "{ broken");
        assertEquals(1, this.config.load(this.folder).size());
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
        assertEquals(List.of("good", "last"), missions.stream().map(Mission::id).toList());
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
}
