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
package de.datenente.cyberente.space.vehicles.controls;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * How one player wants to use vehicles. What is not in it is as usual.
 *
 * @param hadOneItem they wanted a single picture in the bar before {@link ControlStyle} knew it
 * @param own only what they changed; an input without actions does nothing
 */
public record OwnControls(boolean hadOneItem, Map<ControlGroup, ControlLayout> own) {

    public static final OwnControls USUAL = new OwnControls(false, Map.of());

    private static final String ONE_ITEM = "one-item";
    private static final String BETWEEN = ";";

    public OwnControls {
        own = Map.copyOf(own);
    }

    /**
     * What is on which input of these vehicles.
     *
     * @param isOneItem the bar has a single picture that opens the menu, instead of one for each action
     */
    public ControlLayout of(ControlGroup group, boolean isOneItem) {
        ControlLayout layout = chosen(group);
        if (!isOneItem) return layout;
        for (VehicleInput slot : VehicleInput.SLOTS) layout = layout.with(slot);
        return layout.with(VehicleInput.SLOT_1, VehicleAction.MENU);
    }

    /** With everything they put into the bar. */
    ControlLayout chosen(ControlGroup group) {
        ControlLayout layout = group.usual();
        ControlLayout changes = this.own.get(group);
        if (changes == null) return layout;
        for (Map.Entry<VehicleInput, List<VehicleAction>> change :
                changes.actions().entrySet()) {
            layout = layout.with(change.getKey(), change.getValue().toArray(VehicleAction[]::new));
        }
        return layout;
    }

    boolean isUsual(ControlGroup group) {
        return !this.own.containsKey(group);
    }

    /** @param action null for nothing */
    OwnControls with(ControlGroup group, VehicleInput input, @Nullable VehicleAction action) {
        ControlLayout before = this.own.getOrDefault(group, ControlLayout.EMPTY);
        return with(group, action == null ? before.with(input) : before.with(input, action));
    }

    private OwnControls with(ControlGroup group, @Nullable ControlLayout changes) {
        Map<ControlGroup, ControlLayout> all = new EnumMap<>(ControlGroup.class);
        all.putAll(this.own);
        if (changes == null) all.remove(group);
        else all.put(group, changes);
        return new OwnControls(this.hadOneItem, all);
    }

    /** Everything as usual for these vehicles. */
    OwnControls reset(ControlGroup group) {
        return with(group, (ControlLayout) null);
    }

    /** {@link ControlStyle} knows it now. */
    OwnControls withoutOneItem() {
        return new OwnControls(false, this.own);
    }

    // region Saving
    /** For the database, for example {@code CAR.JUMP=HORN;SHIP.SLOT_2=}. */
    String write() {
        StringJoiner text = new StringJoiner(BETWEEN);
        if (this.hadOneItem) text.add(ONE_ITEM);
        for (ControlGroup group : ControlGroup.values()) {
            ControlLayout changes = this.own.get(group);
            if (changes == null) continue;
            for (VehicleInput input : VehicleInput.values()) {
                List<VehicleAction> actions = changes.actions().get(input);
                if (actions == null) continue;
                String action = actions.isEmpty() ? "" : actions.getFirst().name();
                text.add(group.name() + "." + input.name() + "=" + action);
            }
        }
        return text.toString();
    }

    /** Leaves out what this version does not know. */
    static OwnControls read(String text) {
        OwnControls controls = USUAL;
        for (String part : text.split(BETWEEN)) {
            if (part.equals(ONE_ITEM)) controls = new OwnControls(true, controls.own);
            String[] words = part.split("[.=]", -1);
            if (words.length != 3) continue;
            Optional<ControlGroup> group = find(ControlGroup.values(), ControlGroup::name, words[0]);
            Optional<VehicleInput> input = find(VehicleInput.values(), VehicleInput::name, words[1]);
            Optional<VehicleAction> action = find(VehicleAction.values(), VehicleAction::name, words[2]);
            if (group.isEmpty() || input.isEmpty() || (action.isEmpty() && !words[2].isEmpty())) continue;
            controls = controls.with(group.get(), input.get(), action.orElse(null));
        }
        return controls;
    }

    private static <T> Optional<T> find(T[] all, Function<T, String> name, String word) {
        return Stream.of(all).filter(one -> name.apply(one).equals(word)).findFirst();
    }
    // endregion
}
