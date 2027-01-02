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

import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.NpcLook;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.StationChunks;
import de.datenente.cyberente.space.moon.station.StationSite.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Puts somebody behind each desk in the halls of the {@link LobbyExpansion}, once per lobby: an NPC like those of {@code /npc}, so
 * admins can change it, move it and take it away for good. Where an admin has placed one himself, nobody else comes.
 */
public final class LobbyClerks {

    /** The place of an NPC as Core reads it. */
    private static final NamespacedKey PLACE_KEY = SpaceKeys.of("network_npc_place");

    private static final int CHUNK_BITS = 4;

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final StationChunks chunks;
    private final LobbyPlaces places;
    private final Npcs npcs;
    private final List<Desk> desks;

    /** Lobbies in which it is looking for those that are there. */
    private final Set<UUID> working = ConcurrentHashMap.newKeySet();

    /**
     * A desk in one of the halls.
     *
     * @param mark on the world: that somebody has been put there
     * @param hall key of the part in which it is
     * @param kind of the NPC
     * @param isOpen whether what it does is switched on
     */
    private record Desk(NamespacedKey mark, NamespacedKey hall, BlockPos place, String kind, BooleanSupplier isOpen) {}

    /**
     * @param isBankOpen whether the function of the NPC is switched on, as the following
     * @param auctionKind word for {@code /npc create}, as the following
     */
    public LobbyClerks(
            Logger logger,
            TaskScheduler scheduler,
            Npcs npcs,
            BooleanSupplier isBankOpen,
            String auctionKind,
            BooleanSupplier isAuctionOpen,
            String basesKind) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.chunks = new StationChunks(scheduler);
        this.places = new LobbyPlaces(logger, scheduler);
        this.npcs = npcs;
        NamespacedKey trade = LobbyExpansion.Part.TRADE.key();
        this.desks = List.of(
                new Desk(SpaceKeys.of("lobby_clerk_bank"), trade, TradeHallBlueprint.BANK, Npcs.BANK_KIND, isBankOpen),
                new Desk(
                        SpaceKeys.of("lobby_clerk_auction"),
                        trade,
                        TradeHallBlueprint.AUCTION,
                        auctionKind,
                        isAuctionOpen),
                new Desk(
                        SpaceKeys.of("lobby_clerk_bases"),
                        LobbyExpansion.Part.BASES.key(),
                        BasesHallBlueprint.DESK,
                        basesKind,
                        () -> true));
    }

    /** Fills the desks that are open and have never had anybody. On the global region. */
    void moveIn(World lobby) {
        PersistentDataContainer data = lobby.getPersistentDataContainer();
        List<Desk> empty = this.desks.stream()
                .filter(desk -> desk.isOpen().getAsBoolean()
                        && LobbyExtension.isFinished(lobby, desk.hall())
                        && !data.has(desk.mark()))
                .toList();
        if (empty.isEmpty() || !this.working.add(lobby.getUID())) return;
        Set<String> present = ConcurrentHashMap.newKeySet();
        this.chunks
                .visit(lobby, everywhere(), chunk -> present.addAll(kindsIn(chunk)))
                .whenComplete((ignored, error) -> {
                    this.working.remove(lobby.getUID());
                    if (error != null) {
                        this.logger.log(Level.WARNING, "Nobody comes to the desks of " + lobby.getName(), error);
                        return;
                    }
                    empty.stream()
                            .filter(desk -> !present.contains(desk.kind()))
                            .forEach(desk -> fill(lobby, desk));
                });
    }

    /** All chunks of the station. */
    private static List<ChunkPos> everywhere() {
        List<ChunkPos> all = new ArrayList<>();
        int reach = OuterRingBlueprint.RADIUS >> CHUNK_BITS;
        for (int x = -reach - 1; x <= reach; x++) {
            for (int z = -reach - 1; z <= reach; z++) all.add(new ChunkPos(x, z));
        }
        return all;
    }

    /** What the NPCs in a chunk do. On its region. */
    private List<String> kindsIn(Chunk chunk) {
        List<String> kinds = new ArrayList<>();
        for (Entity entity : chunk.getEntities()) this.npcs.kindOf(entity).ifPresent(kinds::add);
        return kinds;
    }

    private void fill(World lobby, Desk desk) {
        // Towards the ring, where people come from
        Location place = LobbyGenerator.standing(lobby, desk.place());
        place.setDirection(LobbyGenerator.standing(lobby, LobbyBlueprint.SPAWN)
                .subtract(place)
                .toVector());
        this.places.find(lobby, List.of(place), free -> employ(free, desk), desk.kind());
    }

    /** On the region of the place. */
    private void employ(Location place, Desk desk) {
        World lobby = place.getWorld();
        Mannequin clerk = lobby.spawn(place, Mannequin.class, figure -> {
            figure.getPersistentDataContainer()
                    .set(PLACE_KEY, PersistentDataType.LIST.doubles(), List.of(place.x(), place.y(), place.z()));
            figure.setPersistent(true);
            figure.setRemoveWhenFarAway(false);
            figure.setInvulnerable(true);
            figure.setImmovable(true);
            figure.setGravity(false);
            figure.setSilent(true);
            figure.setCollidable(false);
            figure.setCanPickupItems(false);
            this.npcs.adopt(figure, new Registered(desk.kind()));
        });
        // Another plugin may not allow it
        if (!clerk.isValid()) return;
        this.scheduler.runGlobal(
                () -> lobby.getPersistentDataContainer().set(desk.mark(), PersistentDataType.BOOLEAN, true));
    }

    /** Stands for a kind that somebody else has registered: only its id is asked for. */
    private record Registered(String id) implements NpcKind {

        @Override
        public NpcLook look(String target) {
            return new NpcLook(Component.text(this.id), Component.empty(), null);
        }

        @Override
        public void click(Player player, String target) {}
    }
}
