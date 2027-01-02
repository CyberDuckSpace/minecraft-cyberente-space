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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.CyberEnteSpace;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** Every command in our texts and in our help is one of the server, so a click types it. */
final class CommandTextChecks {

    private final SpaceServerTest test;
    private final Messages messages;

    CommandTextChecks(SpaceServerTest test, Messages messages) {
        this.test = test;
        this.messages = messages;
    }

    void run() {
        this.test.check("commands in our texts exist", this::findsAllCommands);
        this.test.check("commands in the help exist", this::findsThoseOfTheHelp);
    }

    private void findsAllCommands() {
        List<String> broken = new ArrayList<>();
        for (String key : this.messages.keys()) {
            for (String line : this.messages.rawLines(key)) broken(this.messages.format(line), broken);
        }
        isFine(broken);
    }

    private void findsThoseOfTheHelp() throws Exception {
        List<String> broken = new ArrayList<>();
        try (InputStreamReader file = new InputStreamReader(
                CyberEnteSpace.class.getResourceAsStream("/storage/help.json"), StandardCharsets.UTF_8)) {
            for (JsonElement topic :
                    JsonParser.parseReader(file).getAsJsonObject().getAsJsonArray("topics")) {
                for (JsonElement line : topic.getAsJsonObject().getAsJsonArray("lines")) {
                    String text = line instanceof JsonObject object
                            ? object.get("text").getAsString()
                            : line.getAsString();
                    broken(this.messages.format(text), broken);
                }
            }
        }
        isFine(broken);
    }

    private static void isFine(List<String> broken) {
        SpaceServerTest.isTrue(broken.isEmpty(), "no commands: " + broken);
    }

    /** What is written like a command, but the server does not know it, or not all of it. */
    private static void broken(Component text, List<String> found) {
        // Some have a click of their own around them
        if (text.clickEvent() != null) return;
        String plain = PlainTextComponentSerializer.plainText().serialize(text);
        boolean isCommand = NamedTextColor.YELLOW.equals(text.color()) && plain.matches("/[a-z].*");
        if (!isCommand) {
            text.children().forEach(child -> broken(child, found));
        } else if (!isClickable(text.children(), plain)) {
            found.add(plain);
        }
    }

    private static boolean isClickable(List<Component> children, String all) {
        return children.stream()
                .filter(child -> child.clickEvent() != null)
                .anyMatch(child ->
                        all.equals(PlainTextComponentSerializer.plainText().serialize(child)));
    }
}
