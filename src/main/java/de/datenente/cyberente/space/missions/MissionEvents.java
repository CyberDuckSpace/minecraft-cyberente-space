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

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Passes on to the {@link MissionListener}s what was saved. From any thread. */
final class MissionEvents {

    private final TaskScheduler scheduler;
    private final List<MissionListener> listeners = new CopyOnWriteArrayList<>();

    MissionEvents(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    void add(MissionListener listener) {
        this.listeners.add(listener);
    }

    /** Each on its own: the mistake of one does not keep it from the others. */
    void tell(Consumer<MissionListener> event) {
        this.listeners.forEach(listener -> this.scheduler.runGlobal(() -> event.accept(listener)));
    }

    /** A step of a mission of their own. */
    void stepped(UUID player, Mission mission, MissionProgress before, MissionProgress after) {
        if (after.completed() > before.completed()) {
            int stage = before.stage(mission).number();
            tell(listener -> listener.finished(player, mission, stage));
        } else if (after.active() && after.delivered() > before.delivered()) {
            tell(listener -> listener.progressed(player, mission, after.delivered()));
        }
    }
}
