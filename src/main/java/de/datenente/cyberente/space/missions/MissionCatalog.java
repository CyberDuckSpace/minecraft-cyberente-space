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

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The kinds of tasks and the missions made of them. A mission of {@code missions.json} whose kind or leader is missing
 * waits until a plugin registers it.
 */
final class MissionCatalog {

    private final Map<String, MissionKind> kinds = new ConcurrentHashMap<>();
    private final MissionRules rules;
    private final MissionConfig config;

    /** @param items finds an item by its key */
    MissionCatalog(Logger logger, Function<String, Optional<MissionItem>> items, MissionRules rules) {
        this.rules = rules;
        this.config = new MissionConfig(logger, items, type -> Optional.ofNullable(this.kinds.get(type)));
    }

    void load(Path dataDirectory) {
        this.config.load(dataDirectory).forEach(this.rules::add);
    }

    /** Once everybody had the chance to register something: what is still missing is a mistake. */
    void tellWaiting() {
        this.config.tellWaiting();
    }

    void register(MissionKind kind) {
        if (this.kinds.putIfAbsent(kind.type(), kind) != null) {
            throw new IllegalArgumentException("there is already a task \"" + kind.type() + "\"");
        }
        this.config.retry().forEach(this.rules::add);
    }

    void register(Leader leader) {
        Leader.register(leader);
        this.config.retry().forEach(this.rules::add);
    }

    /** @param entry the same as in {@code missions.json} */
    Mission register(JsonObject entry) {
        Mission mission = this.config.mission(entry);
        this.rules.add(mission);
        return mission;
    }
}
