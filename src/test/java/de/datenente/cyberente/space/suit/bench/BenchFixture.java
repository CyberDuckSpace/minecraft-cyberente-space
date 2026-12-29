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
package de.datenente.cyberente.space.suit.bench;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import de.datenente.cyberente.space.upgrades.Device;
import de.datenente.cyberente.space.upgrades.DeviceUpgrades;
import de.datenente.cyberente.space.upgrades.DeviceValue;
import de.datenente.cyberente.space.upgrades.Figure;
import de.datenente.cyberente.space.upgrades.LeveledItem;
import de.datenente.cyberente.space.upgrades.Levels;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Track;
import de.datenente.cyberente.space.upgrades.Track.Step;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import de.datenente.cyberente.space.upgrades.ValueKind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;
import org.mockito.MockedStatic;

/** A player with an inventory, a tray and a kind of item that gets better, without a server. */
final class BenchFixture implements AutoCloseable {

    static final int STORAGE = 36;
    private static final Figure FIGURE = Figure.whole("damage", 0, 9);
    private static final DeviceValue DAMAGE = new DeviceValue(ValueKind.DAMAGE, 3, FIGURE);
    private static final DeviceValue RANGE = new DeviceValue(ValueKind.RANGE, 3, FIGURE);
    private static final Device DEVICE = new Device("gun", "any", DAMAGE, RANGE);
    static final Upgrade POWER = upgrade(DAMAGE);
    static final Upgrade REACH = upgrade(RANGE);

    /** Level 1 to 3 of each module for 10, 20 and 30. */
    private static SuitPrices prices() {
        List<Price> levels = List.of(new Price(10, 0, 0), new Price(20, 0, 0), new Price(30, 0, 0));
        return new SuitPrices(
                Stream.of(SuitModule.values()).collect(Collectors.toMap(module -> module, module -> levels)));
    }

    private static Upgrade upgrade(DeviceValue value) {
        List<Price> prices = List.of(new Price(1, 0, 0), new Price(2, 0, 0), new Price(3, 0, 0));
        return new Upgrade(
                "gun_" + value.id(), value.kind().nameKey(), value.kind().icon(), prices, DEVICE);
    }

    final Player player = mock();
    final BenchTray tray = mock();
    final Guns guns = new Guns();
    final SuitItems suits = mock();
    private final ModuleUpgrades moduleUpgrades = new ModuleUpgrades(this.suits, mock(), prices());
    final SuitWorkshop workshop = new SuitWorkshop(
            this.suits, mock(), this.moduleUpgrades, this.tray, List.of(this.guns.upgrades), any -> false);

    /** Slots of the inventory. */
    final @Nullable ItemStack[] slots = new ItemStack[STORAGE + 5];

    private final Map<ItemStack, Kit> kits = new IdentityHashMap<>();
    private final ItemStack nothing = mock();
    private @Nullable ItemStack onTray;
    private ItemStack cursor = this.nothing;
    private final MockedStatic<UpgradeKits> kitItems = mockStatic(UpgradeKits.class);

    BenchFixture() {
        when(this.nothing.isEmpty()).thenReturn(true);
        this.kitItems
                .when(() -> UpgradeKits.of(nullable(ItemStack.class)))
                .thenAnswer(call -> Optional.ofNullable(this.kits.get(call.<ItemStack>getArgument(0))));
        PlayerInventory inventory = mock();
        when(this.player.getInventory()).thenReturn(inventory);
        when(inventory.getSize()).thenReturn(this.slots.length);
        when(inventory.getStorageContents()).thenAnswer(call -> Arrays.copyOf(this.slots, STORAGE));
        when(inventory.getItem(anyInt())).thenAnswer(call -> this.slots[call.<Integer>getArgument(0)]);
        when(inventory.firstEmpty()).thenAnswer(call -> firstEmpty());
        doAnswer(call -> this.slots[call.<Integer>getArgument(0)] = call.getArgument(1))
                .when(inventory)
                .setItem(anyInt(), nullable(ItemStack.class));
        when(this.player.getItemOnCursor()).thenAnswer(call -> this.cursor);
        doAnswer(call -> this.cursor = Objects.requireNonNullElse(call.getArgument(0), this.nothing))
                .when(this.player)
                .setItemOnCursor(nullable(ItemStack.class));
        when(this.tray.group(any())).thenReturn("");
        when(this.tray.item(any())).thenAnswer(call -> Optional.ofNullable(this.onTray));
        doAnswer(call -> this.onTray = call.getArgument(1)).when(this.tray).set(any(), nullable(ItemStack.class));
        when(this.tray.take(any())).thenAnswer(call -> {
            List<ItemStack> items = Stream.ofNullable(this.onTray).toList();
            this.onTray = null;
            return items;
        });
    }

    private int firstEmpty() {
        return Arrays.asList(this.slots).subList(0, STORAGE).indexOf(null);
    }

    // region Items
    /** Guns: their level is in the item. The bench gets them like the real ones. */
    static final class Guns implements LeveledItem {

        private static final List<Step> STEPS = POWER.prices().stream()
                .map(price -> new Step(Map.of(FIGURE, 1.0), price))
                .toList();

        private final Upgradable upgrades = new DeviceUpgrades(
                mock(Messages.class),
                this,
                new Track<>(DEVICE, Map.of(DAMAGE, STEPS, RANGE, STEPS), () -> this.isOn, strength -> strength),
                () -> this.isUsable);

        private final Map<ItemStack, Levels> levels = new IdentityHashMap<>();
        boolean isBroken;
        boolean isOn = true;
        boolean isUsable = true;

        @Override
        public boolean takesLevel(ItemStack item) {
            return this.levels.containsKey(item);
        }

        @Override
        public Levels levels(ItemStack item) {
            return this.levels.get(item);
        }

        @Override
        public ItemStack withLevels(ItemStack item, Levels better) {
            if (this.isBroken) throw new IllegalStateException("broken");
            return create(better);
        }

        /** Of the damage. */
        int level(ItemStack item) {
            return levels(item).of(DAMAGE);
        }

        int range(ItemStack item) {
            return levels(item).of(RANGE);
        }

        ItemStack create(int damage) {
            return create(damage == 0 ? Levels.NONE : Levels.NONE.with(DAMAGE, damage));
        }

        ItemStack create(Levels levels) {
            ItemStack gun = item();
            this.levels.put(gun, levels);
            return gun;
        }
    }

    static ItemStack item() {
        ItemStack item = mock();
        when(item.getAmount()).thenReturn(1);
        when(item.getPersistentDataContainer()).thenReturn(mock());
        return item;
    }

    ItemStack kit(int level) {
        return kit(POWER.id(), level);
    }

    /** From before each value had a level of its own. */
    ItemStack oldKit(int level) {
        return kit(DEVICE.id(), level);
    }

    private ItemStack kit(String upgrade, int level) {
        ItemStack kit = item();
        this.kits.put(kit, new Kit(upgrade, level));
        return kit;
    }

    void setCursor(ItemStack item) {
        this.cursor = item;
    }

    void fill() {
        for (int slot = 0; slot < STORAGE; slot++) {
            if (this.slots[slot] == null) this.slots[slot] = item();
        }
    }

    /** All the player has, wherever it is. */
    private List<ItemStack> everything() {
        List<ItemStack> all = new ArrayList<>(Arrays.asList(this.slots));
        all.add(this.onTray);
        all.add(this.cursor);
        return all.stream().filter(Objects::nonNull).toList();
    }

    int guns() {
        return (int) everything().stream().filter(this.guns.levels::containsKey).count();
    }

    /** What was paid for: levels in guns and those that wait as a kit. */
    int paid() {
        return everything().stream()
                .mapToInt(
                        item -> this.guns.levels.getOrDefault(item, Levels.NONE).of(DAMAGE)
                                + (this.kits.containsKey(item) ? 1 : 0))
                .sum();
    }
    // endregion

    @Override
    public void close() {
        this.kitItems.close();
    }
}
