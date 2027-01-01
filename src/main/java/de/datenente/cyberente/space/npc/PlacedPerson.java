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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;

/**
 * A {@link StationNpc} for {@code /npc create}: admins place as many as they like, and those from before there was
 * {@code /npc} become the same. Whoever has the pack sees them with its skin, unless an admin has chosen another one.
 */
final class PlacedPerson implements NpcKind, Listener {

    /** As far as {@code /npc set} looks. */
    private static final int LOOK_DISTANCE = 8;

    private static final double SAME_PLACE = 0.1;

    private final StationNpcs people;
    private final Npcs npcs;
    private final String id;
    private final StationNpc npc;
    private final NpcJob job;
    private final Set<Entity> lookedAfter = StationNpcs.figures();

    PlacedPerson(StationNpcs people, Npcs npcs, String id, StationNpc npc, NpcJob job) {
        this.people = people;
        this.npcs = npcs;
        this.id = id;
        this.npc = npc;
        this.job = job;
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

    // region Target
    /** Then Core asks {@link #findTarget}, which also accepts nothing. */
    @Override
    public boolean needsTarget() {
        return true;
    }

    @Override
    public List<String> targets() {
        return this.job.targets();
    }

    @Override
    public Optional<String> findTarget(String typed) {
        return this.job.findTarget(typed);
    }

    /** An admin who sneaks changes the target. */
    @Override
    public void click(Player player, String target) {
        boolean canChange = player.hasPermission(Npcs.PERMISSION)
                && !this.npcs.getCommands().isEmpty();
        if (player.isSneaking() && canChange) this.job.choose(player, target, this::change);
        else this.job.click(player, target);
    }

    /** The command of Core saves it and answers. It takes the NPC the player looks at, so that has to be one of these. */
    private boolean change(Player player, String target) {
        return looksAtOne(player) && player.performCommand(("npc set " + this.id + " " + target).trim());
    }

    private boolean looksAtOne(Player player) {
        Location eyes = player.getEyeLocation();
        RayTraceResult hit = eyes.getWorld()
                .rayTraceEntities(eyes, eyes.getDirection(), LOOK_DISTANCE, 0, Mannequin.class::isInstance);
        if (hit == null || hit.getHitEntity() == null) return false;
        // The figure of the pack stands in the same place
        return hit.getHitEntity().getNearbyEntities(SAME_PLACE, SAME_PLACE, SAME_PLACE).stream()
                        .anyMatch(this::isOne)
                || isOne(hit.getHitEntity());
    }

    private boolean isOne(Entity entity) {
        return this.npcs.lookOf(entity, this).isPresent();
    }
    // endregion

    /** Before anybody else asks whose NPC it is. What an NPC does can change later, so all of them are looked after. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Mannequin figure)) return;
        PersistentDataContainer data = figure.getPersistentDataContainer();
        if (this.npc.id().equals(data.get(StationNpcs.MARK_KEY, PersistentDataType.STRING))) {
            data.remove(StationNpcs.MARK_KEY);
            this.npcs.adopt(figure, this);
        }
        if (!this.npcs.isNpc(figure) || !this.lookedAfter.add(figure)) return;
        this.people.addPackFigure(figure, this.npc.person(), new InPlaceOf(figure));
        this.people.addMarker(figure, this.npc, () -> isOne(figure));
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
