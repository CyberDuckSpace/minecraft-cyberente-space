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
package de.datenente.cyberente.space.npc;

import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import org.bukkit.entity.Player;

/**
 * What a {@link StationNpc} does where an admin has placed it with {@code /npc create}. The target says what exactly; it is
 * empty if the admin has chosen nothing. All but {@link #click} and {@link #choose} is asked from any thread.
 */
public interface NpcJob {

    /** What an admin can choose now, for the suggestions of the command. */
    List<String> targets();

    /** The target he means, also for an empty text; empty if there is none. */
    Optional<String> findTarget(String typed);

    /** On the player's thread. */
    void click(Player player, String target);

    /**
     * Shows an admin the menu to choose another target. On the player's thread.
     *
     * @param change gives the NPC another target; false if the admin does not look at it any more
     */
    void choose(Player player, String target, BiPredicate<Player, String> change);
}
