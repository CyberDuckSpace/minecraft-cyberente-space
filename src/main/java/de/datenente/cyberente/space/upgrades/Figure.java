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
package de.datenente.cyberente.space.upgrades;

import com.google.gson.JsonParseException;
import de.datenente.cyberente.utils.configuration.JsonPart;

/**
 * One number of a device that gets better.
 *
 * @param key in {@code upgrades.json}
 * @param usual without a level, in the unit of the file
 * @param limit the best a file may have: what a server and a fair fight can take. Smaller than {@code usual} if less is better
 * @param isWhole whether it is a whole number
 * @param shown a player reads it times this
 */
public record Figure(String key, double usual, double limit, boolean isWhole, double shown) {

    public static Figure whole(String key, int usual, int limit) {
        return new Figure(key, usual, limit, true, 1);
    }

    public static Figure decimal(String key, double usual, double limit) {
        return new Figure(key, usual, limit, false, 1);
    }

    /** The same number, but players read it times this, for example hearts instead of damage. */
    public Figure shownTimes(double factor) {
        return new Figure(this.key, this.usual, this.limit, this.isWhole, factor);
    }

    /** @throws JsonParseException if it is missing or out of its limits */
    double read(JsonPart level) {
        double min = Math.min(this.usual, this.limit);
        double max = Math.max(this.usual, this.limit);
        return this.isWhole ? level.number(this.key, (int) min, (int) max) : level.decimal(this.key, min, max);
    }

    String text(double number) {
        return Numbers.text(number * this.shown);
    }
}
