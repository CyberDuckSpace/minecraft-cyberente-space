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

import de.datenente.cyberente.utils.Message;
import de.datenente.cyberente.messages.Messages;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Cars, or boats: everybody chooses a model and gets one of it.
 *
 * @param kind which models belong to it
 */
record CarCategory(
        String id, String nameKey, Material icon, CarModel.Kind kind, CarGarage garage, Messages messages)
        implements VehicleCategory {

    @Override
    public boolean isOn() {
        return this.garage.isEnabled();
    }

    @Override
    public List<String> models() {
        return this.garage.models().ids().stream()
                .filter(id -> model(id).kind() == this.kind)
                .toList();
    }

    private CarModel model(String id) {
        return this.garage.models().orDefault(id);
    }

    @Override
    public String name(String model) {
        return this.messages.raw(VehicleCommand.MODEL_NAME_PREFIX + model);
    }

    @Override
    public long maxSpeedKmh(Player player, String model) {
        return this.garage.maxSpeedKmh(player, model(model));
    }

    @Override
    public int places(String model) {
        return model(model).places();
    }

    @Override
    public ItemStack item(Player receiver, String model) {
        return this.garage.create(receiver, model(model));
    }

    @Override
    public void fetch(Player player, String model) {
        if (!player.hasPermission(VehicleCommand.GET_PERMISSION)) {
            this.messages.send(player, "vehicle.item.not-free");
            return;
        }
        this.garage.setModel(player, model(model));
        this.garage.fetch(player);
    }

    /** One line each; a click chooses one (the current one is marked). */
    @Override
    public void list(Player player) {
        String current = this.garage.chosenBy(player).model().id();
        this.messages.send(player, "vehicle.model.list.group", this.messages.raw(this.nameKey));
        for (String model : models()) {
            long kmh = maxSpeedKmh(player, model);
            if (model.equals(current)) {
                this.messages.send(player, "vehicle.model.list.current", name(model), kmh, places(model));
                continue;
            }
            // Model ids are fixed lower-case words (CarModels.ID_PATTERN), so they may go into the click argument
            String template = this.messages.raw("vehicle.model.list.entry").replace(VehicleCommand.MODEL_TOKEN, model);
            player.sendMessage(Message.text(template, name(model), kmh, places(model)));
        }
    }

    @Override
    public void choose(Player player, String model) {
        this.garage.setModel(player, model(model));
        this.messages.send(player, "vehicle.model.chosen", name(model));
    }
}
