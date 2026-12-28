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
package de.datenente.cyberente.space.missions.rescue;

import de.datenente.cyberente.space.missions.Assignment;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Whose mission somebody belongs to, kept with the entity: it stays when a ship carries them away.
 *
 * @param owner whom they follow
 * @param stage see {@link Assignment#stageId}: those of an old stage do not count for the next one
 */
record StrayMark(UUID owner, String mission, String stage) {

    private static final String SEPARATOR = ";";
    private static final int PARTS = 3;

    static StrayMark of(Assignment assignment) {
        return new StrayMark(assignment.player(), assignment.mission().id(), assignment.stageId());
    }

    /** Whoever of a party found them, they belong to all of it. */
    boolean belongsTo(Assignment assignment) {
        return this.mission.equals(assignment.mission().id()) && this.stage.equals(assignment.stageId());
    }

    StrayMark with(UUID newOwner) {
        return new StrayMark(newOwner, this.mission, this.stage);
    }

    void write(Entity entity, NamespacedKey key) {
        entity.getPersistentDataContainer().set(key, PersistentDataType.STRING, text());
    }

    static Optional<StrayMark> read(Entity entity, NamespacedKey key) {
        return parse(entity.getPersistentDataContainer().get(key, PersistentDataType.STRING));
    }

    String text() {
        return this.owner + SEPARATOR + this.mission + SEPARATOR + this.stage;
    }

    static Optional<StrayMark> parse(@Nullable String text) {
        String[] parts = text == null ? new String[0] : text.split(SEPARATOR, PARTS);
        if (parts.length != PARTS) return Optional.empty();
        try {
            return Optional.of(new StrayMark(UUID.fromString(parts[0]), parts[1], parts[2]));
        } catch (IllegalArgumentException broken) {
            return Optional.empty();
        }
    }
}
