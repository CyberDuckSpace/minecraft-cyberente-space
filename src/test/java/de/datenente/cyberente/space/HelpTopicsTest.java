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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.utils.configuration.JsonFiles;
import java.util.List;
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
                .toList();
        assertEquals(CyberEnteSpace.HELP_TOPICS.stream().map(Feature::id).toList(), names);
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
