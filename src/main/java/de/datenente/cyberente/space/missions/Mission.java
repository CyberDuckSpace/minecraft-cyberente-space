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

import java.util.List;
import java.util.Set;

/**
 * A mission from {@code missions.json}, stage by stage.
 *
 * @param id the progress of the players is saved under it
 * @param type finished stages count for its level
 * @param leaders who offers it, mostly one
 * @param requirement what unlocks it
 * @param task what to do
 * @param repeatLast whether the last stage can be done again and again
 * @param stages at least one
 * @param work what happens on the way
 * @param failing when it is over without a reward
 */
public record Mission(
        String id,
        String name,
        String description,
        MissionType type,
        Set<Leader> leaders,
        Requirement requirement,
        MissionTask task,
        boolean repeatLast,
        List<MissionStage> stages,
        FieldWork work,
        Failing failing) {

    /** The stage after this many finished ones; behind the end it is the last one. */
    MissionStage stageAfter(int completed) {
        return this.stages.get(Math.min(completed, this.stages.size() - 1));
    }

    Mission with(Requirement changed) {
        return new Mission(
                this.id,
                this.name,
                this.description,
                this.type,
                this.leaders,
                changed,
                this.task,
                this.repeatLast,
                this.stages,
                this.work,
                this.failing);
    }
}
