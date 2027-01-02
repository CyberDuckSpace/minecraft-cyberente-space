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
package de.datenente.cyberente.space;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

/**
 * Marks entities that only belong to this start of the server. They are never saved, but a crash, a copy of a world or another
 * plugin may bring one back: {@link #sweep} tells them by the mark.
 */
public record StartMark(NamespacedKey key, TaskScheduler scheduler) {

    /** What the mark says; another one is from before the restart. */
    private static final String THIS_START = UUID.randomUUID().toString();

    /** Before the entity is in the world, or right after. */
    public void put(Entity entity) {
        entity.setPersistent(false);
        entity.getPersistentDataContainer().set(this.key, PersistentDataType.STRING, THIS_START);
    }

    /** Whether it has the mark, of any start. */
    public boolean isOn(Entity entity) {
        return entity.getPersistentDataContainer().has(this.key);
    }

    /** Removes an entity that came into the world if an earlier start left it behind. */
    public void sweep(Entity entity) {
        String mark = entity.getPersistentDataContainer().get(this.key, PersistentDataType.STRING);
        if (mark == null || mark.equals(THIS_START)) return;
        this.scheduler.runOn(entity, entity::remove, null);
    }
}
