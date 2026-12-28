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
import de.datenente.cyberente.npc.NpcLook;
import de.datenente.cyberente.npc.Npcs;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * A {@link StationNpc} for {@code /npc create}: admins place as many as they like, and those from before there was
 * {@code /npc} become the same. Whoever has the pack sees them with its skin, unless an admin has chosen another one.
 */
final class PlacedPerson implements NpcKind, Listener {

    private final StationNpcs people;
    private final Npcs npcs;
    private final String id;
    private final StationNpc npc;

    PlacedPerson(StationNpcs people, Npcs npcs, String id, StationNpc npc) {
        this.people = people;
        this.npcs = npcs;
        this.id = id;
        this.npc = npc;
    }

    @Override
    public String id() {
        return this.id;
    }

    @Override
    public NpcLook look(String target) {
        return this.npc.person().look();
    }

    @Override
    public Optional<Component> greeting(Player player, String target) {
        return Optional.of(this.npc.person().greeting().apply(player));
    }

    @Override
    public void click(Player player, String target) {
        this.npc.click(player);
    }

    /** Before anybody else asks whose NPC it is. What an NPC does can change later, so all of them are looked after. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mannequin figure)) return;
        PersistentDataContainer data = figure.getPersistentDataContainer();
        if (this.npc.id().equals(data.get(StationNpcs.MARK_KEY, PersistentDataType.STRING))) {
            data.remove(StationNpcs.MARK_KEY);
            this.npcs.adopt(figure, this);
        }
        if (this.npcs.isNpc(figure)) this.people.addPackFigure(figure, this.npc.person(), new InPlaceOf(figure));
    }

    /** The figure of the pack for an NPC of Core. */
    private final class InPlaceOf implements PackFigure.Role {

        private final Mannequin plain;

        InPlaceOf(Mannequin plain) {
            this.plain = plain;
        }

        @Override
        public Optional<NpcLook> look() {
            return PlacedPerson.this.npcs.lookOf(this.plain, PlacedPerson.this).filter(look -> look.skin() == null);
        }

        @Override
        public void mark(Mannequin figure) {
            PlacedPerson.this.npcs.standIn(figure, this.plain);
        }
    }
}
