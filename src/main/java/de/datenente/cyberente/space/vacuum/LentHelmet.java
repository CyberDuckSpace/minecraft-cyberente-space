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
package de.datenente.cyberente.space.vacuum;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * The simple helmet that players get who come without a suit. It is only lent: nobody can sell it or make something of it, and
 * it is gone when they leave the planet. Call on the thread of the player.
 */
public final class LentHelmet {

    static final String RUN = Gear.outsideRun("vacuum");

    private final Messages messages;
    private final SuitItems suits;

    public LentHelmet(Messages messages, SuitItems suits) {
        this.messages = messages;
        this.suits = suits;
    }

    /** With it somebody can breathe everywhere. The rest of a suit holds no air. */
    static boolean isHelmet(ItemStack item) {
        return SuitItems.pieceOf(item) == SuitPiece.HELMET;
    }

    private static boolean hasHelmet(Player player) {
        return Arrays.stream(player.getInventory().getContents()).anyMatch(LentHelmet::isHelmet);
    }

    /** Puts one on their head, or into the inventory if they wear something else. Nothing for those who have a helmet. */
    void lend(Player player) {
        if (hasHelmet(player)) return;
        PlayerInventory inventory = player.getInventory();
        ItemStack worn = inventory.getHelmet();
        boolean isBare = worn == null || worn.isEmpty();
        if (!isBare && inventory.firstEmpty() < 0) {
            this.messages.send(player, "vacuum.helmet.no-room");
            return;
        }
        if (isBare) inventory.setHelmet(create());
        else inventory.addItem(create());
        this.messages.send(player, isBare ? "vacuum.helmet.lent" : "vacuum.helmet.given");
    }

    private ItemStack create() {
        ItemStack helmet = Gear.lend(this.suits.create(SuitPiece.HELMET, SuitMaterial.LEATHER), RUN);
        List<Component> lore = new ArrayList<>();
        this.messages
                .lines("vacuum.helmet.lore")
                .forEach(line -> lore.add(line.decoration(TextDecoration.ITALIC, false)));
        helmet.lore(lore);
        return helmet;
    }

    static void takeBack(Player player) {
        GearSweep.sweep(player, RUN::equals);
    }
}
