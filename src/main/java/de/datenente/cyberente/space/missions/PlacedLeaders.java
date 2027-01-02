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
package de.datenente.cyberente.space.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.npc.KindMarker;
import de.datenente.cyberente.space.npc.NpcItem;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPlacer;
import de.datenente.cyberente.space.npc.NpcPlaces;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.Listener;

/** The mission leaders that admins place, beside those that every station has. */
final class PlacedLeaders {

    private final Messages messages;
    private final BooleanSupplier enabled;
    private final Npcs npcs;
    private final NpcMarkers markers;
    private final NpcPlaces places;
    private final Consumer<Listener> listen;
    private final Map<Leader, NpcKind> kinds = new ConcurrentHashMap<>();

    PlacedLeaders(
            Messages messages,
            BooleanSupplier enabled,
            Npcs npcs,
            NpcMarkers markers,
            NpcPlaces places,
            Consumer<Listener> listen) {
        this.messages = messages;
        this.enabled = enabled;
        this.npcs = npcs;
        this.markers = markers;
        this.places = places;
        this.listen = listen;
    }

    /** From now on admins can place this leader, too. */
    void offer(Leader leader, MissionDesk desk) {
        LeaderKind kind = new LeaderKind(this.messages, desk, leader, this.enabled);
        this.npcs.register(kind);
        this.kinds.put(leader, kind);
        this.places.watch(kind);
        this.listen.accept(new KindMarker(this.npcs, this.markers, kind.id(), NpcMarker.MISSIONS, this.enabled));
    }

    /** The names of those who stand there. */
    Stream<Component> in(Predicate<Location> area) {
        return this.places
                .all()
                .filter(npc -> LeaderKind.isOne(npc.kind()) && area.test(npc.place()))
                .map(NpcPlaces.Placed::name);
    }

    /** Places a leader of the planet; where nobody has missions it is the one for all planets. */
    AdminItem item(NpcPlacer placer) {
        return new NpcItem(
                this.messages,
                placer,
                new NpcItem.Person(
                        "mission_leader",
                        new AdminItem.Texts("build.item.mission-leader", "build.item.mission-leader.info"),
                        BasesCommand.ADMIN_PERMISSION,
                        Material.VILLAGER_SPAWN_EGG,
                        this.enabled,
                        place -> this.kinds.get(leaderAt(place))));
    }

    private static Leader leaderAt(Location place) {
        return Planet.of(place.getWorld())
                .flatMap(Leader::homeOn)
                .flatMap(home -> Leader.in(home).stream().findFirst())
                .orElse(Leader.ORION);
    }
}
