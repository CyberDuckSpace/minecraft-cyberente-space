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
package de.datenente.cyberente.space.upgrades;

import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/**
 * A kind of item the suit bench makes better in levels. The bench does the rest for all of them: the slot, the list for
 * Bedrock, the price, and that nothing is lost ({@link UpgradeKits}). Whoever has another kind, for example a weapon, writes
 * one of these and hands it to {@code SuitSetup}; for a {@link Device} there are the {@link DeviceUpgrades} already.
 *
 * <p>The level is saved in the item. While the switch of the kind is off, {@link #kind} is empty.
 */
public interface Upgradable {

    /** The most the window has room for. */
    int MAX_UPGRADES = 4;

    /**
     * What sort of item it is, so a menu that is old notices when another one lies there.
     *
     * @return empty if it is none of these; only single items are asked for
     */
    Optional<String> kind(ItemStack item);

    /** What can get better about it, at most {@link #MAX_UPGRADES}. */
    List<Upgrade> upgrades(ItemStack item);

    /** What the item lacks for the level after the last one of the upgrade; empty if there is none. */
    default Optional<Component> limit(ItemStack item, Upgrade upgrade) {
        return Optional.empty();
    }

    /** 0 if it is as it was made. */
    int level(ItemStack item, Upgrade upgrade);

    /** The same item with what the kit brings; everything else about it stays. */
    ItemStack with(ItemStack item, Kit kit);

    /**
     * What this level does for this item, short.
     *
     * @param level from 1
     */
    Component effect(ItemStack item, Upgrade upgrade, int level);
}
