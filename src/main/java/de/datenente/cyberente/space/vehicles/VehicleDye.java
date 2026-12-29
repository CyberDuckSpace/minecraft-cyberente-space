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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.messages.Messages;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A right click with a dye paints a vehicle, for its owner and whoever drove it last. On the region of the vehicle. */
final class VehicleDye {

    private static final String SUFFIX = "_dye";
    private static final String SOUND = "minecraft:item.dye.use";

    private final Messages messages;

    VehicleDye(Messages messages) {
        this.messages = messages;
    }

    /** Empty if this is no dye. */
    static Optional<String> color(ItemStack item) {
        String name = item.getType().name().toLowerCase(Locale.ROOT);
        return name.endsWith(SUFFIX)
                ? Optional.of(name.substring(0, name.length() - SUFFIX.length()))
                : Optional.empty();
    }

    /**
     * Paints the vehicle with what the player has in the main hand.
     *
     * @return false if the click means something else: no dye, not their vehicle, or it has this colour already
     */
    boolean use(Player player, Vehicle vehicle) {
        ItemStack dye = player.getInventory().getItemInMainHand();
        String color = color(dye).orElse(null);
        if (color == null || vehicle.isRemoved() || !mayPaint(player, vehicle) || color.equals(vehicle.color())) {
            return false;
        }
        if (!CarColors.BLOCKS.containsKey(color)) {
            this.messages.send(player, "vehicle.dye.no-such-color");
            return true;
        }
        vehicle.setColor(color);
        if (player.getGameMode() != GameMode.CREATIVE) dye.subtract();
        player.getWorld().playSound(vehicle.seat().getLocation(), SOUND, 1f, 1f);
        this.messages.send(player, "vehicle.color.painted", this.messages.raw(CarColors.NAME_PREFIX + color));
        return true;
    }

    /** Vehicles from before their owner was saved belong to everybody. */
    private static boolean mayPaint(Player player, Vehicle vehicle) {
        UUID id = player.getUniqueId();
        UUID owner = vehicle.owner();
        return owner == null || owner.equals(id) || id.equals(vehicle.tools().lastDriver());
    }
}
