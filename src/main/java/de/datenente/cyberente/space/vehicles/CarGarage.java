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

import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.Nullable;

/**
 * What a player chose for their cars (model, colour and horn, saved in their PersistentDataContainer) and the item they
 * get with it. A new choice also changes the car they drive and the car item in their hand. Call on the player's
 * thread.
 */
public final class CarGarage {

    private static final int NO_SLOT = -1;

    /** Slower would hardly move. */
    private static final int MIN_OWN_KMH = 5;

    private final CarServices services;
    private final CarModels models;
    private final CarTag tag;
    private final CarItem item;
    private final CarFleet fleet;
    private final TaskScheduler scheduler;
    private final Messages messages;

    /** Whether there is such a model at the moment: cars and boats have their own switches. */
    private final Predicate<CarModel> allowed;

    public CarGarage(
            CarServices services, CarModels models, CarItem item, CarFleet fleet, Predicate<CarModel> allowed) {
        this.services = services;
        this.models = models;
        this.tag = services.tag();
        this.item = item;
        this.fleet = fleet;
        this.scheduler = services.scheduler();
        this.messages = services.messages();
        this.allowed = allowed;
    }

    public boolean isEnabled() {
        return !models().isEmpty();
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
            CarData carried = this.item.read(inventory.getItem(slot)).orElse(chosen);
            CarData wanted = chosen.withMaxKmh(carried.maxKmh());
            boolean same = carried.equals(wanted);
            if (!same) inventory.setItem(slot, this.item.create(wanted));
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

    private void changeHeld(Player player, UnaryOperator<CarData> change) {
        PlayerInventory inventory = player.getInventory();
        this.item
                .read(inventory.getItemInMainHand())
                .ifPresent(held -> inventory.setItemInMainHand(this.item.create(change.apply(held))));
    }
    // endregion

    // region Choices
    /** The models there are at the moment, the usual one first. */
    public List<CarModel> models() {
        return this.models.ids().stream()
                .map(this.models::orDefault)
                .filter(this.allowed)
                .toList();
    }

    /** All models, also those that are off: for the command tree. */
    List<String> allModelIds() {
        return this.models.ids();
    }

    /** For {@code /item cyberente:vehicle [model] [color] [horn] [km/h]}. */
    public void addTo(ExtraItems items) {
        items.addVariants(
                "vehicle",
                this::isEnabled,
                List.of(
                        ExtraItems.Choice.listed("model", this.models.ids()),
                        ExtraItems.Choice.listed("color", CarColors.NAMES),
                        ExtraItems.Choice.of("horn", HornKind.inputs()),
                        ExtraItems.Choice.number("kmh", MIN_OWN_KMH, (int) VehicleConfig.MAX_SPEED_KMH)),
                this::itemOf);
    }

    /** Null if there is no such model at the moment. */
    private @Nullable ItemStack itemOf(Map<String, String> words) {
        String modelId = words.get("model");
        Optional<CarModel> model = models().stream()
                .filter(each -> modelId == null || each.id().equals(modelId))
                .findFirst();
        if (model.isEmpty()) return null;
        HornKind horn =
                Optional.ofNullable(words.get("horn")).flatMap(HornKind::parse).orElse(HornKind.CLASSIC);
        int maxKmh = Integer.parseInt(words.getOrDefault("kmh", String.valueOf(CarData.USUAL_SPEED)));
        return this.item.create(new CarData(model.get(), words.getOrDefault("color", CarColors.DEFAULT), horn, maxKmh));
    }

    /** Top speed of a car model in km/h in the player's world, for the model lists. */
    public long maxSpeedKmh(Player player, CarModel model) {
        return this.services
                .settings()
                .maxSpeedKmh(model.id(), this.services.spaceWorld().test(player.getWorld()));
    }

    /** If the chosen model is off, the first one there is. */
    public CarData chosenBy(Player player) {
        CarData chosen = this.tag.read(player.getPersistentDataContainer());
        List<CarModel> models = models();
        return models.isEmpty() || models.contains(chosen.model()) ? chosen : chosen.withModel(models.getFirst());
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
