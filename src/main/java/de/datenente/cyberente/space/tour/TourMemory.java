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
package de.datenente.cyberente.space.tour;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/**
 * Where a tour goes on for a player next time, saved on him. On his thread.
 *
 * @param <S> its stops
 */
public final class TourMemory<S extends TourStep> {

    /** Of who has seen everything. */
    private static final String DONE = "";

    private final NamespacedKey next;
    private final List<S> stops;

    /** @param name of the mark on the player: each tour has its own */
    public TourMemory(String name, List<S> stops) {
        this.next = SpaceKeys.of(name);
        this.stops = List.copyOf(stops);
    }

    /** All stops of the tour, in their order. */
    public List<S> stops() {
        return this.stops;
    }

    /** Whether he has been on this tour before. */
    public boolean knowsTour(Player player) {
        return player.getPersistentDataContainer().has(this.next, PersistentDataType.STRING);
    }

    /** The stop he has not seen yet; empty without a tour that was broken off. */
    public Optional<S> next(Player player) {
        String id = player.getPersistentDataContainer().get(this.next, PersistentDataType.STRING);
        return this.stops.stream().filter(stop -> stop.id().equals(id)).findFirst();
    }

    /** @param id of the stop he is on the way to */
    public void setNext(Player player, String id) {
        player.getPersistentDataContainer().set(this.next, PersistentDataType.STRING, id);
    }

    public void finish(Player player) {
        setNext(player, DONE);
    }
}
