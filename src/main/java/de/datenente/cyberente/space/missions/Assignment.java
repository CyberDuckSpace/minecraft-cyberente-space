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

import de.datenente.cyberente.space.missions.gear.Gear;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * A mission a player works on, and how far that is.
 *
 * @param seed all places of the stage follow from it: who has the same seed has the same target
 * @param run the same for everybody who has the mission together, and for nobody else
 * @param stageId the same for the whole stage. Whoever has the same count has the same one: what one of them does or finds
 *     counts for all of them. It begins with the player if nobody else has it.
 * @param mode how the party of the player does it, null for a mission of their own
 */
public record Assignment(
        UUID player,
        Mission mission,
        MissionProgress progress,
        String seed,
        String run,
        String stageId,
        @Nullable PartyMode mode) {

    /** A mission of their own: another seed for each player and stage. */
    public static Assignment of(UUID player, Mission mission, MissionProgress progress) {
        String stage = player + "/" + mission.id() + "/" + progress.completed();
        return new Assignment(player, mission, progress, stage, stage, stage, null);
    }

    public int missing() {
        return this.progress.missing(this.mission);
    }

    /** Whether the whole party has it. */
    public boolean isParty() {
        return this.mode != null;
    }

    // region Ids
    /** Like {@link #stageId}, but another one for each step of the stage. */
    public String stepId() {
        return this.stageId + "/" + this.progress.delivered();
    }

    /** For places that are the same for the whole stage. */
    public String stageSeed() {
        return this.seed;
    }

    /** For places that are another one for each step. */
    public String stepSeed() {
        return this.seed + "/" + this.progress.delivered();
    }
    // endregion

    /** The same stage with this many done, to look ahead. */
    Assignment at(int delivered) {
        return new Assignment(
                this.player,
                this.mission,
                this.progress.withDelivered(delivered),
                this.seed,
                this.run,
                this.stageId,
                this.mode);
    }

    /** How far away the places of this stage are; null for nearby. */
    public @Nullable Distance distance() {
        return this.progress.stage(this.mission).distance();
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

    /**
     * The same while the player still has to go there: whoever carries what they got there only needs the {@link #delivery}. On
     * the player's thread.
     */
    public Optional<Way> openTarget(Player player) {
        return isCarriedBy(player) ? Optional.empty() : target(player.getWorld());
    }

    /** Which of the two ways the player needs now. On the player's thread. */
    Trip trip(Player player) {
        MissionItem item = item().orElse(null);
        if (item == null) return this.mission.work().trip(this);
        if (isCarriedBy(player)) return Trip.BACK;
        return item.count(player.getInventory()) > 0 ? Trip.BOTH : Trip.OUT;
    }

    /** Whether the player has the thing this step hands out, such as freight. What they own themselves does not count. */
    boolean isCarriedBy(Player player) {
        MissionItem item = item().orElse(null);
        return item != null
                && Arrays.stream(player.getInventory().getContents())
                        .anyMatch(stack -> Gear.isGear(stack) && item.matches(stack));
    }

    public Way delivery(World here) {
        return this.mission.task().delivery(this, here);
    }

    /** Whether this leader takes the item. */
    boolean isReceivedBy(Leader leader) {
        return this.mission.task().receivers(this).contains(leader);
    }
}
