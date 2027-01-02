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

import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

/** What a {@link Mission} asks for. From any thread. */
public interface MissionTask {

    /** The type of a mission whose entry in the file says nothing about it. */
    MissionType defaultType();

    /** Who offers a mission whose entry in the file says nothing about it. */
    Set<Leader> defaultLeaders();

    /** The whole job of a stage in a few words. */
    Component goal(int amount);

    /** What the player hands in at the moment; empty if the job is counted where it is done. */
    default Optional<MissionItem> item(Assignment assignment) {
        return Optional.empty();
    }

    /** How many of this item are still needed. */
    default int wanted(Assignment assignment) {
        return assignment.missing();
    }

    /**
     * Where the player has to go, without a height; empty if it can be done anywhere.
     *
     * @param here where the player is: this world is taken if it has such a place
     */
    default Optional<Location> place(Assignment assignment, World here) {
        return Optional.empty();
    }

    /** Who gives the player the thing to deliver; empty for all other tasks. */
    default Optional<Leader> sender(Assignment assignment) {
        return Optional.empty();
    }

    /** Which leaders take the {@link #item}; those who offer the mission, if nothing else is said. */
    default Set<Leader> receivers(Assignment assignment) {
        return item(assignment).isPresent() ? assignment.mission().leaders() : Set.of();
    }

    /**
     * Where the player brings what they have found.
     *
     * @param here the same as for the place
     */
    default Way delivery(Assignment assignment, World here) {
        Set<Leader> receivers = receivers(assignment);
        return receivers.isEmpty() ? new Way.OnSite() : new Way.By(receivers);
    }

    /** What the leader gives along for a stage, as {@link de.datenente.cyberente.space.missions.gear.Gear}. */
    default List<ItemStack> supplies(Assignment assignment) {
        return List.of();
    }

    /** What the player needs for a stage and can also have already: it is lent, or the leader tells where to buy it. */
    default List<Tool> tools(Assignment assignment) {
        return List.of();
    }

    /** Whether it can be done at the moment. Otherwise nobody is offered the mission. */
    boolean isOpen();

    /** Whether there is nothing left of it for this player, who is then not offered the mission either. */
    default boolean isPointlessFor(UUID player) {
        return false;
    }
}
