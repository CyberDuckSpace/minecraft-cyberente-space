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
package de.datenente.cyberente.space.mining;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.tools.HandMotion;
import de.datenente.cyberente.space.tools.HandToolListener;
import de.datenente.cyberente.space.upgrades.MiningPower;
import de.datenente.cyberente.space.upgrades.Track;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts drill and mining laser together. */
public final class MiningModule {

    private final MiningTools tools;

    /**
     * @param crystal a moon crystal, for the recipes
     * @param drillLevels what the levels of the drill bring
     * @param laserLevels what the levels of the laser bring
     * @param battery of both
     */
    public MiningModule(
            JavaPlugin plugin,
            CyberEnteCore core,
            TaskScheduler scheduler,
            Messages messages,
            Features features,
            ItemStack crystal,
            Track<MiningPower> drillLevels,
            Track<MiningPower> laserLevels,
            DevicePower battery) {
        MiningDrill drill = new MiningDrill(messages);
        MiningLaser laser = new MiningLaser(messages);
        this.tools = new MiningTools(drill, laser, drillLevels, laserLevels, battery);
        BooleanSupplier enabled = features.when(Feature.MINING_TOOLS);
        BlockMiner miner = new BlockMiner();
        HandMotion motion = new HandMotion(scheduler, core.getBedrockPlayers()::isBedrock);
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(new MiningListener(this.tools, miner, motion, messages, enabled), plugin);
        events.registerEvents(
                new MiningLaserListener(
                        new MiningBeam.Services(scheduler, messages, this.tools, miner, motion, enabled),
                        core.getBedrockPlayers()),
                plugin);
        MiningRecipes.register(plugin, drill, laser, crystal);
        events.registerEvents(
                new SwitchedRecipe(recipe -> this.tools.of(recipe.getResult()).isPresent(), enabled), plugin);
        for (MiningTool tool : List.of(drill, laser)) {
            events.registerEvents(new HandToolListener(tool), plugin);
        }
        core.getExtraItems().add(MiningDrill.ID, enabled, drill::create);
        core.getExtraItems().add(MiningLaser.ID, enabled, laser::create);
    }

    /** How much more of the ores of the planets this item finds, like the enchantment. */
    public int luck(ItemStack item) {
        return this.tools.luck(item);
    }
}
