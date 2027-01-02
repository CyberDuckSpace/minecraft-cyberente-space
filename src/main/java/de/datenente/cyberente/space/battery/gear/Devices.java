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
import de.datenente.cyberente.space.battery.DeviceKind;
import de.datenente.cyberente.space.combat.gear.CombatItem;
import de.datenente.cyberente.space.gravity.GravityLaser;
import de.datenente.cyberente.space.guns.LaserGun;
import de.datenente.cyberente.space.guns.LaserRifle;
import de.datenente.cyberente.space.guns.LaserSmg;
import de.datenente.cyberente.space.mining.MiningDrill;
import de.datenente.cyberente.space.mining.MiningLaser;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/** Which items are devices with a battery. */
public final class Devices {

    private final Map<DeviceKind, Predicate<ItemStack>> kinds = new EnumMap<>(DeviceKind.class);

    public Devices(Messages messages) {
        this.kinds.put(DeviceKind.LASER_GUN, new LaserGun(messages)::is);
        this.kinds.put(DeviceKind.LASER_SMG, new LaserSmg(messages)::is);
        this.kinds.put(DeviceKind.LASER_RIFLE, new LaserRifle(messages)::is);
        this.kinds.put(DeviceKind.MINING_DRILL, new MiningDrill(messages)::is);
        this.kinds.put(DeviceKind.MINING_LASER, new MiningLaser(messages)::is);
        this.kinds.put(DeviceKind.GRAVITY_LASER, new GravityLaser(messages)::is);
        this.kinds.put(DeviceKind.ENERGY_BLADE, CombatItem.BLADE::is);
        this.kinds.put(
                DeviceKind.JETPACK,
                item -> SuitItems.isSuit(item) && SuitItems.modulesOf(item).level(SuitModule.JETPACK) > 0);
    }

    /** One a player has with them. The item is the real one, not a copy. */
    public record Carried(ItemStack item, DeviceKind kind) {}

    /** Everything that is their own, also what they wear. On the player's thread. */
    public List<Carried> carriedBy(Player player) {
        PlayerInventory inventory = player.getInventory();
        return IntStream.range(0, inventory.getSize())
                .mapToObj(inventory::getItem)
                .filter(item -> !Gear.isGear(item))
                .flatMap(item -> of(item).map(kind -> new Carried(item, kind)).stream())
                .toList();
    }

    /** Empty for all other items. */
    public Optional<DeviceKind> of(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return Optional.empty();
        return this.kinds.entrySet().stream()
                .filter(kind -> kind.getValue().test(item))
                .map(Map.Entry::getKey)
                .findFirst();
    }
}
