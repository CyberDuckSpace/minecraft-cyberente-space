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

/**
 * Adds the resin of Verdania to the prices of the modules in a {@code suit.json} from before, once: a mark in the file says so,
 * and what an admin changes afterwards stays. Only for levels that cost the same as in the bundled file otherwise.
 */
final class ModuleResin {

    private static final String MARK = "resin";
    private static final String MODULES = "modules";
    private static final String RESIN = "resin";

    private ModuleResin() {}

    /** Whether something changed. */
    static boolean add(JsonObject own, JsonObject template) {
        if (own.has(MARK) || !(own.get(MODULES) instanceof JsonObject modules)) return false;
        own.addProperty(MARK, true);
        template.getAsJsonObject(MODULES).entrySet().forEach(module -> {
            if (modules.get(module.getKey()) instanceof JsonArray levels) {
                add(levels, module.getValue().getAsJsonArray());
            }
        });
        return true;
    }

    private static void add(JsonArray levels, JsonArray models) {
        for (int index = 0; index < Math.min(levels.size(), models.size()); index++) {
            JsonObject before = models.get(index).getAsJsonObject().deepCopy();
            JsonElement resin = before.remove(RESIN);
            if (resin != null && levels.get(index).equals(before)) {
                levels.get(index).getAsJsonObject().add(RESIN, resin);
            }
        }
    }
}
