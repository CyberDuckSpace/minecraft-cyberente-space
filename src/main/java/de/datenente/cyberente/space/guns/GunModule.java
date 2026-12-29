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
package de.datenente.cyberente.space.guns;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.gear.Tool;
import de.datenente.cyberente.space.tools.HandToolListener;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the laser gun together. */
public final class GunModule {

    private final LaserGun gun;
    private final BooleanSupplier enabled;

    /**
     * @param rules who may be hit where
     * @param levels what the levels of the gun bring
     */
    public GunModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            HitRules rules,
            Track<GunPower> levels) {
        this.gun = new LaserGun(messages);
        LaserShot shot = new LaserShot(rules, scheduler);
        this.enabled = features.when(Feature.GUNS);
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(
                new GunListener(this.gun, shot, levels, messages, core.getBedrockPlayers(), this.enabled), plugin);
        events.registerEvents(new HandToolListener(this.gun), plugin);
        core.getExtraItems().add(LaserGun.ID, this.enabled, this.gun::create);
    }

    /** What it takes for a fight; nothing while the guns are off. */
    public List<Tool> lend(String run) {
        return this.enabled.getAsBoolean() ? List.of(this.gun.asTool(run)) : List.of();
    }
}
