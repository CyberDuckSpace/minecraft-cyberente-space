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
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** An entity at a figure that only some players see; it is only there while one of them is in the world. */
final class SeenPart {

    private final NpcMarkers markers;
    private final Entity figure;
    private @Nullable Entity present;

    SeenPart(NpcMarkers markers, Entity figure) {
        this.markers = markers;
        this.figure = figure;
    }

    /**
     * On the region of the figure.
     *
     * @param maker of a new one; it has to call what it gets before the entity is in the world
     */
    void keep(Predicate<Player> sees, Function<Consumer<Entity>, Entity> maker) {
        List<Player> players = this.figure.getWorld().getPlayers();
        List<Player> viewers = players.stream().filter(sees).toList();
        if (viewers.isEmpty()) {
            clear();
            return;
        }
        // Somebody may have removed it with a command
        Entity part = this.present != null && this.present.isValid() ? this.present : maker.apply(this.markers::mark);
        for (Player player : players) {
            boolean isViewer = viewers.contains(player);
            if (player.canSee(part) == isViewer) continue;
            if (isViewer) player.showEntity(this.markers.plugin(), part);
            else player.hideEntity(this.markers.plugin(), part);
        }
        this.present = part;
    }

    /** From any thread, also once the figure is gone. */
    void clear() {
        if (this.present != null) this.markers.remove(this.present);
        this.present = null;
    }
}
