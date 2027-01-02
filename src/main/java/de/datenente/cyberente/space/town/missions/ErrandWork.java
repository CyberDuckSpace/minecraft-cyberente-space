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
package de.datenente.cyberente.space.town.missions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.Assignment;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.Trip;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.RoleActions;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** The parcels between the ducks. A click on the one who sends it hands it out, one on the receiver counts it. */
final class ErrandWork implements FieldWork, Listener {

    private final Messages messages;
    private final Missions missions;
    private final GearKeeper gear;

    /** Who has which parcel with them, by its step. */
    private final Map<UUID, String> carried = new ConcurrentHashMap<>();

    /** The last step whose sender a player was told. */
    private final Map<UUID, String> told = new ConcurrentHashMap<>();

    ErrandWork(Messages messages, Missions missions, GearKeeper gear) {
        this.messages = messages;
        this.missions = missions;
        this.gear = gear;
    }

    /** Before the ducks do what they usually do. */
    void addTo(RoleActions actions) {
        for (ErrandPost post : ErrandPost.values()) {
            actions.before(post.role(), player -> click(player, post.role()));
        }
    }

    // region On the way
    @Override
    public void look(Player player, Assignment assignment) {
        if (!(assignment.mission().task() instanceof ErrandTask task) || !task.isOpen()) return;
        UUID uuid = player.getUniqueId();
        String step = assignment.stepId();
        if (isCarrying(player, assignment)) {
            this.carried.put(uuid, step);
        } else {
            this.carried.remove(uuid);
            if (!step.equals(this.told.put(uuid, step))) {
                this.messages.send(player, "town.mission.errand.fetch", name(ErrandTask.from(assignment)));
            }
        }
    }

    @Override
    public Trip trip(Assignment assignment) {
        return this.carried.containsValue(assignment.stepId()) ? Trip.BACK : Trip.OUT;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.carried.remove(event.getPlayer().getUniqueId());
        this.told.remove(event.getPlayer().getUniqueId());
    }

    private static boolean isCarrying(Player player, Assignment assignment) {
        return Arrays.stream(player.getInventory().getContents())
                .anyMatch(item -> ErrandTask.isParcel(item, assignment));
    }

    private Component name(ErrandPost post) {
        return this.messages.text(post.nameKey());
    }
    // endregion

    // region At the ducks
    /** @return whether the click was about a parcel */
    private boolean click(Player player, ResidentRole role) {
        Assignment assignment = this.missions.tracked(player.getUniqueId()).orElse(null);
        if (assignment == null || !(assignment.mission().task() instanceof ErrandTask task) || !task.isOpen())
            return false;
        if (isCarrying(player, assignment)) {
            if (ErrandTask.to(assignment).role() != role) return false;
            bring(player, assignment);
            return true;
        }
        if (ErrandTask.from(assignment).role() != role) return false;
        fetch(player, task, assignment);
        return true;
    }

    private void fetch(Player player, ErrandTask task, Assignment assignment) {
        if (!this.gear.hand(player, task.parcel(assignment))) return;
        this.carried.put(player.getUniqueId(), assignment.stepId());
        this.messages.send(player, "town.mission.errand.bring", name(ErrandTask.to(assignment)));
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.6f, 1f);
    }

    /** The parcel goes with its step, see {@link GearKeeper}. */
    private void bring(Player player, Assignment assignment) {
        this.missions.countStep(player, assignment);
        SoundGroup.MISSIONS.play(
                player, player.getLocation(), Sound.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 0.6f, 1.6f);
    }
    // endregion
}
