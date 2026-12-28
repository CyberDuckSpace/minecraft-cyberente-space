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
package de.datenente.cyberente.space.missions.probe;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.MissionItem;
import de.datenente.cyberente.space.missions.gear.Gear;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The data storage from a probe. It only counts for the player and the step it was found for, so nobody can collect
 * them in advance.
 *
 * @param step see {@code Assignment#stepId}
 */
record ProbeData(Messages messages, String step) implements MissionItem {

    private static final Material MATERIAL = Material.PAPER;
    private static final NamespacedKey MODEL = SpaceKeys.of("probe_data");

    @Override
    public Component name() {
        return this.messages.text("probe.data.name");
    }

    @Override
    public ItemStack create(int amount) {
        return Gear.create(MATERIAL, this.step, name(), this.messages.lines("probe.data.lore"), MODEL)
                .asQuantity(amount);
    }

    @Override
    public boolean matches(@Nullable ItemStack item) {
        return Gear.run(item).filter(this.step::equals).isPresent();
    }
}
