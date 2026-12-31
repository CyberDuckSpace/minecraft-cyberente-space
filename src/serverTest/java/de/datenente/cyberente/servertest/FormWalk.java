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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Presses every button of every form once, wherever they lead, and writes down what cannot be read or used on Bedrock. Buttons that
 * are named as before are the same. The same class is in all plugins that need it.
 */
final class FormWalk {

    private final List<String> not = new ArrayList<>(List.of("Zurück", "Schließen"));

    private static final int DEPTH = 6;

    private final BedrockPlayer player;
    private final Set<String> seen = new LinkedHashSet<>();
    private final List<String> problems = new ArrayList<>();

    /** @param not parts of buttons that would end the walk or change the server */
    FormWalk(BedrockPlayer player, String... not) {
        this.player = player;
        this.not.addAll(List.of(not));
    }

    Set<String> seen() {
        return this.seen;
    }

    List<String> problems() {
        return this.problems;
    }

    void from(String command) throws Exception {
        this.player.command(command);
        BedrockForm first = this.player.newest();
        // With nothing to show there is a line in the chat
        if (first != null) visit(first, "/" + command, 0);
        else if (this.player.chat().isBlank()) this.problems.add("/" + command + " does nothing");
    }

    private void visit(BedrockForm form, String way, int depth) throws Exception {
        List<String> buttons = form.buttons();
        if (!this.seen.add(form.title() + ": " + String.join(", ", buttons).replace('\n', '/'))) return;
        form.problems().forEach(problem -> this.problems.add(way + ": " + problem));
        form.lostHints().forEach(hint -> this.problems.add(way + ": " + hint));
        // Without a way out only the X is left
        if (depth > 0 && !form.asks() && buttons.stream().noneMatch(FormWalk::isWayOut))
            this.problems.add(way + ": no way out");
        if (depth == DEPTH) return;
        for (String button : buttons) {
            if (this.not.stream().anyMatch(button::contains)) continue;
            form.press(button);
            @Nullable BedrockForm next = this.player.newest();
            if (next != null) visit(next, way + " > " + button.replace('\n', '/'), depth + 1);
        }
    }

    private static boolean isWayOut(String button) {
        return button.contains("Zurück") || button.contains("Schließen") || button.contains("Abbrechen");
    }
}
