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
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The spaceships: players buy or craft them. */
record ShipCategory(ShipHangar hangar, Messages messages) implements VehicleCategory {

    @Override
    public String id() {
        return "spaceship";
    }

    @Override
    public String nameKey() {
        return "vehicle.category.spaceship";
    }

    @Override
    public Material icon() {
        return Material.NETHER_STAR;
    }

    @Override
    public boolean isOn() {
        return this.hangar.isEnabled();
    }

    @Override
    public List<String> models() {
        return this.hangar.kinds().stream().map(ShipKind::word).toList();
    }

    @Override
    public List<String> words() {
        return Arrays.stream(ShipKind.values()).map(ShipKind::word).toList();
    }

    private static ShipKind kind(String model) {
        return ShipKind.byWord(model).orElseThrow(() -> new IllegalArgumentException("No spaceship: " + model));
    }

    @Override
    public String name(String model) {
        return this.hangar.name(kind(model));
    }

    @Override
    public long maxSpeedKmh(Player player, String model) {
        return this.hangar.maxSpeedKmh(kind(model));
    }

    @Override
    public int places(String model) {
        return this.hangar.places(kind(model));
    }

    @Override
    public ItemStack item(Player receiver, String model) {
        return this.hangar.create(kind(model));
    }

    @Override
    public void fetch(Player player, String model) {
        this.hangar.refer(player, kind(model));
    }

    @Override
    public void list(Player player) {
        player.sendMessage(new ChatList(this.messages).title(this.messages.text("vehicle.ships.list-title")));
        for (String model : models()) {
            this.messages.send(player, "vehicle.ships.entry", name(model), maxSpeedKmh(player, model), places(model));
        }
    }

    /** Nobody gets one for free, so there is nothing to choose. */
    @Override
    public void choose(Player player, String model) {
        this.hangar.refer(player, kind(model));
    }
}
