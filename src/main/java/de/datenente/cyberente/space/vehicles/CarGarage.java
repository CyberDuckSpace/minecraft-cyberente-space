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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.Nullable;

/** The cars and boats there are at the moment, as items. Call on the player's thread. */
public final class CarGarage {

    /** Slower would hardly move. */
    private static final int MIN_OWN_KMH = 5;

    private final CarModels models;
    private final CarItem item;

    /** Whether there is such a model at the moment: cars and boats have their own switches. */
    private final Predicate<CarModel> allowed;

    public CarGarage(CarModels models, CarItem item, Predicate<CarModel> allowed) {
        this.models = models;
        this.item = item;
        this.allowed = allowed;
    }

    public boolean isEnabled() {
        return !models().isEmpty();
    }

    /** The models there are at the moment, the usual one first. */
    public List<CarModel> models() {
        return this.models.ids().stream()
                .map(this.models::orDefault)
                .filter(this.allowed)
                .toList();
    }

    /** For {@code /give <player> cyberente:vehicle [model] [color] [horn] [km/h]}. */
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
                Optional.ofNullable(words.get("horn")).flatMap(HornKind::parse).orElse(CarData.USUAL_HORN);
        int maxKmh = Integer.parseInt(words.getOrDefault("kmh", String.valueOf(CarData.USUAL_SPEED)));
        return this.item.create(new CarData(model.get(), words.getOrDefault("color", CarColors.DEFAULT), horn, maxKmh));
    }

    /**
     * Paints the car in the hand of the player.
     *
     * @return false if there is none
     */
    boolean paintHeld(Player player, String color) {
        PlayerInventory inventory = player.getInventory();
        Optional<CarData> held = this.item.read(inventory.getItemInMainHand());
        held.ifPresent(car -> inventory.setItemInMainHand(this.item.create(car.withColor(color))));
        return held.isPresent();
    }
}
