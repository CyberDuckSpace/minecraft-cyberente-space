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
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * What a player chose for their cars (model, colour and horn, saved in their PersistentDataContainer) and the item they
 * get with it. A new choice also changes the car they drive and the car item in their hand. Call on the player's
 * thread.
 */
public final class CarGarage {

    private static final int NO_SLOT = -1;

    private final CarServices services;
    private final CarModels models;
    private final CarTag tag;
    private final CarItem item;
    private final CarFleet fleet;
    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Whether there are cars at the moment. */
    private final BooleanSupplier enabled;

    public CarGarage(CarServices services, CarModels models, CarItem item, CarFleet fleet, BooleanSupplier enabled) {
        this.services = services;
        this.models = models;
        this.tag = services.tag();
        this.item = item;
        this.fleet = fleet;
        this.scheduler = services.scheduler();
        this.messages = services.messages();
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    // region Item
    /**
     * Gives the player a car as they chose it. Whoever already carries one gets no second one, theirs becomes the
     * chosen one.
     */
    public void fetch(Player player) {
        if (!isEnabled()) {
            this.messages.send(player, "vehicle.off");
            return;
        }
        CarData chosen = chosenBy(player);
        PlayerInventory inventory = player.getInventory();
        int slot = slotOf(inventory);
        if (slot != NO_SLOT) {
            boolean same = this.item.read(inventory.getItem(slot)).equals(Optional.of(chosen));
            if (!same) inventory.setItem(slot, this.item.create(chosen));
            this.messages.send(player, same ? "vehicle.item.carried" : "vehicle.item.adjusted");
            return;
        }
        if (inventory.firstEmpty() == NO_SLOT) {
            this.messages.send(player, "vehicle.item.inventory-full");
            return;
        }
        inventory.addItem(this.item.create(chosen));
        this.messages.send(player, "vehicle.item.received");
    }

    /** The slot of a car item, the one in the hand first. */
    private int slotOf(PlayerInventory inventory) {
        int held = inventory.getHeldItemSlot();
        if (this.item.read(inventory.getItem(held)).isPresent()) return held;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (this.item.read(inventory.getItem(slot)).isPresent()) return slot;
        }
        return NO_SLOT;
    }

    /** One of this model, with the colour and the horn the player chose. */
    ItemStack create(Player player, CarModel model) {
        return this.item.create(chosenBy(player).withModel(model));
    }

    private void changeHeld(Player player, UnaryOperator<CarData> change) {
        PlayerInventory inventory = player.getInventory();
        this.item
                .read(inventory.getItemInMainHand())
                .ifPresent(held -> inventory.setItemInMainHand(this.item.create(change.apply(held))));
    }
    // endregion

    // region Choices
    public CarModels models() {
        return this.models;
    }

    /** Top speed of a car model in km/h in the player's world, for the model lists. */
    public long maxSpeedKmh(Player player, CarModel model) {
        return this.services
                .settings()
                .maxSpeedKmh(model.id(), this.services.spaceWorld().test(player.getWorld()));
    }

    public CarData chosenBy(Player player) {
        return this.tag.read(player.getPersistentDataContainer());
    }

    /** Stores the model. A car that is already standing keeps its own: the boxes of the models differ too much. */
    public void setModel(Player player, CarModel model) {
        this.tag.writeModel(player.getPersistentDataContainer(), model);
        changeHeld(player, held -> held.withModel(model));
    }

    /** Stores the colour and repaints the car the player drives. */
    public void setColor(Player player, String color) {
        this.tag.writeColor(player.getPersistentDataContainer(), color);
        Car car = this.fleet.drivenBy(player);
        if (car != null) car.setColor(color);
        changeHeld(player, held -> held.withColor(color));
    }

    /** Stores the horn and switches that of the car the player drives. */
    public void setHorn(Player player, HornKind kind) {
        this.tag.writeHorn(player.getPersistentDataContainer(), kind);
        Car car = this.fleet.drivenBy(player);
        if (car != null) car.setHorn(kind);
        changeHeld(player, held -> held.withHorn(kind));
    }

    /** Plays the horn once to the player only (after choosing it). */
    public void previewHorn(Player player, HornKind kind) {
        HornTune tune = this.services.settings().horn(kind);
        for (int tick = 0; tick <= tune.length(); tick++) {
            List<HornTune.Note> notes = tune.notesAt(tick);
            if (notes.isEmpty()) continue;
            boolean first = tick == 0;
            // Delays start at 1 tick (0 throws on Folia)
            this.scheduler.runOnLater(
                    player,
                    () -> this.services.hornSpeaker().playTo(player, player.getLocation(), tune, notes, first),
                    null,
                    tick + 1L);
        }
    }
    // endregion
}
