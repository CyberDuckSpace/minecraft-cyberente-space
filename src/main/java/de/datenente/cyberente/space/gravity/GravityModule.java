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
package de.datenente.cyberente.space.gravity;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.upgrades.GravityPower;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.vehicles.model.CarViewers;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the gravity laser and the heavy objects together. What there is to carry comes from others, first of all missions.
 * As a weapon the laser also takes monsters. */
public final class GravityModule {

    private final GravityLaser laser;
    private final HeavyObjects objects;

    /**
     * @param rules which monsters it may take
     * @param levels what the levels of the laser bring
     * @param battery of the laser
     */
    public GravityModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            HitRules rules,
            Track<GravityPower> levels,
            DevicePower battery) {
        BooleanSupplier enabled = features.when(Feature.GRAVITY_LASER);
        CarViewers viewers = new CarViewers(core.getBedrockPlayers(), core.getResourcePackPlayers()::hasPack);
        this.laser = new GravityLaser(messages);
        LaserHands hands = new LaserHands(this.laser, levels, battery);
        this.objects = new HeavyObjects(new HeavyObjects.Services(
                plugin, core.getPlatform().isFolia(), scheduler, messages, viewers, hands, enabled));
        BooleanSupplier guns = features.when(Feature.GUNS);
        HeldMobs mobs = new HeldMobs(new HeldMobs.Services(
                core.getPlatform().isFolia(),
                scheduler,
                messages,
                viewers,
                hands,
                rules,
                () -> enabled.getAsBoolean() && guns.getAsBoolean()));
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(this.objects, plugin);
        events.registerEvents(mobs, plugin);
        events.registerEvents(new GravityListener(this.objects, mobs, hands, messages, viewers), plugin);
        events.registerEvents(new CraftingGuard(List.of(this.laser::is)), plugin);
        core.getExtraItems().add(GravityLaser.ID, enabled, this.laser::create);
    }

    public GravityLaser laser() {
        return this.laser;
    }

    public HeavyObjects objects() {
        return this.objects;
    }
}
