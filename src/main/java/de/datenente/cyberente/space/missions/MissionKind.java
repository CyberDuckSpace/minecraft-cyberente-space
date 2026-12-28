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
package de.datenente.cyberente.space.missions;

import java.util.regex.Pattern;

/**
 * A kind of task that {@code missions.json} can name. The built-in ones are registered the same way as those of other
 * plugins, see {@link Missions#registerKind}.
 *
 * @param type {@code "type"} of the task in the file
 * @param tasks what its missions ask for
 * @param work what happens on the way; counts through {@link Missions#count}
 */
public record MissionKind(String type, TaskSettings.Factory tasks, FieldWork work) {

    private static final Pattern TYPE = Pattern.compile("[a-z0-9_]{1,64}");

    public MissionKind {
        if (!TYPE.matcher(type).matches()) throw new IllegalArgumentException("a type needs a-z, 0-9 and _: " + type);
    }

    /** One that needs nothing in the world. */
    public MissionKind(String type, TaskSettings.Factory tasks) {
        this(type, tasks, FieldWork.NONE);
    }
}
