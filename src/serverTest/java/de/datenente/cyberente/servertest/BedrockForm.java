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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * What Geyser makes of a dialog, and what it sends back: a list of buttons, the way out as the last one. The X in the corner
 * does the same as the way out, on a question it means no. The same class is in all plugins that need it.
 */
final class BedrockForm {

    private static final String DIALOG = "net.minecraft.server.dialog.";
    private static final String GETTER = DIALOG + "action.Action$ValueGetter";

    /** With more than this the buttons are far below the text on a phone. */
    private static final int MAX_TEXT = 700;

    /** With so few one only reads. */
    private static final int READING = 2;

    /** The name of a message that is missing, as a line of its own. */
    private static final Pattern KEY = Pattern.compile("(?m)^[a-z-]+(\\.[a-z-]+)+$");

    private final BedrockPlayer player;
    private final Object dialog;

    /** As the player finds them when the form opens. */
    private final Map<String, Object> typed = new HashMap<>();

    BedrockForm(BedrockPlayer player, Object dialog) throws ReflectiveOperationException {
        this.player = player;
        this.dialog = dialog;
        for (Object input : list(common(), "inputs")) {
            this.typed.put((String) TestPlayer.call(input, "key"), initial(TestPlayer.call(input, "control")));
        }
    }

    private static Object initial(Object control) throws ReflectiveOperationException {
        return switch (control.getClass().getSimpleName()) {
            case "TextInput" -> TestPlayer.call(control, "initial");
            case "SingleOptionInput" -> {
                List<?> options = list(control, "entries");
                for (Object option : options) {
                    if ((boolean) TestPlayer.call(option, "initial")) yield TestPlayer.call(option, "id");
                }
                yield TestPlayer.call(options.getFirst(), "id");
            }
            case "NumberRangeInput" -> {
                Object range = TestPlayer.call(control, "rangeInfo");
                Optional<?> initial = (Optional<?>) TestPlayer.call(range, "initial");
                yield initial.isPresent() ? initial.get() : TestPlayer.call(range, "start");
            }
            default -> throw new AssertionError("an input Bedrock does not know: " + control);
        };
    }

    // region What he sees
    String title() throws ReflectiveOperationException {
        return text(TestPlayer.call(common(), "title"));
    }

    /** Above the buttons, with the names of the fields. */
    String text() throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        for (Object body : list(common(), "body")) lines.add(text(TestPlayer.call(body, "contents")));
        for (Object input : list(common(), "inputs")) {
            lines.add(text(TestPlayer.call(TestPlayer.call(input, "control"), "label")));
        }
        return String.join("\n\n", lines);
    }

    /** With the way out as the last one; a second line is the hint. */
    List<String> buttons() throws ReflectiveOperationException {
        List<String> labels = new ArrayList<>();
        for (Object button : all()) labels.add(label(button));
        return labels;
    }

    boolean has(String button) throws ReflectiveOperationException {
        return buttons().stream().anyMatch(label -> label.contains(button));
    }

    /** Everything he can read. */
    String all(String between) throws ReflectiveOperationException {
        return title() + between + text() + between + String.join(between, buttons());
    }

    /** What nobody can read, understand or use on Bedrock; empty if the form is fine. */
    List<String> problems() throws ReflectiveOperationException {
        List<String> problems = new ArrayList<>();
        if (title().isBlank()) problems.add("no title");
        if (all().size() > READING && text().length() > MAX_TEXT)
            problems.add("a text of " + text().length() + " letters");
        // The client has no pictures of the game in texts
        if (this.dialog.toString().contains("ObjectContents")) problems.add("a picture");
        if (KEY.matcher(all("\n")).find()) problems.add("a key instead of a text");
        // Geyser shows it again right after the click, and its buttons are used up by then
        if (comesBack()) problems.add("an old form that comes back");
        for (Object button : all()) {
            String label = label(button);
            if (label.isBlank()) problems.add("an empty button");
        }
        return problems;
    }

    /**
     * What a button says to Java when the mouse is on it, and to nobody here. Core puts a short line on the button, a
     * long one above the buttons or behind a button for all of them.
     */
    List<String> lostHints() throws ReflectiveOperationException {
        List<String> lost = new ArrayList<>();
        for (Object button : all()) {
            String hint = tooltip(button);
            // Several lines are a list of what comes behind the button
            if (hint == null || hint.contains("\n") || label(button).contains(hint)) continue;
            if (text().contains(hint) || has("Erkl\u00E4rungen")) continue;
            lost.add("the hint of \"" + label(button) + "\" is lost: " + hint);
        }
        return lost;
    }

    /** Whether it has fields: then the X counts as the first button. */
    boolean asks() {
        return !this.typed.isEmpty();
    }

    /** What Java would keep open. */
    private boolean comesBack() throws ReflectiveOperationException {
        return TestPlayer.call(common(), "afterAction").toString().equals("NONE");
    }
    // endregion

    // region What he does
    /**
     * Fills in a field.
     *
     * @param value a text, the id of a choice or a {@link Float}
     */
    BedrockForm type(String key, Object value) {
        if (this.typed.replace(key, value) == null) throw new AssertionError("no field " + key + ": " + this.typed);
        return this;
    }

    /** Presses the button; once more it is an answer to a form that is gone. */
    void press(String button) throws Exception {
        for (Object one : all()) {
            if (!label(one).contains(button)) continue;
            answer(one);
            return;
        }
        throw new AssertionError("no button \"" + button + "\", but " + all(" | "));
    }

    /** Presses the button at this place, from 0. */
    void press(int place) throws Exception {
        answer(all().get(place));
    }

    /** The X in the corner. */
    void close() throws Exception {
        answer(way());
    }

    private void answer(@Nullable Object button) throws Exception {
        Map<String, Object> values = new HashMap<>();
        for (Map.Entry<String, Object> field : this.typed.entrySet()) {
            values.put(field.getKey(), value(field.getValue()));
        }
        Optional<?> action = button == null ? Optional.empty() : (Optional<?>) TestPlayer.call(button, "action");
        Optional<?> click = action.isEmpty()
                ? Optional.empty()
                : (Optional<?>) TestPlayer.call(action.get(), "createAction", values);
        this.player.answer(click.orElse(null), comesBack() && button != way() ? this : null);
    }

    private static Object value(Object typed) throws ReflectiveOperationException {
        Class<?> getter = Class.forName(GETTER);
        if (typed instanceof String text) return TestPlayer.call(getter, "of", text);
        Object number = TestPlayer.call(Class.forName("net.minecraft.nbt.FloatTag"), "valueOf", typed);
        InvocationHandler answers = (self, method, args) -> method.getName().equals("asTag") ? number : typed + "";
        return Proxy.newProxyInstance(getter.getClassLoader(), new Class<?>[] {getter}, answers);
    }
    // endregion

    // region Dialog
    private Object common() throws ReflectiveOperationException {
        return TestPlayer.call(this.dialog, "common");
    }

    private Stream<Object> named(String... names) throws ReflectiveOperationException {
        List<Object> found = new ArrayList<>();
        for (String name : names) {
            Object value = TestPlayer.call(this.dialog, name);
            switch (value) {
                case Optional<?> maybe -> maybe.ifPresent(found::add);
                case List<?> all -> found.addAll(all);
                default -> found.add(value);
            }
        }
        return found.stream();
    }

    private List<Object> all() throws ReflectiveOperationException {
        return switch (kind()) {
            case "MultiActionDialog" -> named("actions", "exitAction").toList();
            case "ConfirmationDialog" -> named("yesButton", "noButton").toList();
            case "NoticeDialog" -> named("action").toList();
            default -> throw new AssertionError("a dialog we do not use: " + this.dialog);
        };
    }

    private @Nullable Object way() throws ReflectiveOperationException {
        return switch (kind()) {
            case "MultiActionDialog" -> named("exitAction").findFirst().orElse(null);
            case "ConfirmationDialog" -> named("noButton").findFirst().orElseThrow();
            default -> named("action").findFirst().orElseThrow();
        };
    }

    private String kind() {
        return this.dialog.getClass().getSimpleName();
    }

    private static List<?> list(Object owner, String name) throws ReflectiveOperationException {
        return (List<?>) TestPlayer.call(owner, name);
    }

    private static String label(Object button) throws ReflectiveOperationException {
        return text(TestPlayer.call(TestPlayer.call(button, "button"), "label"));
    }

    private static @Nullable String tooltip(Object button) throws ReflectiveOperationException {
        Optional<?> hint = (Optional<?>) TestPlayer.call(TestPlayer.call(button, "button"), "tooltip");
        return hint.isEmpty() ? null : text(hint.get());
    }

    private static String text(Object component) throws ReflectiveOperationException {
        return (String) TestPlayer.call(component, "getString");
    }
    // endregion
}
