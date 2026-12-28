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

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Why a mission has failed, see {@link Failing}. */
public enum FailReason {
    /** The time is over. */
    TIME("mission.fail.time", null),
    /** Somebody who should be brought home. */
    RESCUE_DIED("mission.fail.rescue-died", "mission.fail.if-rescue-died"),
    CARGO_DESTROYED("mission.fail.cargo-destroyed", "mission.fail.if-cargo-destroyed"),
    /** At the place of the mission. */
    PLAYER_DIED("mission.fail.player-died", "mission.fail.if-player-died"),
    /** An admin or a plugin has ended it. */
    STOPPED("mission.fail.stopped", null);

    private final String textKey;
    private final @Nullable String conditionKey;

    /** @param conditionKey for the menu, null if {@code missions.json} cannot name it */
    FailReason(String textKey, @Nullable String conditionKey) {
        this.textKey = textKey;
        this.conditionKey = conditionKey;
    }

    private String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** One that a mission of {@code missions.json} can choose. */
    static Optional<FailReason> inFile(@Nullable String id) {
        return Arrays.stream(values())
                .filter(reason -> reason.conditionKey != null && reason.id().equals(id))
                .findFirst();
    }

    String textKey() {
        return this.textKey;
    }

    Optional<String> conditionKey() {
        return Optional.ofNullable(this.conditionKey);
    }
}
