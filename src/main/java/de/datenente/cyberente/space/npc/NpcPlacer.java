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

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Places NPCs as {@code /npc create} does; from then on they belong to Core and its command. */
public final class NpcPlacer implements Listener {

    /** What a figure becomes as soon as it is in the world. */
    private static final NamespacedKey KIND = SpaceKeys.of("npc_to_place");

    private static final NamespacedKey PLACE = SpaceKeys.of("network_npc_place");
    private static final NamespacedKey YAW = SpaceKeys.of("network_npc_yaw");

    private final Npcs npcs;
    private final Map<String, NpcKind> kinds = new ConcurrentHashMap<>();

    public NpcPlacer(Npcs npcs) {
        this.npcs = npcs;
    }

    /** On the region of the place; the NPC looks the way of the location. */
    public void place(NpcKind kind, Location place) {
        this.kinds.put(kind.id(), kind);
        place.getWorld().spawn(place, Mannequin.class, figure -> {
            PackFigure.prepare(figure);
            figure.setPersistent(true);
            PersistentDataContainer data = figure.getPersistentDataContainer();
            data.set(KIND, PersistentDataType.STRING, kind.id());
            data.set(PLACE, PersistentDataType.LIST.doubles(), List.of(place.x(), place.y(), place.z()));
            data.set(YAW, PersistentDataType.FLOAT, place.getYaw());
        });
    }

    /** Before anybody else asks whose NPC it is. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mannequin figure)) return;
        PersistentDataContainer data = figure.getPersistentDataContainer();
        String id = data.get(KIND, PersistentDataType.STRING);
        NpcKind kind = id == null ? null : this.kinds.get(id);
        if (kind == null) return;
        data.remove(KIND);
        this.npcs.adopt(figure, kind);
    }
}
