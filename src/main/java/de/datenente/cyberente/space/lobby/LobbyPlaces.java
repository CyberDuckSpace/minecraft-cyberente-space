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
package de.datenente.cyberente.space.lobby;

import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/** Finds a place in a lobby for somebody who came after it was built: players may have built there. */
public record LobbyPlaces(Logger logger, TaskScheduler scheduler) {

    /**
     * Takes the first free place.
     *
     * @param places the best first
     * @param found gets it, on its region
     * @param kind of the NPC, for the log if there is no place
     */
    public void find(World lobby, List<Location> places, Consumer<Location> found, String kind) {
        if (places.isEmpty()) {
            this.logger.warning("No free place in " + lobby.getName() + ", use /npc create " + kind);
            return;
        }
        Location place = places.getFirst();
        lobby.getChunkAtAsync(place)
                .thenRun(() -> this.scheduler.runAt(place, () -> {
                    if (isFree(place.getBlock())) found.accept(place);
                    else find(lobby, places.subList(1, places.size()), found, kind);
                }));
    }

    /** Floor below, nothing at feet and head. On the region of the block. */
    static boolean isFree(Block feet) {
        return feet.isEmpty()
                && feet.getRelative(BlockFace.UP).isEmpty()
                && feet.getRelative(BlockFace.DOWN).isSolid();
    }
}
