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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Leader;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What happens at a stop: the guide says one sentence after the other, then the player has something to do. On the thread of the
 * player.
 */
final class Talk {

    /** Time to read a sentence. */
    private static final int LINE_TICKS = 90;

    /** After a task, before they go on. */
    private static final int PRAISE_TICKS = 40;

    /** The task stays above the hotbar. */
    private static final int REMIND_TICKS = 40;

    /** Whoever does not do it can do it later (2 min). */
    private static final int PATIENCE_TICKS = 2400;

    private final Messages messages;
    private final Player guest;
    private final Leader guide;
    private final List<Component> lines;
    private final Supplier<Optional<TutorialTask>> toDo;
    private int said;
    private int pause;
    private boolean isAsked;
    private int waited;
    private boolean isLeftUndone;
    private @Nullable TutorialTask task;

    /** @param toDo begins the task, once everything is said; empty if there is nothing to do */
    Talk(Messages messages, Player guest, Leader guide, List<Component> lines, Supplier<Optional<TutorialTask>> toDo) {
        this.messages = messages;
        this.guest = guest;
        this.guide = guide;
        this.lines = lines;
        this.toDo = toDo;
    }

    /**
     * Goes on with it.
     *
     * @param ticks since the last time
     * @return whether there is still something to say or to do
     */
    boolean goOn(int ticks) {
        this.pause -= ticks;
        if (this.pause > 0) return true;
        if (this.said < this.lines.size()) {
            say(this.lines.get(this.said++));
            this.pause = LINE_TICKS;
            return true;
        }
        if (!this.isAsked) {
            this.isAsked = true;
            this.task = this.toDo.get().orElse(null);
        }
        return this.task != null && work(this.task, ticks);
    }

    private boolean work(TutorialTask open, int ticks) {
        if (open.isDone()) {
            finish("tutorial.task.done");
            return true;
        }
        if (this.waited >= PATIENCE_TICKS) {
            this.isLeftUndone = true;
            finish("tutorial.task.later");
            return true;
        }
        Component text = this.messages.text(open.textKey());
        if (this.waited == 0) this.messages.send(this.guest, "tutorial.task.chat", text);
        if (this.waited % REMIND_TICKS == 0) this.guest.sendActionBar(text);
        this.waited += ticks;
        return true;
    }

    private void finish(String key) {
        say(this.messages.text(key));
        this.pause = PRAISE_TICKS;
        end();
    }

    void say(Component sentence) {
        this.messages.send(this.guest, "tutorial.says", this.guide.name(this.messages), sentence);
    }

    /** Whether he has not done what he was asked for. */
    boolean isLeftUndone() {
        return this.isLeftUndone;
    }

    /** What the player has to do right now. */
    Optional<TutorialTask> task() {
        return Optional.ofNullable(this.task);
    }

    /** They leave the stop. */
    void end() {
        this.isAsked = true;
        if (this.task != null) this.task.end();
        this.task = null;
    }
}
