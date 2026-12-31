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
package de.datenente.cyberente.space.town.residents;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** What happens when a player clicks a duck with a role. Each part of the town adds its own. */
public final class RoleActions {

    private final Map<ResidentRole, Consumer<Player>> actions = new ConcurrentHashMap<>();
    private final Map<ResidentRole, List<Predicate<Player>>> first = new ConcurrentHashMap<>();

    /** @param action runs on the thread of the player */
    public void set(ResidentRole role, Consumer<Player> action) {
        this.actions.put(role, action);
    }

    /**
     * Something that only concerns some of the players, before the action of the role. Asked in the order they were added.
     *
     * @param action runs on the thread of the player; false if it has nothing for this one
     */
    public void before(ResidentRole role, Predicate<Player> action) {
        this.first.computeIfAbsent(role, key -> new CopyOnWriteArrayList<>()).add(action);
    }

    /**
     * On the thread of the player.
     *
     * @return false if this role has nothing to offer yet: then the duck only says something
     */
    public boolean run(ResidentRole role, Player player) {
        for (Predicate<Player> action : this.first.getOrDefault(role, List.of())) {
            if (action.test(player)) return true;
        }
        Consumer<Player> action = this.actions.get(role);
        if (action == null) return false;
        action.accept(player);
        return true;
    }
}
