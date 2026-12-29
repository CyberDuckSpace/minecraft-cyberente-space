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

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Makes a {@link LeveledItem} better at the bench: all its values together, level by level. */
public final class LevelUpgrade<T> implements Upgradable {

    /** How it is called at the bench, see {@link Upgrade}. */
    public record Label(String id, String nameKey, Material icon) {}

    private final Upgrade upgrade;
    private final LeveledItem items;
    private final Track<T> track;
    private final BooleanSupplier usable;
    private final Function<T, Component> effect;

    /**
     * @param usable whether the item does anything at the moment: nobody pays for what is switched off
     * @param effect the values of a level as text
     */
    public LevelUpgrade(
            Label label, LeveledItem items, Track<T> track, BooleanSupplier usable, Function<T, Component> effect) {
        this.upgrade = new Upgrade(label.id(), label.nameKey(), label.icon(), track.prices());
        this.items = items;
        this.track = track;
        this.usable = usable;
        this.effect = effect;
    }

    @Override
    public Optional<String> kind(ItemStack item) {
        boolean isMine = this.track.isOn() && this.usable.getAsBoolean() && this.items.takesLevel(item);
        return isMine ? Optional.of(this.upgrade.id()) : Optional.empty();
    }

    @Override
    public List<Upgrade> upgrades(ItemStack item) {
        return List.of(this.upgrade);
    }

    @Override
    public int level(ItemStack item, Upgrade ignored) {
        return this.items.level(item);
    }

    @Override
    public ItemStack with(ItemStack item, Upgrade ignored, int level) {
        return this.items.withLevel(item, level);
    }

    @Override
    public Component effect(ItemStack item, Upgrade ignored, int level) {
        return this.track.at(level).map(this.effect).orElse(Component.empty());
    }
}
