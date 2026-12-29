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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The levels that are saved in an item or a ship. Nothing of it is ever thrown away: also what this version does not know is
 * saved again.
 *
 * @param single from before each value had a level of its own: it counts for all of them. 0 if there was none
 * @param values by the id of the value
 * @param unread what is no level
 */
public record Levels(int single, SortedMap<String, Integer> values, List<String> unread) {

    public static final Levels NONE = single(0);

    private static final String SEPARATOR = ",";
    private static final Pattern ENTRY = Pattern.compile("([a-z_]+)=(\\d{1,3})");

    public Levels {
        single = Math.max(0, single);
        values = Collections.unmodifiableSortedMap(new TreeMap<>(values));
        unread = List.copyOf(unread);
    }

    /** One level for everything. */
    public static Levels single(int level) {
        return new Levels(level, new TreeMap<>(), List.of());
    }

    /** @param text see {@link #text()} */
    static Levels read(int single, String text) {
        SortedMap<String, Integer> values = new TreeMap<>();
        List<String> unread = new ArrayList<>();
        for (String entry : text.split(SEPARATOR)) {
            Matcher matcher = ENTRY.matcher(entry);
            if (matcher.matches()) values.merge(matcher.group(1), Integer.parseInt(matcher.group(2)), Math::max);
            else if (!entry.isEmpty()) unread.add(entry);
        }
        return new Levels(single, values, unread);
    }

    /** All but the single one, for example {@code damage=3,range=2}. */
    String text() {
        Stream<String> known = this.values.entrySet().stream().map(Map.Entry::toString);
        return String.join(SEPARATOR, Stream.concat(known, this.unread.stream()).toList());
    }

    public boolean isNone() {
        return equals(NONE);
    }

    /** Never more than this value can have. */
    public int of(DeviceValue value) {
        return Math.min(Math.max(this.single, this.values.getOrDefault(value.id(), 0)), value.maxLevel());
    }

    /** With at least this level. */
    public Levels with(DeviceValue value, int level) {
        SortedMap<String, Integer> better = new TreeMap<>(this.values);
        better.merge(value.id(), level, Math::max);
        return new Levels(this.single, better, this.unread);
    }

    /** With at least this level for everything. */
    Levels withAll(int level) {
        return new Levels(Math.max(this.single, level), this.values, this.unread);
    }
}
