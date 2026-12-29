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
package de.datenente.cyberente.space.shop;

import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.npc.NpcJob;
import de.datenente.cyberente.space.npc.StationNpc;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/** Iris sells flags: one in every lobby, and those admins place with {@code /npc create flags}. */
record FlagKeeper(Logger logger, TaskScheduler scheduler, StationNpc npc, FlagShopMenu menu)
        implements Listener, NpcJob {

    /** Never change it: placed NPCs would lose what they do. */
    static final String KIND = "flags";

    // region Place
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (LobbyGenerator.isLobby(event.getWorld())) moveIn(event.getWorld());
    }

    /** Takes the first place of a lobby in which players have built nothing. */
    void moveIn(World lobby) {
        tryNext(lobby, LobbyGenerator.flagShopPlaces(lobby));
    }

    private void tryNext(World lobby, List<Location> places) {
        if (places.isEmpty()) {
            this.logger.warning("No free place for the flag shop in " + lobby.getName() + ", use /npc create " + KIND);
            return;
        }
        Location place = places.getFirst();
        lobby.getChunkAtAsync(place)
                .thenRun(() -> this.scheduler.runAt(place, () -> {
                    if (isFree(place.getBlock())) this.npc.standAt(place);
                    else tryNext(lobby, places.subList(1, places.size()));
                }));
    }

    /** Floor below, nothing at feet and head. On the region of the block. */
    static boolean isFree(Block feet) {
        return feet.isEmpty()
                && feet.getRelative(BlockFace.UP).isEmpty()
                && feet.getRelative(BlockFace.DOWN).isSolid();
    }
    // endregion

    // region Job
    /** She has the same flags everywhere. */
    @Override
    public List<String> targets() {
        return List.of();
    }

    @Override
    public Optional<String> findTarget(String typed) {
        return typed.isBlank() ? Optional.of("") : Optional.empty();
    }

    @Override
    public void click(Player player, String target) {
        this.menu.open(player);
    }

    /** There is nothing to choose. */
    @Override
    public void choose(Player player, String target, BiPredicate<Player, String> change) {
        this.menu.open(player);
    }
    // endregion
}
