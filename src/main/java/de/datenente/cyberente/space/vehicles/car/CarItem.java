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
package de.datenente.cyberente.space.vehicles.car;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.VehicleCommand;
import de.datenente.cyberente.space.vehicles.model.CarColors;
import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.CarModels;
import de.datenente.cyberente.utils.CustomShapedRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/** The car as item: one per model and colour, some with their own horn or top speed. Using it on a block places the car ({@link CarFleet#place}). */
public final class CarItem {

    /** Nothing in the game uses this one up (no recipe, trade or dispenser), so no car gets lost by accident. */
    static final Material MATERIAL = Material.FLOW_BANNER_PATTERN;

    /**
     * The look without the resource pack. The pack replaces the item model of the minecart: it shows the car whose name
     * is in the custom model data ({@link CarModel#itemModel}).
     */
    static final NamespacedKey LOOK = NamespacedKey.minecraft("minecart");

    private final Messages messages;
    private final CarTag tag;

    public CarItem(Messages messages, CarTag tag) {
        this.messages = messages;
        this.tag = tag;
    }

    public ItemStack create(CarData car) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(name(car));
            List<Component> lore = new ArrayList<>(this.messages.lines(
                    car.model().isBoat() ? "vehicle.item.hints-menu-boat" : "vehicle.item.hints-menu"));
            if (car.hasOwnHorn()) {
                lore.addFirst(this.messages.text(
                        "vehicle.item.horn", this.messages.raw(car.horn().messageKey())));
            }
            if (car.hasOwnSpeed()) lore.addFirst(this.messages.text("vehicle.item.speed", car.maxKmh()));
            meta.lore(lore.stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
            meta.setMaxStackSize(1);
            look(meta, car);
            this.tag.write(meta.getPersistentDataContainer(), car);
        });
        return item;
    }

    private Component name(CarData car) {
        String model =
                this.messages.raw(VehicleCommand.MODEL_NAME_PREFIX + car.model().id());
        String color = this.messages.raw(CarColors.NAME_PREFIX + car.color());
        return this.messages.text("vehicle.item.name", model, color).decoration(TextDecoration.ITALIC, false);
    }

    /** A name its owner gave it stays. */
    public ItemStack withColor(ItemStack item, String color) {
        CarData before = read(item).orElseThrow();
        CarData painted = before.withColor(color);
        ItemStack other = item.clone();
        other.editMeta(meta -> {
            if (name(before).equals(meta.displayName())) meta.displayName(name(painted));
            look(meta, painted);
            this.tag.writeColor(meta.getPersistentDataContainer(), color);
        });
        return other;
    }

    private static void look(ItemMeta meta, CarData car) {
        meta.setItemModel(LOOK);
        CustomModelDataComponent look = meta.getCustomModelDataComponent();
        look.setStrings(List.of(car.model().itemModel(car.color())));
        meta.setCustomModelDataComponent(look);
    }

    /** A new car of a model, as it is crafted. */
    public ItemStack create(CarModel model) {
        return create(new CarData(model, CarColors.DEFAULT, CarData.USUAL_HORN));
    }

    /** The car behind an item, empty if it is none. */
    public Optional<CarData> read(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL || !this.tag.isCar(item.getPersistentDataContainer())) {
            return Optional.empty();
        }
        return Optional.of(this.tag.read(item.getPersistentDataContainer()));
    }

    /** One ingredient decides about the model. The cars have the same recipes as in the Bedrock add-on. */
    public void registerRecipes(Plugin plugin, CarModels models) {
        for (String id : models.ids()) {
            CarModel model = models.orDefault(id);
            CustomShapedRecipe recipe = model.isBoat() ? boatRecipe() : carRecipe();
            recipe.key("vehicle_" + id)
                    .ingredient('X', model.ingredient())
                    .result(create(model))
                    .register(plugin);
        }
    }

    private static CustomShapedRecipe carRecipe() {
        return CustomShapedRecipe.of()
                .shape("XGX", "IRI", "L L")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('L', Material.LEATHER);
    }

    private static CustomShapedRecipe boatRecipe() {
        return CustomShapedRecipe.of()
                .shape("XGX", "IRI", "LBL")
                .ingredient('G', Material.GLASS)
                .ingredient('I', Material.IRON_INGOT)
                .ingredient('R', Material.REDSTONE_BLOCK)
                .ingredient('L', Material.LEATHER)
                .ingredient('B', Material.OAK_BOAT);
    }
}
