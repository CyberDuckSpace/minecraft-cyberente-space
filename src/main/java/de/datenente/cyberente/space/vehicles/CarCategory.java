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

import de.datenente.cyberente.messages.ChatList;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.utils.Message;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * Cars, or boats: everybody chooses a model.
 *
 * @param kind which models belong to it
 */
record CarCategory(String id, String nameKey, CarModel.Kind kind, CarGarage garage, Messages messages)
        implements VehicleCategory {

    @Override
    public boolean isOn() {
        return !models().isEmpty();
    }

    @Override
    public List<String> models() {
        return ids(this.garage.models());
    }

    @Override
    public List<String> words() {
        return ids(this.garage.allModels());
    }

    private List<String> ids(List<CarModel> models) {
        return models.stream()
                .filter(model -> model.kind() == this.kind)
                .map(CarModel::id)
                .toList();
    }

    /** One line each; a click chooses one (the current one is marked). */
    @Override
    public void list(Player player) {
        CarModel current = this.garage.chosenBy(player).model();
        ChatList look = new ChatList(this.messages);
        player.sendMessage(look.title(this.messages.text(this.nameKey)));
        for (CarModel model : this.garage.models()) {
            if (model.kind() != this.kind) continue;
            String name = name(model);
            long kmh = this.garage.maxSpeedKmh(player, model);
            if (model.equals(current)) {
                this.messages.send(player, "vehicle.model.list.current", name, kmh, model.places());
                continue;
            }
            // Model ids are fixed lower-case words (CarModels.ID_PATTERN), so they may go into the click argument
            String template =
                    this.messages.raw("vehicle.model.list.choice").replace(VehicleCommand.MODEL_TOKEN, model.id());
            player.sendMessage(look.row(Message.text(template, name, kmh, model.places())));
        }
    }

    @Override
    public void choose(Player player, String id) {
        this.garage.models().stream()
                .filter(model -> model.id().equals(id))
                .findFirst()
                .ifPresent(model -> {
                    this.garage.setModel(player, model);
                    this.messages.send(player, "vehicle.model.selected", name(model));
                });
    }

    private String name(CarModel model) {
        return this.messages.raw(VehicleCommand.MODEL_NAME_PREFIX + model.id());
    }
}
