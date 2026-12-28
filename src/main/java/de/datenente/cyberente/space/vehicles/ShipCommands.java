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
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Player;

/** The words of {@code /vehicle} for the pilot of a spaceship; each one does the same as the tool. */
final class ShipCommands {

    private final ShipHangar hangar;
    private final ShipWords words;
    private final Messages messages;

    ShipCommands(ShipHangar hangar, ShipWords words, Messages messages) {
        this.hangar = hangar;
        this.words = words;
        this.messages = messages;
    }

    /**
     * Plain {@code /vehicle}.
     *
     * @return false if the player flies no spaceship
     */
    boolean openMenu(Player player) {
        Optional<Ship> ship = this.hangar.flownBy(player);
        ship.ifPresent(flown -> flown.fleet().showTools(flown, player));
        return ship.isPresent();
    }

    /**
     * @param args the word and, for a flight, where to go
     * @return false if this is none of these words
     */
    boolean execute(Player player, List<String> args) {
        String word = args.getFirst();
        boolean flight = word.equals(ShipAction.FLY.word());
        if (!ShipAction.words().contains(word) || args.size() > (flight ? 2 : 1)) return false;
        Optional<Ship> flown = this.hangar.flownBy(player);
        if (flown.isEmpty()) {
            // Passengers reach into the hold as well
            if (word.equals(ShipAction.HOLD.word())) this.hangar.openHold(player);
            else this.messages.send(player, "ship.command.no-ship");
            return true;
        }
        Ship ship = flown.get();
        Optional<ShipTool> tool = ship.tools().find(word);
        if (tool.isEmpty()) this.messages.send(player, "ship.command.not-this-ship");
        else if (!canUse(ship, tool.get(), args)) this.messages.send(player, "ship.command.on-trip");
        else if (args.size() == 2) ship.fleet().flyTo(ship, player, args.get(1));
        else ship.tools().useOnce(player, tool.get());
        return true;
    }

    /** On a trip the bare word calls it off, but there is no new destination. */
    private static boolean canUse(Ship ship, ShipTool tool, List<String> args) {
        return ship.tools().usable().contains(tool)
                && (args.size() == 1 || ship.autopilot().isInHand());
    }

    void arguments(LiteralArgumentBuilder<CommandSourceStack> root, Nodes nodes) {
        for (String word : ShipAction.words()) {
            LiteralArgumentBuilder<CommandSourceStack> node =
                    nodes.literal(word).requires(source -> this.words.offers(source.getSender(), word));
            if (word.equals(ShipAction.FLY.word())) nodes.choices(node, this.hangar.destinations(), null);
            root.then(node);
        }
    }
}
