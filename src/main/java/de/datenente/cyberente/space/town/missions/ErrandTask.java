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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.MissionType;
import de.datenente.cyberente.space.missions.Way;
import de.datenente.cyberente.space.missions.gear.Gear;
import java.util.Arrays;
import java.util.Optional;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fetch a parcel from one duck and bring it to another one; see {@link ErrandWork}. */
record ErrandTask(Messages messages, TownSpots spots) implements TownTask {

    /** In {@code missions.json}. */
    static final String TYPE = "town_errand";

    /** Cannot be placed; the look of a barrel comes from the game. */
    private static final Material PARCEL = Material.PAPER;

    private static final NamespacedKey MODEL = NamespacedKey.minecraft("barrel");

    @Override
    public MissionType defaultType() {
        return MissionType.TRANSPORT;
    }

    @Override
    public Component goal(int amount) {
        return this.messages.text("town.mission.errand.goal", amount);
    }

    // region Way
    /** Two different ones, for each step. */
    static ErrandPost from(Assignment assignment) {
        return ErrandPost.values()[random(assignment).nextInt(ErrandPost.values().length)];
    }

    static ErrandPost to(Assignment assignment) {
        RandomGenerator random = random(assignment);
        int count = ErrandPost.values().length;
        int from = random.nextInt(count);
        return ErrandPost.values()[(from + 1 + random.nextInt(count - 1)) % count];
    }

    private static RandomGenerator random(Assignment assignment) {
        return TownSpots.random(assignment.stepSeed());
    }

    @Override
    public Optional<Location> place(Assignment assignment, World here) {
        return this.spots.first(from(assignment).spot(), here);
    }

    @Override
    public Way delivery(Assignment assignment, World here) {
        return this.spots
                .first(to(assignment).spot(), here)
                .map(place -> Way.to(place, null))
                .orElseGet(Way.OnSite::new);
    }

    @Override
    public boolean isOpen() {
        return Arrays.stream(ErrandPost.values()).allMatch(post -> this.spots.has(post.spot(), 1));
    }
    // endregion

    // region Parcel
    /** Only counts for this step, so nobody can collect parcels in advance. */
    ItemStack parcel(Assignment assignment) {
        Component receiver = this.messages.text(to(assignment).nameKey());
        return Gear.create(
                PARCEL,
                assignment.stepId(),
                this.messages.text("town.mission.errand.parcel", receiver),
                this.messages.lines("town.mission.errand.lore"),
                MODEL);
    }

    static boolean isParcel(@Nullable ItemStack item, Assignment assignment) {
        return Gear.run(item).filter(assignment.stepId()::equals).isPresent();
    }
    // endregion
}
