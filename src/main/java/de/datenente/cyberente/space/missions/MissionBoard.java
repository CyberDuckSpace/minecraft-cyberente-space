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

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.jspecify.annotations.Nullable;

/** The mission a player is working on, for the sidebar. It is read again from time to time, so it is a little behind. */
public final class MissionBoard {

    /** @param goal how many items the stage needs */
    public record Active(String name, int delivered, int goal) {}

    private final MissionDatabase database;
    private final List<Mission> missions;
    private final BooleanSupplier enabled;
    private final Map<UUID, Active> known = new ConcurrentHashMap<>();
    /** One question per player at a time: a slow database must not pile them up. */
    private final Set<UUID> asking = ConcurrentHashMap.newKeySet();

    public MissionBoard(MissionDatabase database, List<Mission> missions, BooleanSupplier enabled) {
        this.database = database;
        this.missions = missions;
        this.enabled = enabled;
    }

    /** Null without an accepted mission, while missions are off or it is not known yet. */
    public @Nullable Active active(UUID player) {
        return this.enabled.getAsBoolean() ? this.known.get(player) : null;
    }

    /** Reads these players again and forgets all others. A player who cannot be read keeps what was known. */
    public void refresh(Collection<UUID> players) {
        this.known.keySet().retainAll(players);
        players.forEach(this::read);
    }

    /** Reads one player again. */
    public void read(UUID player) {
        if (!this.enabled.getAsBoolean() || this.missions.isEmpty() || !this.asking.add(player)) return;
        this.database.load(player).whenComplete((all, error) -> {
            this.asking.remove(player);
            if (error != null) return;
            first(this.missions, all)
                    .ifPresentOrElse(active -> this.known.put(player, active), () -> this.known.remove(player));
        });
    }

    /** The first accepted mission in the order of {@code missions.json}. */
    static Optional<Active> first(List<Mission> missions, Map<String, MissionProgress> all) {
        for (Mission mission : missions) {
            MissionProgress progress = all.getOrDefault(mission.id(), MissionProgress.NONE);
            if (!progress.active()) continue;
            return Optional.of(new Active(
                    mission.name(),
                    progress.delivered(),
                    progress.stage(mission).goal()));
        }
        return Optional.empty();
    }
}
