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

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A mission a player works on, and how far that is.
 *
 * @param seed all places and items of the stage follow from it: who has the same seed has the same target
 */
public record Assignment(UUID player, Mission mission, MissionProgress progress, String seed) {

    /** The only place where a seed is made: another one for each player and stage. */
    public static Assignment of(UUID player, Mission mission, MissionProgress progress) {
        return new Assignment(player, mission, progress, player + "/" + mission.id() + "/" + progress.completed());
    }

    public int missing() {
        return this.progress.missing(this.mission);
    }

    /** The same for the whole stage. */
    public String stageId() {
        return this.seed;
    }

    /** Another one for each step of the stage as well. */
    public String stepId() {
        return this.seed + "/" + this.progress.delivered();
    }

    /** The same stage with this many done, to look ahead. */
    Assignment at(int delivered) {
        return new Assignment(this.player, this.mission, this.progress.withDelivered(delivered), this.seed);
    }

    public Optional<MissionItem> item() {
        return this.mission.task().item(this);
    }

    public Optional<Location> place(World here) {
        return this.mission.task().place(this, here);
    }

    public Optional<Leader> sender() {
        return this.mission.task().sender(this);
    }

    /** Where to go first; empty if it can be done anywhere. */
    public Optional<Way> target(World here) {
        return sender().<Way>map(leader -> new Way.By(Set.of(leader)))
                .or(() -> place(here).map(place -> Way.to(place, null)));
    }

    public Way delivery(World here) {
        return this.mission.task().delivery(this, here);
    }

    /** Whether the player has something to do at a leader, also at one who does not offer the mission. */
    boolean leadsTo(Leader leader) {
        return sender().filter(leader::equals).isPresent() || isReceivedBy(leader);
    }

    /** Whether this leader takes the item. */
    boolean isReceivedBy(Leader leader) {
        return this.mission.task().receivers(this).contains(leader);
    }
}
