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
package de.datenente.cyberente.space;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.commands.help.HelpGroup;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

/** The help topics this plugin adds to {@code /cyberente help}. */
class HelpTopicsTest {

    static final JsonObject HELP = JsonFiles.resource(
                    CyberEnteSpace.class, "help.json", Logger.getLogger(HelpTopicsTest.class.getName()))
            .orElseThrow();

    @Test
    void theVehicleTopicNeedsThePermissionOfTheCommand() {
        JsonObject vehicle = HELP.getAsJsonArray("topics").get(0).getAsJsonObject();
        assertEquals("vehicle", vehicle.get("name").getAsString());
        assertEquals("fahrzeug", vehicle.getAsJsonArray("aliases").get(0).getAsString());
        assertEquals(VehicleCommand.PERMISSION, vehicle.get("permission").getAsString());
    }

    /** The topics of features that can be switched are found by the name of the feature. */
    @Test
    void switchedTopicsAreNamedLikeTheirFeature() {
        List<String> names = HELP.getAsJsonArray("topics").asList().stream()
                .map(topic -> topic.getAsJsonObject().get("name").getAsString())
                .filter(name -> !name.equals(CommandSetup.BUILD_TOPIC))
                .toList();
        assertEquals(
                CommandSetup.HELP_TOPICS.stream().map(CommandSetup::helpTopic).toList(), names);
    }

    /** Topics and lines of a feature name it by its id; {@code partyMissions} is there while Core has parties. */
    @Test
    void featuresAreNamedByTheirId() {
        Set<String> known =
                new HashSet<>(Arrays.stream(Feature.values()).map(Feature::id).toList());
        known.add("partyMissions");
        for (JsonElement topic : HELP.getAsJsonArray("topics")) {
            List<JsonElement> parts = new ArrayList<>(
                    topic.getAsJsonObject().getAsJsonArray("lines").asList());
            parts.add(topic);
            for (JsonElement part : parts) {
                if (!(part instanceof JsonObject object) || !object.has("feature")) continue;
                String feature = object.get("feature").getAsString();
                assertTrue(known.contains(feature), feature);
            }
        }
    }

    /** A line with a feature is hidden until its feature is registered, so every one must be. */
    @Test
    void everyFeatureOfALineIsRegistered() {
        Set<String> registered =
                new HashSet<>(CommandSetup.HELP_LINES.stream().map(Feature::id).toList());
        registered.add(CommandSetup.PARTY_MISSIONS);
        for (JsonElement topic : HELP.getAsJsonArray("topics")) {
            for (JsonElement line : topic.getAsJsonObject().getAsJsonArray("lines")) {
                if (!(line instanceof JsonObject object) || !object.has("feature")) continue;
                String feature = object.get("feature").getAsString();
                assertTrue(registered.contains(feature), feature);
            }
        }
    }

    /** Every topic has its place in the menu of CyberEnte, whose groups have other names than the topics. */
    @Test
    void topicsAreInAGroup() {
        for (JsonElement element : HELP.getAsJsonArray("topics")) {
            JsonObject topic = element.getAsJsonObject();
            String name = topic.get("name").getAsString();
            assertTrue(HelpGroup.find(topic.get("group").getAsString()).isPresent(), name);
            assertTrue(topic.has("order"), name);
            assertTrue(HelpGroup.find(name).isEmpty(), name);
            for (JsonElement alias : topic.getAsJsonArray("aliases")) {
                assertTrue(HelpGroup.find(alias.getAsString()).isEmpty(), name);
            }
            JsonObject first = topic.getAsJsonArray("lines").get(0).getAsJsonObject();
            assertEquals("section", first.get("type").getAsString(), name);
        }
    }

    @Test
    void linesAreValidMiniMessage() {
        MiniMessage strict = MiniMessage.builder().strict(true).build();
        for (JsonElement topic : HELP.getAsJsonArray("topics")) {
            assertFalse(topic.getAsJsonObject().getAsJsonArray("lines").isEmpty());
            for (JsonElement line : topic.getAsJsonObject().getAsJsonArray("lines")) {
                // A line of a feature is an object
                String text =
                        line.isJsonObject() ? line.getAsJsonObject().get("text").getAsString() : line.getAsString();
                assertDoesNotThrow(() -> strict.deserialize(text), text);
            }
        }
    }
}
