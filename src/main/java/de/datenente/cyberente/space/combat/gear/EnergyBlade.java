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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.upgrades.BladePower;
import de.datenente.cyberente.space.upgrades.LevelTag;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.Track;
import org.bukkit.inventory.ItemStack;

/**
 * The levels of the energy blade. Its damage is a value of the item, so the game counts and shows it: it stays as it was when
 * the level was built in, also while the levels are switched off.
 */
public final class EnergyBlade implements LeveledItem {

    private static final LevelTag LEVELS = new LevelTag(SpaceKeys.of("blade_level"), SpaceKeys.of("blade_levels"));

    private final Messages messages;
    private final CombatItems items;
    private final Track<BladePower> track;

    public EnergyBlade(Messages messages, CombatConfig config, Track<BladePower> track) {
        this.messages = messages;
        this.items = new CombatItems(messages, config);
        this.track = track;
    }

    /** What is lent goes back: nobody pays for that. */
    @Override
    public boolean takesLevel(ItemStack item) {
        return CombatItem.BLADE.is(item) && !Gear.isGear(item) && LEVELS.isReadable(item.getPersistentDataContainer());
    }

    @Override
    public Levels levels(ItemStack item) {
        return CombatItem.BLADE.is(item) ? LEVELS.read(item.getPersistentDataContainer()) : Levels.NONE;
    }

    @Override
    public ItemStack withLevels(ItemStack item, Levels levels) {
        ItemStack better = this.items.improve(
                item,
                this.track.device().text(this.messages, levels),
                this.track.at(levels).moreDamage());
        better.editPersistentDataContainer(data -> LEVELS.write(data, levels));
        return better;
    }
}
