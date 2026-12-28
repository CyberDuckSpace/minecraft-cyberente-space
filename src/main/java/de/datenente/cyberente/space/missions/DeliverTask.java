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

import de.datenente.cyberente.messages.Messages;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

/**
 * Bring items, from wherever.
 *
 * @param items one kind after the other; the amounts say how the stage is shared between them, e.g. 1 and 1 for halves
 */
public record DeliverTask(Messages messages, List<MissionStage.Reward> items) implements MissionTask {

    /** In {@code missions.json}. */
    static final String TYPE = "deliver";

    public DeliverTask {
        if (items.isEmpty()) throw new IllegalArgumentException("the task needs an \"item\"");
    }

    @Override
    public MissionType defaultType() {
        return MissionType.MINING;
    }

    /** What only one planet has is for the leader there. */
    @Override
    public Set<Leader> defaultLeaders() {
        Set<Optional<Planet>> planets =
                this.items.stream().map(kind -> kind.item().planet()).collect(Collectors.toSet());
        if (planets.size() != 1) return Leader.stationed();
        return planets.iterator().next().map(Leader::on).map(Set::of).orElseGet(Leader::stationed);
    }

    @Override
    public Component goal(int amount) {
        List<Component> parts = IntStream.range(0, this.items.size())
                .mapToObj(index -> this.messages.text(
                        "mission.reward.item",
                        end(index, amount) - end(index - 1, amount),
                        this.items.get(index).item().name()))
                .toList();
        return this.messages.text("mission.goal.items", Component.join(JoinConfiguration.commas(true), parts));
    }

    /** How many of the stage are done when all items up to this one are there. */
    private int end(int index, int goal) {
        return goal * shares(index) / shares(this.items.size() - 1);
    }

    private int shares(int index) {
        return this.items.stream()
                .limit(index + 1L)
                .mapToInt(MissionStage.Reward::amount)
                .sum();
    }

    /** The kind whose turn it is. */
    private int current(Assignment assignment) {
        int goal = goal(assignment);
        for (int index = 0; index < this.items.size() - 1; index++) {
            if (assignment.progress().delivered() < end(index, goal)) return index;
        }
        return this.items.size() - 1;
    }

    private static int goal(Assignment assignment) {
        return assignment.progress().stage(assignment.mission()).goal();
    }

    @Override
    public Optional<MissionItem> item(Assignment assignment) {
        return Optional.of(this.items.get(current(assignment)).item());
    }

    @Override
    public int wanted(Assignment assignment) {
        int end = end(current(assignment), goal(assignment));
        return Math.clamp(end - assignment.progress().delivered(), 1, Math.max(1, assignment.missing()));
    }

    @Override
    public boolean isOpen() {
        return this.items.stream().allMatch(kind -> kind.item().isAvailable());
    }
}
