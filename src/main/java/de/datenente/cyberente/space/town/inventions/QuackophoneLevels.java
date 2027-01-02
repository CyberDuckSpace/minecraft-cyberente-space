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
package de.datenente.cyberente.space.town.inventions;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.upgrades.LevelTag;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.QuackPower;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/** The levels of the quackophone, see {@link QuackPower}. */
public final class QuackophoneLevels implements LeveledItem {

    private static final LevelTag LEVELS =
            new LevelTag(SpaceKeys.of("quackophone_level"), SpaceKeys.of("quackophone_levels"));

    private final Messages messages;

    public QuackophoneLevels(Messages messages) {
        this.messages = messages;
    }

    @Override
    public boolean takesLevel(ItemStack item) {
        return InventionItems.is(item, Invention.QUACKOPHONE) && LEVELS.isReadable(item.getPersistentDataContainer());
    }

    @Override
    public Levels levels(ItemStack item) {
        return of(item);
    }

    static Levels of(ItemStack item) {
        return InventionItems.is(item, Invention.QUACKOPHONE)
                ? LEVELS.read(item.getPersistentDataContainer())
                : Levels.NONE;
    }

    @Override
    public ItemStack withLevels(ItemStack item, Levels levels) {
        List<Component> lore = new ArrayList<>(this.messages.lines(Invention.QUACKOPHONE.loreKey()));
        if (!levels.isNone()) lore.add(QuackPower.DEVICE.text(this.messages, levels));
        ItemStack better = item.clone();
        better.editMeta(meta -> meta.lore(lore.stream()
                .map(line -> line.decoration(TextDecoration.ITALIC, false))
                .toList()));
        better.editPersistentDataContainer(data -> LEVELS.write(data, levels));
        return better;
    }
}
