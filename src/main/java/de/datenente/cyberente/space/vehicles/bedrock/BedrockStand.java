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
package de.datenente.cyberente.space.vehicles.bedrock;

import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Stand-in for Bedrock players, who see no displays: an invisible armor stand that wears a model of the resource pack. */
public final class BedrockStand {

    private BedrockStand() {}

    /** Everybody sees it at first. On the region of the place. */
    public static ArmorStand spawn(World world, Location location, ItemStack bedrockModel) {
        return spawn(world, location, bedrockModel, stand -> {});
    }

    /** @param before anybody gets to know of it */
    public static ArmorStand spawn(
            World world, Location location, ItemStack bedrockModel, Consumer<ArmorStand> before) {
        return world.spawn(location, ArmorStand.class, stand -> {
            // Bedrock still draws the equipment of invisible armor stands
            stand.setInvisible(true);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setGravity(false);
            stand.setPersistent(false);
            stand.setBasePlate(false);
            // No hitbox: Bedrock players (driver included) would otherwise click the stand instead of
            // the blocks in front of the car. Geyser seats a marker 0.3375 blocks above the ground,
            // the resource pack moves the model down by that much (BEDROCK_Y_OFFSET)
            stand.setMarker(true);
            // Nothing to do on its own. And while it ticks, the game takes it off its seat under water: the model of a
            // boat would stay behind
            stand.setCanTick(false);
            stand.setRotation(location.getYaw(), 0f);
            stand.getEquipment().setItem(EquipmentSlot.HEAD, bedrockModel);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (stand.canUseEquipmentSlot(slot)) {
                    stand.addEquipmentLock(slot, ArmorStand.LockType.ADDING_OR_CHANGING);
                    stand.addEquipmentLock(slot, ArmorStand.LockType.REMOVING_OR_CHANGING);
                }
            }
            before.accept(stand);
        });
    }
}
