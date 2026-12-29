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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/** Makes the values of a {@link Device} better at the bench, one by one. */
public final class DeviceUpgrades implements Upgradable {

    private final Messages messages;
    private final LeveledItem items;
    private final Track<?> track;
    private final BooleanSupplier usable;

    /** @param usable whether the item does anything at the moment: nobody pays for what is switched off */
    public DeviceUpgrades(Messages messages, LeveledItem items, Track<?> track, BooleanSupplier usable) {
        this.messages = messages;
        this.items = items;
        this.track = track;
        this.usable = usable;
    }

    private Device device() {
        return this.track.device();
    }

    @Override
    public Optional<String> kind(ItemStack item) {
        boolean isMine = this.track.isOn() && this.usable.getAsBoolean() && this.items.takesLevel(item);
        return isMine ? Optional.of(device().id()) : Optional.empty();
    }

    @Override
    public List<Upgrade> upgrades(ItemStack item) {
        return device().values().stream()
                .map(this::upgrade)
                .filter(upgrade -> upgrade.maxLevel() > 0)
                .toList();
    }

    private Upgrade upgrade(DeviceValue value) {
        List<Price> prices = this.track.steps(value).stream().map(Step::price).toList();
        return new Upgrade(id(value), value.kind().nameKey(), value.kind().icon(), prices, device());
    }

    private String id(DeviceValue value) {
        return device().id() + "_" + value.id();
    }

    private DeviceValue value(String upgrade) {
        return device().values().stream()
                .filter(value -> id(value).equals(upgrade))
                .findFirst()
                .orElseThrow();
    }

    @Override
    public int level(ItemStack item, Upgrade upgrade) {
        return this.track.level(value(upgrade.id()), this.items.levels(item));
    }

    @Override
    public ItemStack with(ItemStack item, Kit kit) {
        Levels levels = this.items.levels(item);
        boolean isForAll = kit.upgrade().equals(device().id());
        return this.items.withLevels(
                item, isForAll ? levels.withAll(kit.level()) : levels.with(value(kit.upgrade()), kit.level()));
    }

    @Override
    public Component effect(ItemStack item, Upgrade upgrade, int level) {
        DeviceValue value = value(upgrade.id());
        Step step = this.track.steps(value).get(level - 1);
        Object[] numbers = value.figures().stream()
                .map(figure -> figure.text(step.figures().get(figure)))
                .toArray();
        return this.messages.text(value.kind().effectKey(), numbers);
    }
}
