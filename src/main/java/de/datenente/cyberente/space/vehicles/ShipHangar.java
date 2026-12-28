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
import de.datenente.cyberente.space.features.Feature;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What {@code /vehicle} can do with spaceships: list and paint them and open their hold. It never hands one out, they
 * come from the workbench or the shop. Call on the player's thread.
 */
public final class ShipHangar {

    private final ShipItems items;
    private final ShipModels models;
    private final Messages messages;
    private final Map<Feature, ShipFleet> fleets;
    private final Predicate<Feature> isOn;

    ShipHangar(
            ShipItems items,
            ShipModels models,
            Messages messages,
            Map<Feature, ShipFleet> fleets,
            Predicate<Feature> isOn) {
        this.items = items;
        this.models = models;
        this.messages = messages;
        this.fleets = fleets;
        this.isOn = isOn;
    }

    /** The kinds that are switched on. */
    List<ShipKind> kinds() {
        return Arrays.stream(ShipKind.values())
                .filter(kind -> this.isOn.test(kind.feature()))
                .toList();
    }

    boolean isEnabled() {
        return !kinds().isEmpty();
    }

    // region Lists
    /** One line for each kind, with a hint where to get it. */
    void list(Player player) {
        if (!isEnabled()) return;
        this.messages.send(player, "vehicle.ships.title");
        for (ShipKind kind : kinds()) {
            this.messages.send(player, "vehicle.ships.entry", name(kind), maxSpeedKmh(kind), places(kind));
        }
    }

    /** The answer to somebody who wants to have one. */
    void refer(Player player, ShipKind kind) {
        this.messages.send(player, "vehicle.ships.not-free", name(kind));
    }

    String name(ShipKind kind) {
        return this.messages.raw(kind.nameKey());
    }

    long maxSpeedKmh(ShipKind kind) {
        return Math.round(ShipFlight.MAX_SPEED * kind.pace() * Car.BLOCKS_PER_TICK_TO_KMH);
    }

    int places(ShipKind kind) {
        return this.models.of(kind).passengers().size() + 1;
    }
    // endregion

    /**
     * Paints the ship the player flies, or the one in their hand.
     *
     * @return false if there is none
     */
    boolean paint(Player player, String color) {
        for (ShipFleet fleet : this.fleets.values()) {
            Ship flown = fleet.drivenBy(player);
            if (flown == null) continue;
            flown.setColor(color);
            return true;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!ShipItems.isShip(held)) return false;
        this.items.paint(held, color);
        player.getInventory().setItemInMainHand(held);
        return true;
    }

    /** Opens the hold of the ship the player sits in. */
    void openHold(Player player) {
        Ship ship = shipOf(player);
        if (ship != null && ship.ability() instanceof CargoHold hold) hold.show(player);
        else this.messages.send(player, "vehicle.cargo.no-freighter");
    }

    private @Nullable Ship shipOf(Player player) {
        Entity seat = player.getVehicle();
        if (seat == null) return null;
        for (ShipFleet fleet : this.fleets.values()) {
            Ship ship = fleet.of(seat);
            if (ship != null) return ship;
        }
        return null;
    }
}
