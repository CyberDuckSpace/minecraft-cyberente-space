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
package de.datenente.cyberente.space.suit.effects;

import de.datenente.cyberente.space.suit.modules.SuitModule;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** Pulls items on the ground to the player, unless they sneak or somebody else is nearer. */
final class Magnet {

    private static final List<Double> RADIUS = List.of(4.0, 7.0, 10.0);

    /** Also in weak armor. */
    private static final double MIN_RADIUS = 2;

    /** Blocks per tick. */
    private static final double SPEED = 0.45;

    /** Over steps on the way. */
    private static final Vector LIFT = new Vector(0, 0.12, 0);

    private static final int MAX_ITEMS = 40;

    void tick(Player player, Worn worn) {
        int level = worn.level(SuitModule.MAGNET);
        if (level == 0 || player.isSneaking() || player.isInsideVehicle() || player.isDead()) return;
        if (player.getGameMode() == GameMode.SPECTATOR || !player.getCanPickupItems()) return;
        double radius = Math.max(MIN_RADIUS, worn.scaled(SuitModule.MAGNET, RADIUS.get(level - 1)));
        Location target = player.getLocation().add(0, 0.5, 0);
        player.getNearbyEntities(radius, radius, radius).stream()
                .filter(Item.class::isInstance)
                .map(Item.class::cast)
                .filter(item -> isFree(player, item, radius))
                .limit(MAX_ITEMS)
                .forEach(item -> pull(item, target));
    }

    private static void pull(Item item, Location target) {
        Vector way = target.toVector().subtract(item.getLocation().toVector());
        if (way.lengthSquared() < 1) return;
        item.setVelocity(way.normalize().multiply(SPEED).add(LIFT));
    }

    private static boolean isFree(Player player, Item item, double radius) {
        // Not those of other plugins or of somebody else, and nothing that was thrown away on purpose
        if (!Bukkit.isOwnedByCurrentRegion(item) || item.getPickupDelay() > 0 || !item.canPlayerPickup()) return false;
        if (!item.isVisibleByDefault() || item.getThrower() != null) return false;
        if (item.getOwner() != null && !item.getOwner().equals(player.getUniqueId())) return false;
        return hasRoom(player, item.getItemStack()) && !isNearerToOthers(player, item, radius);
    }

    private static boolean hasRoom(Player player, ItemStack item) {
        if (player.getInventory().firstEmpty() >= 0) return true;
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot != null && slot.isSimilar(item) && slot.getAmount() < slot.getMaxStackSize()) return true;
        }
        return false;
    }

    private static boolean isNearerToOthers(Player player, Item item, double radius) {
        double distance = player.getLocation().distanceSquared(item.getLocation());
        return item.getLocation().getNearbyPlayers(radius).stream()
                .filter(other -> !other.equals(player) && other.getGameMode() != GameMode.SPECTATOR)
                .anyMatch(other -> other.getLocation().distanceSquared(item.getLocation()) < distance);
    }
}
