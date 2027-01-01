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
package de.datenente.cyberente.space.combat.gear;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.features.SwitchedRecipe;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.battery.DevicePower;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.features.Features;
import de.datenente.cyberente.space.missions.gear.Tool;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the things for fights together: energy blade, energy shield, space ration and med kit. */
public final class CombatGear {

    private final CombatItems items;
    private final BooleanSupplier enabled;

    /**
     * @param crystal a moon crystal, for the recipes
     * @param battery of the blade
     */
    public CombatGear(
            JavaPlugin plugin,
            CyberEnteCore core,
            Messages messages,
            Features features,
            CombatConfig config,
            ItemStack crystal,
            DevicePower battery) {
        this.items = new CombatItems(messages, config);
        this.enabled = features.when(Feature.COMBAT_GEAR);
        this.items.registerRecipes(plugin, crystal);
        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(new CombatCraftListener(this.items), plugin);
        events.registerEvents(
                new SwitchedRecipe(recipe -> CombatItem.of(recipe.getResult()).isPresent(), this.enabled), plugin);
        events.registerEvents(new BladeListener(config.blade().push(), battery, this.enabled), plugin);
        events.registerEvents(
                new MedKitListener(config.medKit(), messages, core.getBedrockPlayers(), this.enabled), plugin);
        for (CombatItem kind : CombatItem.values()) {
            core.getExtraItems().add(kind.id(), this.enabled, () -> this.items.create(kind));
        }
    }

    /** What it takes for a fight besides the laser gun; nothing while it is off. What is used up is not lent. */
    public List<Tool> lend(String run) {
        if (!this.enabled.getAsBoolean()) return List.of();
        return Stream.of(CombatItem.BLADE, CombatItem.SHIELD)
                .map(kind -> this.items.asTool(kind, run))
                .toList();
    }
}
