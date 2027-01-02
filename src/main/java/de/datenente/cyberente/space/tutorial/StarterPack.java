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
package de.datenente.cyberente.space.tutorial;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.modes.SpaceMode;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.space.suit.SuitMaterial;
import de.datenente.cyberente.space.suit.SuitPiece;
import de.datenente.cyberente.space.waiting.WaitingItems;
import de.datenente.cyberente.space.waiting.WaitingRoom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * What everybody gets once who has been at all stops of the tutorial: a simple space suit, food and money. That he has it is saved on the player in the same
 * moment as the items, and what has no room waits for him, so it is never lost and never there twice. The money has a key of its own.
 * On the thread of the player.
 */
final class StarterPack {

    static final int BREADS = 16;
    static final int COINS = 100;

    private static final NamespacedKey GIVEN = SpaceKeys.of("tutorial_pack");

    /** There as long as the money is not booked. */
    private static final NamespacedKey COINS_DUE = SpaceKeys.of("tutorial_coins_due");

    private final Logger logger;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final SpaceMode mode;
    private final WaitingRoom waiting;
    private final SuitItems suits;
    private final BooleanSupplier hasSuits;

    /** @param hasSuits whether there are space suits at the moment */
    StarterPack(
            Logger logger,
            TaskScheduler scheduler,
            Messages messages,
            SpaceMode mode,
            SuitItems suits,
            BooleanSupplier hasSuits) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.messages = messages;
        this.mode = mode;
        this.waiting = new WaitingRoom(scheduler);
        this.suits = suits;
        this.hasSuits = hasSuits;
    }

    boolean wasGiven(Player player) {
        return player.getPersistentDataContainer().has(GIVEN);
    }

    /** @return whether he gets it now; false if he has had it, or carries the things of a minigame */
    boolean give(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (wasGiven(player) || !this.mode.hasTrade(player)) return false;
        boolean hasMoney = this.mode.money().isPresent();
        data.set(GIVEN, PersistentDataType.BOOLEAN, true);
        if (hasMoney) data.set(COINS_DUE, PersistentDataType.BOOLEAN, true);
        WaitingItems items = this.waiting.of(player);
        items.keep(items.group(), content());
        int left = items.handBack();
        WaitingItems.save(player);
        this.messages.send(player, this.hasSuits.getAsBoolean() ? "tutorial.pack.suit" : "tutorial.pack.food", BREADS);
        if (left > 0) this.messages.send(player, "tutorial.pack.no-room");
        payCoins(player);
        return true;
    }

    private List<ItemStack> content() {
        List<ItemStack> content = new ArrayList<>();
        if (this.hasSuits.getAsBoolean()) {
            for (SuitPiece piece : SuitPiece.values()) content.add(this.suits.create(piece, SuitMaterial.LEATHER));
        }
        content.add(ItemStack.of(Material.BREAD, BREADS));
        return content;
    }

    /** What he had no room for, and the money if the database was gone. */
    void catchUp(Player player) {
        this.waiting.of(player).handBack();
        payCoins(player);
    }

    private void payCoins(Player player) {
        MoneyService money = this.mode.money().orElse(null);
        if (money == null || !player.getPersistentDataContainer().has(COINS_DUE)) return;
        UUID id = player.getUniqueId();
        money.deposit(id, COINS, "space tutorial", "space:tutorial:" + id).whenComplete((booking, error) -> {
            if (error != null) {
                this.logger.log(
                        Level.WARNING,
                        "The coins of the tutorial for " + player.getName() + " come with the next join",
                        error);
                return;
            }
            Runnable paid = () -> {
                player.getPersistentDataContainer().remove(COINS_DUE);
                this.messages.send(player, "tutorial.pack.coins", money.text(COINS));
            };
            this.scheduler.runOn(player, paid, null);
        });
    }
}
