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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.messages.Messages;
import org.bukkit.entity.Player;

/** Whom a {@link HeavyObject} belongs to, for example a mission. Everything on the region of the object. */
public interface HeavyOwner {

    /** Whether this player may move it. Also asked while they do. */
    boolean mayMove(Player player);

    /** Every {@link HeavyObject#CHECK_TICKS}: the owner may look where it is, or take it away. */
    void check(HeavyObject object);

    /**
     * Somebody clicks it without a laser in the hand.
     *
     * @return false if nothing happens: then the player reads that it is too heavy
     */
    default boolean click(Player player, HeavyObject object) {
        return false;
    }

    /** What a player reads who may not move it. */
    default void refuse(Player player, Messages messages) {
        messages.send(player, "mission.site.foreign");
    }

    /** Whether it also stays in the world while the gravity laser is switched off. */
    default boolean staysWithoutLaser() {
        return false;
    }

    /** It is not in the world any more, whatever the reason. */
    void gone(HeavyObject object);
}
