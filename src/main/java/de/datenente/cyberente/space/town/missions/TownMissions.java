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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.features.CreativeFree;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.FieldWork;
import de.datenente.cyberente.space.missions.Leader;
import de.datenente.cyberente.space.missions.MissionKind;
import de.datenente.cyberente.space.missions.Missions;
import de.datenente.cyberente.space.missions.TaskSettings;
import de.datenente.cyberente.space.missions.gear.GearKeeper;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.Towns;
import de.datenente.cyberente.space.town.residents.ResidentRole;
import de.datenente.cyberente.space.town.residents.RoleActions;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** The kinds of missions of the town, and the desk of its mayor. */
public final class TownMissions {

    /** Buttons of the menu only work this close (blocks). */
    private static final double REACH = 10;

    /** What it needs of the plugin. */
    public record Services(JavaPlugin plugin, TaskScheduler scheduler, Messages messages, Features features) {}

    private final Services services;
    private final Missions missions;
    private final RaceWork.Boats boats;

    public TownMissions(Services services, Missions missions, RaceWork.Boats boats) {
        this.services = services;
        this.missions = missions;
        this.boats = boats;
    }

    /** While the plugins are enabled: {@code missions.json} names these kinds. */
    public void register(Towns towns, RoleActions actions, GearKeeper gear) {
        Messages messages = this.services.messages();
        TownSpots spots = new TownSpots(towns, this.services.features().when(Feature.DUCK_TOWN));
        ErrandWork errands = new ErrandWork(messages, this.missions, gear);
        kind(ErrandTask.TYPE, TaskSettings.Factory.always(new ErrandTask(messages, spots)), errands);
        kind(
                LetterTask.TYPE,
                TaskSettings.Factory.always(new LetterTask(messages, spots)),
                new LetterWork(messages, this.missions, spots));
        kind(
                SearchTask.TYPE,
                TaskSettings.Factory.always(new SearchTask(messages, spots)),
                new SearchWork(this.services.plugin(), this.services.scheduler(), messages, this.missions));
        kind(
                RaceTask.TYPE,
                TaskSettings.Factory.always(new RaceTask(messages, spots)),
                new RaceWork(this.services.scheduler(), messages, this.missions, this.boats));
        kind(
                TownRepairTask.TYPE,
                TownRepairTask.factory(messages, spots),
                new TownRepairWork(
                        this.services.scheduler(), messages, this.missions, CreativeFree.of(this.services.features())));
        errands.addTo(actions);
        actions.before(ResidentRole.MISSIONS, this::visit);
        towns.onReady(town -> town.layout().spots(TownLayout.Kind.HALL).stream()
                .findFirst()
                .flatMap(town::at)
                .ifPresent(place -> this.missions.standAt(Leader.MATHILDE, place)));
    }

    private <W extends FieldWork & Listener> void kind(String type, TaskSettings.Factory tasks, W work) {
        this.missions.registerKind(new MissionKind(type, tasks, work));
        this.services.plugin().getServer().getPluginManager().registerEvents(work, this.services.plugin());
    }

    /** While missions are switched off the mayor only says something. */
    private boolean visit(Player player) {
        if (!isOn()) return false;
        Location desk = player.getLocation();
        this.missions.visit(player, Leader.MATHILDE, () -> isOn() && isNear(player, desk));
        return true;
    }

    private boolean isOn() {
        return this.services.features().isOn(Feature.MISSIONS)
                && this.services.features().isOn(Feature.DUCK_TOWN);
    }

    private static boolean isNear(Player player, Location desk) {
        return player.getWorld().equals(desk.getWorld()) && player.getLocation().distanceSquared(desk) <= REACH * REACH;
    }
}
