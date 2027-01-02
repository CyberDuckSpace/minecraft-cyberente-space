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
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.combat.HitRules;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.gear.Tool;
import de.datenente.cyberente.space.moon.laser.LaserBolts;
import de.datenente.cyberente.space.tools.CraftingGuard;
import de.datenente.cyberente.space.tools.HandMotion;
import de.datenente.cyberente.space.upgrades.GunPower;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/** Puts the laser gun and the heavy laser rifle together. */
public final class GunModule {

    /** What the levels of the guns bring. */
    public record Tracks(Track<GunPower> laserGun, Track<GunPower> laserRifle) {}

    /** The first pack that holds guns with both arms. */
    private static final Version TWO_HANDS = Version.of(7, 2, 0);

    private final LaserGun gun;
    private final LaserRifle rifle;
    private final BooleanSupplier enabled;

    /**
     * @param rules who may be hit where
     * @param crystal a moon crystal, for the recipe
     * @param power their batteries
     * @param pack whether players get at least this version of the resource pack
     */
    public GunModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            HitRules rules,
            Tracks levels,
            ItemStack crystal,
            DevicePower power,
            Predicate<Version> pack) {
        this.gun = new LaserGun(messages);
        this.rifle = new LaserRifle(messages);
        this.enabled = features.when(Feature.GUNS);
        PluginManager events = plugin.getServer().getPluginManager();
        List<Predicate<@Nullable ItemStack>> ours = List.of(this.gun::is, this.rifle::is);
        Predicate<@Nullable ItemStack> isGun = item -> ours.stream().anyMatch(rule -> rule.test(item));
        GunHold hold = new GunHold(scheduler, isGun, core.getBedrockPlayers()::isBedrock, () -> pack.test(TWO_HANDS));
        HandMotion motion = new HandMotion(scheduler, core.getBedrockPlayers()::isBedrock, hold::shown);
        LaserBolts bolts = new LaserBolts(plugin, scheduler, core.getBedrockPacks());
        LaserShot shot = new LaserShot(rules, bolts, GunStyle.LASER_GUN);
        LaserShot heavyShot = new LaserShot(rules, bolts, GunStyle.LASER_RIFLE);
        for (GunListener listener : List.of(
                new GunListener(
                        this.gun,
                        shot,
                        levels.laserGun(),
                        messages,
                        core.getBedrockPlayers(),
                        DeviceKind.LASER_GUN,
                        power,
                        motion,
                        this.enabled),
                new GunListener(
                        this.rifle,
                        heavyShot,
                        levels.laserRifle(),
                        messages,
                        core.getBedrockPlayers(),
                        DeviceKind.LASER_RIFLE,
                        power,
                        motion,
                        this.enabled))) {
            events.registerEvents(listener, plugin);
        }
        for (Listener listener : List.of(hold, new CrossbowGuard(isGun), new CraftingGuard(ours))) {
            events.registerEvents(listener, plugin);
        }
        core.getExtraItems().add(LaserGun.ID, this.enabled, this.gun::create);
        core.getExtraItems().add(LaserRifle.ID, this.enabled, this.rifle::create);
        this.rifle.registerRecipe(plugin, crystal);
        events.registerEvents(new SwitchedRecipe(recipe -> this.rifle.is(recipe.getResult()), this.enabled), plugin);
    }

    /** What it takes for a fight; nothing while the guns are off. Whoever has a rifle needs no laser gun. */
    public List<Tool> lend(String run) {
        if (!this.enabled.getAsBoolean()) return List.of();
        Tool tool = this.gun.asTool(run);
        return List.of(new Tool(tool.item(), tool.name(), tool.isIt().or(this.rifle::is), tool.lent()));
    }
}
