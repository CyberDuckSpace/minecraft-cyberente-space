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
package de.datenente.cyberente.space.battery.gear;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.battery.BatteryConfig;
import de.datenente.cyberente.space.battery.Charge;
import de.datenente.cyberente.space.battery.ChargeLook;
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.battery.Durability;
import de.datenente.cyberente.space.upgrades.Price;
import de.datenente.cyberente.space.upgrades.Upgradable;
import de.datenente.cyberente.space.upgrades.Upgrade;
import de.datenente.cyberente.space.upgrades.UpgradeKits.Kit;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.persistence.PersistentDataContainerView;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Makes worn devices as good as new. That costs the share of the price that the device is worn. A repair that is paid but not
 * done yet is an item, like a paid level of an upgrade: at every moment the order, the item or the repaired device is there.
 *
 * <p>It is an {@link Upgradable} without upgrades: so the bench also takes devices that nothing else gets better about, for
 * example while the upgrades are switched off.
 */
public final class Repairs implements Upgradable {

    /** How a repair is paid. */
    public enum Way {
        COINS,
        MATERIAL
    }

    /**
     * A paid repair.
     *
     * @param percent of the wear it takes away
     */
    public record Paid(DeviceKind kind, int percent) {}

    private static final Material KIT = Material.ECHO_SHARD;
    private static final NamespacedKey KIND = SpaceKeys.of("repair_kit");
    private static final NamespacedKey PERCENT = SpaceKeys.of("repair_kit_percent");

    private final Devices devices;
    private final BatteryConfig config;
    private final ChargeLook look;
    private final Messages messages;
    private final BooleanSupplier enabled;

    /** @param enabled while it is off nothing is repaired */
    public Repairs(Devices devices, BatteryConfig config, ChargeLook look, Messages messages, BooleanSupplier enabled) {
        this.devices = devices;
        this.config = config;
        this.look = look;
        this.messages = messages;
        this.enabled = enabled;
    }

    // region Devices
    /** Which device it is; empty if there is nothing to repair about this kind of item. */
    public Optional<DeviceKind> device(ItemStack item) {
        return this.enabled.getAsBoolean() ? this.devices.of(item) : Optional.empty();
    }

    /** In percent. */
    public int worn(ItemStack item) {
        return device(item).map(kind -> Charge.of(item, kind).worn()).orElse(0);
    }

    /** For this much wear, at least 1 of what is asked for at all. */
    public Price price(Paid repair, Way way) {
        Price full = this.config.repair(repair.kind());
        return switch (way) {
            case COINS -> new Price(share(full.coins(), repair.percent()), 0, 0);
            case MATERIAL ->
                new Price(
                        0,
                        (int) share(full.crystals(), repair.percent()),
                        (int) share(full.ore(), repair.percent()),
                        (int) share(full.resin(), repair.percent()));
        };
    }

    static long share(long full, int percent) {
        return Math.ceilDiv(full * percent, Charge.FULL);
    }

    /** The device with less wear; everything else about it stays. */
    public ItemStack repaired(ItemStack item, Paid repair) {
        ItemStack better = item.clone();
        if (repair.kind().hasDurability()) {
            Durability.repair(better, repair.percent());
        } else {
            Charge.of(better, repair.kind()).wornBy(-repair.percent()).save(better, repair.kind());
        }
        this.look.show(better, repair.kind(), Charge.of(better, repair.kind()));
        return better;
    }
    // endregion

    // region Paid ones
    public ItemStack kit(Paid repair) {
        ItemStack item = ItemStack.of(KIT);
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        item.editMeta(meta -> {
            meta.itemName(this.messages.text(
                    "battery.repair.kit", this.messages.text(repair.kind().nameKey()), repair.percent()));
            Component lore = this.messages.text("battery.repair.kit-info");
            meta.lore(List.of(lore.decoration(TextDecoration.ITALIC, false)));
            meta.getPersistentDataContainer()
                    .set(KIND, PersistentDataType.STRING, repair.kind().id());
            meta.getPersistentDataContainer().set(PERCENT, PersistentDataType.INTEGER, repair.percent());
        });
        return item;
    }

    /** Empty for all other items. */
    public static Optional<Paid> paid(@Nullable ItemStack item) {
        if (item == null || item.getType() != KIT) return Optional.empty();
        PersistentDataContainerView data = item.getPersistentDataContainer();
        String id = data.get(KIND, PersistentDataType.STRING);
        Integer percent = data.get(PERCENT, PersistentDataType.INTEGER);
        if (id == null || percent == null) return Optional.empty();
        return DeviceKind.find(id).map(kind -> new Paid(kind, percent));
    }
    // endregion

    // region Upgradable
    @Override
    public Optional<String> kind(ItemStack item) {
        return device(item).map(DeviceKind::id);
    }

    @Override
    public List<Upgrade> upgrades(ItemStack item) {
        return List.of();
    }

    @Override
    public int level(ItemStack item, Upgrade upgrade) {
        return 0;
    }

    @Override
    public ItemStack with(ItemStack item, Kit kit) {
        return item;
    }

    @Override
    public Component effect(ItemStack item, Upgrade upgrade, int level) {
        return Component.empty();
    }
    // endregion
}
