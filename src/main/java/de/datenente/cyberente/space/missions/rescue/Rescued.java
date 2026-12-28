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
package de.datenente.cyberente.space.missions.rescue;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The animals and people of the rescue missions, for ships that take them along. They are not saved with the world, so a
 * ship has to save them itself. Whoever gets out is a new entity with the same data; that can be much later, on another
 * planet or after a restart. Everything on the region of the entity.
 */
public interface Rescued {

    /** Whether somebody belongs to a mission and may come along. Also true for those who just got out of a ship. */
    boolean isGuest(LivingEntity somebody);

    /** Somebody gets in; the entity is removed right after this. On board they still count as found. */
    void loaded(LivingEntity guest, @Nullable Player pilot);

    /**
     * Somebody has got out. At home they are counted as usual, elsewhere they go on as before; if their mission is over they
     * leave.
     */
    void unloaded(LivingEntity guest, Player pilot);
}
