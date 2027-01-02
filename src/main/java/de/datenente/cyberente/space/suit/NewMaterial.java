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
package de.datenente.cyberente.space.suit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Adds a new material to the prices in a {@code suit.json} from before, once: a mark in the file says so, and what an admin
 * changes afterwards stays. Only for levels that cost the same as in the bundled file otherwise.
 */
enum NewMaterial {

    /** Of Verdania. */
    RESIN("resin", List.of("modules")),

    /** Of the animals of Mars. */
    SCUTES("scutes", List.of("modules", "improvements"));

    /** In a price, and the mark. */
    private final String id;

    private final List<String> parts;

    NewMaterial(String id, List<String> parts) {
        this.id = id;
        this.parts = parts;
    }

    /** All of them. Whether something changed. */
    static boolean addAll(JsonObject own, JsonObject template) {
        boolean isChanged = false;
        for (NewMaterial material : values()) isChanged |= material.add(own, template);
        return isChanged;
    }

    private boolean add(JsonObject own, JsonObject template) {
        if (own.has(this.id) || !(own.get("modules") instanceof JsonObject)) return false;
        own.addProperty(this.id, true);
        for (String part : this.parts) {
            if (!(own.get(part) instanceof JsonObject entries)) continue;
            for (Map.Entry<String, JsonElement> model :
                    template.getAsJsonObject(part).entrySet()) {
                JsonArray levels = levels(entries.get(model.getKey()));
                if (levels != null) add(levels, levels(model.getValue()));
            }
        }
        return true;
    }

    /** A module is the list itself, an improvement has it beside its values. */
    private static @Nullable JsonArray levels(@Nullable JsonElement entry) {
        if (entry instanceof JsonObject improvement) return levels(improvement.get("levels"));
        return entry instanceof JsonArray levels ? levels : null;
    }

    private void add(JsonArray levels, JsonArray models) {
        for (int index = 0; index < Math.min(levels.size(), models.size()); index++) {
            JsonObject before = models.get(index).getAsJsonObject().deepCopy();
            JsonElement amount = before.remove(this.id);
            // Those that came later are not in the own file yet
            for (NewMaterial later : values()) if (later.ordinal() > ordinal()) before.remove(later.id);
            if (amount != null && levels.get(index).equals(before)) {
                levels.get(index).getAsJsonObject().add(this.id, amount);
            }
        }
    }
}
