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

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.datenente.cyberente.commands.brigadier.Nodes;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.vehicles.controls.VehicleAction;
import de.datenente.cyberente.space.vehicles.controls.VehicleTool;
import de.datenente.cyberente.space.vehicles.ship.ShipHangar;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Player;

/** The words of {@code /vehicle} for whoever drives; each one does the same as the tool. */
final class ActionCommands {

    private final Vehicles vehicles;
    private final ShipHangar hangar;
    private final TravelMenu travel;
    private final VehicleWords words;
    private final Messages messages;

    ActionCommands(Vehicles vehicles, ShipHangar hangar, TravelMenu travel, VehicleWords words, Messages messages) {
        this.vehicles = vehicles;
        this.hangar = hangar;
        this.travel = travel;
        this.words = words;
        this.messages = messages;
    }

    /**
     * @param args the word and, for a flight, where to go
     * @return false if this is none of these words
     */
    boolean execute(Player player, List<String> args) {
        String word = args.getFirst();
        boolean flight = word.equals(VehicleAction.FLY.word());
        if (!VehicleAction.words().contains(word) || args.size() > (flight ? 2 : 1)) return false;
        Optional<Vehicle> driven = this.vehicles.drivenBy(player);
        if (driven.isEmpty()) {
            // Passengers reach into the hold as well
            if (word.equals(VehicleAction.HOLD.word())) this.hangar.openHold(player);
            else this.messages.send(player, "vehicle.action.no-vehicle");
            return true;
        }
        VehicleTools tools = driven.get().tools();
        Optional<VehicleTool> tool = tools.find(word);
        if (tool.isEmpty())
            this.messages.send(player, tools.waitsFor(word) ? "ufo.beam.nobody" : "vehicle.action.not-this-one");
        else if (!tools.usable().contains(tool.get())) this.messages.send(player, "ship.command.on-trip");
        else if (args.size() == 2) flyTo(player, args.get(1));
        else tools.useOnce(player, tool.get());
        return true;
    }

    /** On a trip the bare word calls it off, but there is no new destination. */
    private void flyTo(Player player, String destination) {
        this.hangar.flownBy(player).ifPresent(ship -> {
            if (ship.autopilot().isInHand()) this.travel.flyTo(ship, player, destination);
            else this.messages.send(player, "ship.command.on-trip");
        });
    }

    void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (String word : VehicleAction.words()) {
            LiteralArgumentBuilder<CommandSourceStack> node =
                    nodes.literal(word).requires(source -> this.words.offers(source.getSender(), word));
            if (word.equals(VehicleAction.FLY.word())) nodes.choices(node, this.hangar.destinations(), null);
            root.then(node);
        }
    }
}
