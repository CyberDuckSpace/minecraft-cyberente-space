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

import de.datenente.cyberente.space.vehicles.model.CarModel;
import de.datenente.cyberente.space.vehicles.model.TurretPose;
import de.datenente.cyberente.utils.CustomItem;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

/** The turret of an armoured car for Java players with the resource pack: one item display for each {@link CarModel.TurretPart}. */
final class PackTurret {

    /**
     * Tells the item model of the car that the turret is drawn here, so it leaves out its own. Older packs ignore the
     * number and keep a turret that does not turn.
     */
    static final float TURRET_APART = 1f;

    /**
     * Nothing to see for a client without these models: the pack replaces the item model of air and shows the part whose
     * name is in the custom model data.
     */
    private static final NamespacedKey LOOK = NamespacedKey.minecraft("air");

    private final CarModel model;
    private final double heightOffset;
    private final ItemDisplay base;
    private final ItemDisplay gun;

    /** @param heightOffset height of the display origin above the ground */
    PackTurret(Location location, CarModel model, String color, double heightOffset) {
        this.model = model;
        this.heightOffset = heightOffset;
        this.base = spawn(location, CarModel.TurretPart.BASE, color);
        this.gun = spawn(location, CarModel.TurretPart.GUN, color);
    }

    private ItemDisplay spawn(Location location, CarModel.TurretPart part, String color) {
        return location.getWorld().spawn(location, ItemDisplay.class, display -> {
            display.setItemStack(item(part, color));
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(
                    this.model.packTurretTransformation(part, this.heightOffset, 0f, TurretPose.REST));
            display.setInterpolationDuration(CarModel.TURN_INTERPOLATION_TICKS);
            display.setPersistent(false);
            display.setRotation(location.getYaw(), 0f);
            display.setVisibleByDefault(false);
        });
    }

    private ItemStack item(CarModel.TurretPart part, String color) {
        CustomItem item = CustomItem.of(Material.PAPER).itemModel(LOOK);
        CustomModelDataComponent look = item.getItemMeta().getCustomModelDataComponent();
        look.setStrings(List.of(this.model.turretModel(part, color)));
        item.getItemMeta().setCustomModelDataComponent(look);
        return item.asItemStack();
    }

    List<ItemDisplay> displays() {
        return List.of(this.base, this.gun);
    }

    /** @param turn see {@link CarModel#transformation} */
    void move(float turn, TurretPose pose) {
        move(this.base, CarModel.TurretPart.BASE, turn, pose);
        move(this.gun, CarModel.TurretPart.GUN, turn, pose);
    }

    private void move(ItemDisplay display, CarModel.TurretPart part, float turn, TurretPose pose) {
        if (!display.isValid()) return;
        display.setInterpolationDelay(0);
        display.setTransformation(this.model.packTurretTransformation(part, this.heightOffset, turn, pose));
    }

    void setColor(String color) {
        if (this.base.isValid()) this.base.setItemStack(item(CarModel.TurretPart.BASE, color));
    }
}
