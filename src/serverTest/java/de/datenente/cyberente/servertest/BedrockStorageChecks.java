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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.BedrockStationChecks.CHEST;
import static de.datenente.cyberente.servertest.BedrockStationChecks.MONEY;
import static de.datenente.cyberente.servertest.BedrockStationChecks.balance;
import static de.datenente.cyberente.servertest.BedrockStationChecks.pay;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/** What Bedrock players keep and trade in a station: their storage, the chest for everybody and the auction house. */
final class BedrockStorageChecks {

    private static final int[] SHARED_CHEST = {9, 18};

    // See SellWindow
    private static final int ONE_LESS = 21;
    private static final int PRICE = 30;
    private static final int OFFER = 32;

    private static final int SOME_TICKS = 300;

    private final SpaceServerTest server;
    private final BedrockStationChecks station;

    BedrockStorageChecks(SpaceServerTest server, BedrockStationChecks station) {
        this.server = server;
        this.station = station;
    }

    // region Storage
    void stores(BedrockPlayer player) throws Exception {
        this.station.tapBlock(player, CHEST);
        BedrockForm pages = player.form("siehst nur du");
        pages.press("Seite 1");
        eventually(() -> this.station.isOpen(player, InventoryType.CHEST), "the page does not open");
        this.station.give(player, ItemStack.of(Material.DIAMOND, 7));
        player.client().act(() -> {
            player.client().shiftClick(player.client().ownSlot(0));
            player.closeWindow();
            return true;
        });
        is(0, this.station.count(player, Material.DIAMOND), "not in the storage");
        Thread.sleep(1000);
        this.station.tapBlock(player, CHEST);
        pages = player.form("1/");
        pages.press("mehr");
        // The X is the way back, not a yes
        player.form("Das kostet einmal").close();
        player.form("siehst nur du").press("mehr");
        BedrockForm sure = player.form("Das kostet einmal");
        is(MONEY, balance(player), "paid without a yes");
        sure.press("Kaufen für");
        player.form("hat jetzt");
        long price = MONEY - balance(player);
        isTrue(price > 0, "for free");
        sure.press("Kaufen für");
        player.noForm();
        // An old form offers the same step once more: it is there already
        pages.press("Seite 1");
        eventually(() -> this.station.isOpen(player, InventoryType.CHEST), "the page does not open");
        player.client().act(() -> {
            is(7, TestPlayer.count(player.client().window(), ItemStack.of(Material.DIAMOND)), "in the storage");
            player.closeWindow();
            return true;
        });
        is(MONEY - price, balance(player), "paid twice");
    }

    void looks(BedrockPlayer player) throws Exception {
        player.client().act(() -> player.player().addAttachment(this.server, "cyberente.storage.history", true));
        this.station.tapBlock(player, SHARED_CHEST);
        player.form("Verlauf").press("Verlauf");
        player.form("noch niemand").press("Zurück");
        player.form("Seite 1").press("Seite 1");
        eventually(() -> this.station.isOpen(player, InventoryType.CHEST), "the page does not open");
        this.station.give(player, ItemStack.of(Material.EMERALD, 5));
        player.client().act(() -> {
            player.client().shiftClick(player.client().ownSlot(0));
            return true;
        });
        eventually(() -> this.station.count(player, Material.EMERALD) == 0, "not in the chest");
        Thread.sleep(1000);
        player.client().act(() -> {
            player.closeWindow();
            return true;
        });
        this.station.tapBlock(player, SHARED_CHEST);
        player.form("Verlauf").press("Verlauf");
        // A click on a line only shows the list again
        player.form("BedChest +5").press("BedChest +5");
        player.form("BedChest +5").close();
        player.form("Seite 1").close();
        player.noForm();
    }
    // endregion

    // region Auction
    void trades(BedrockPlayer player) throws Exception {
        this.station.goTo(player, CHEST);
        this.station.give(player, ItemStack.of(Material.DIAMOND, 3));
        player.client().act(() -> {
            player.player().getInventory().setHeldItemSlot(0);
            return true;
        });
        searches(player);
        player.command("auction");
        player.form("Auktionshaus").press("Verkaufen");
        this.station.sees(player, InventoryType.CHEST);
        tap(player, player.client().act(() -> player.client().ownSlot(0)));
        tap(player, PRICE);
        // Nothing typed
        player.form("Preis für alles").close();
        this.station.sees(player, InventoryType.CHEST);
        is(3, shown(player), "the choice is gone");
        tap(player, PRICE);
        player.form("Preis für alles").type("text", "viel").press("Weiter");
        player.reads("kein Betrag");
        this.station.sees(player, InventoryType.CHEST);
        tap(player, PRICE);
        player.form("Preis für alles").type("text", "100").press("Weiter");
        this.station.sees(player, InventoryType.CHEST);
        tap(player, OFFER);
        BedrockForm sure = player.form("Anbieten");
        sure.close();
        this.station.sees(player, InventoryType.CHEST);
        is(3, shown(player), "the choice is gone");
        player.client().act(() -> {
            player.closeWindow();
            return true;
        });
        is(3, this.station.count(player, Material.DIAMOND), "gone without a yes");
        sure.press("Anbieten");
        player.reads("steht im Auktionshaus");
        is(0, this.station.count(player, Material.DIAMOND), "still in the inventory");
        sure.press("Anbieten");
        this.station.give(player, ItemStack.of(Material.DIAMOND, 3));
        // Of another base, with the same in the hand again
        player.command("auction");
        player.form("Auktionshaus").press("Meine Angebote");
        BedrockForm own = player.form("1 von");
        own.press("noch");
        BedrockForm offer = player.form("Zurücknehmen");
        offer.close();
        player.form("1 von");
        try (BedrockPlayer buyer = BedrockPlayer.joined(this.server, "BedBuys")) {
            pay(buyer, 250);
            buyer.client().teleport(this.station.place(CHEST).add(0.5, 0, -2));
            buyer.command("auction");
            buyer.form("Auktionshaus").press("Alle Angebote");
            buyer.form("Diamond").press("Diamond");
            buyer.form("Kaufen").press("Kaufen");
            BedrockForm buy = buyer.form("Wirklich kaufen");
            buy.close();
            buyer.form("Kaufen").press("Kaufen");
            BedrockForm again = buyer.form("Wirklich kaufen");
            again.press("Kaufen, ins Lager");
            buyer.form("Es gibt nichts");
            is(150, balance(buyer), "money of the buyer");
            buy.press("Kaufen, ins Lager");
            buyer.reads("gibt es nicht mehr");
            is(150, balance(buyer), "paid twice");
        }
        offer.press("Zurücknehmen");
        player.reads("gibt es nicht mehr");
        is(3, this.station.count(player, Material.DIAMOND), "of the seller");
        eventually(() -> balance(player) > MONEY, "the seller is not paid");
    }

    void tradesPackages(BedrockPlayer player) throws Exception {
        this.station.goTo(player, CHEST);
        this.station.give(player, ItemStack.of(Material.DIAMOND, 3), ItemStack.of(Material.EMERALD, 2));
        player.command("auction");
        player.form("Auktionshaus").press("Verkaufen");
        this.station.sees(player, InventoryType.CHEST);
        tap(player, player.client().act(() -> player.client().ownSlot(0)));
        tap(player, ONE_LESS);
        tap(player, player.client().act(() -> player.client().ownSlot(1)));
        is(2, shown(player), "diamonds in the window");
        typePrice(player, "100");
        tap(player, OFFER);
        player.form("Anbieten").press("Anbieten");
        player.reads("steht im Auktionshaus");
        is(1, this.station.count(player, Material.DIAMOND), "diamonds that stay");
        is(0, this.station.count(player, Material.EMERALD), "emeralds that stay");
        try (BedrockPlayer buyer = BedrockPlayer.joined(this.server, "BedPackBuys")) {
            pay(buyer, 250);
            buyer.client().teleport(this.station.place(CHEST).add(0.5, 0, -2));
            buyer.command("auction");
            buyer.form("Auktionshaus").press("Alle Angebote");
            buyer.form("Emerald").press("Diamond");
            buyer.form("Kaufen").press("Kaufen");
            BedrockForm buy = buyer.form("Wirklich kaufen");

            player.command("auction own");
            player.form("1 von").press("noch");
            player.form("Zurücknehmen").press("Ändern");
            this.station.sees(player, InventoryType.CHEST);
            tap(player, ONE_LESS);
            typePrice(player, "120");
            tap(player, OFFER);
            player.form("Was du herausnimmst").press("Angebot ändern");
            player.reads("ist geändert");

            buy.press("Kaufen, ins Lager");
            buyer.reads("gerade geändert");
            is(250, balance(buyer), "paid for what he has not seen");
            buyer.form("120").press("Kaufen");
            buyer.form("Wirklich kaufen").press("Kaufen, ins Lager");
            buyer.form("Es gibt nichts");
            is(130, balance(buyer), "money of the buyer");
        }
        eventually(() -> balance(player) > MONEY, "the seller is not paid");
    }

    private void typePrice(BedrockPlayer player, String price) throws Exception {
        tap(player, PRICE);
        player.form("Preis für alles").type("text", price).press("Weiter");
        this.station.sees(player, InventoryType.CHEST);
    }

    /** There is no button back: an empty field and the X lead there. */
    private void searches(BedrockPlayer player) throws Exception {
        player.command("auction");
        player.form("Auktionshaus").press("Suchen");
        BedrockForm search = player.form("englischen Namen");
        is(1, search.buttons().size(), "buttons next to the field");
        search.close();
        player.form("Auktionshaus").press("Suchen");
        player.form("englischen Namen").type("text", "gibtesnicht").press("Weiter");
        player.form("Es gibt nichts").press("Zurück");
        player.form("englischen Namen").press("Weiter");
        player.form("Auktionshaus");
    }

    private static void tap(BedrockPlayer player, int slot) throws Exception {
        player.forget();
        player.client().act(() -> {
            player.client().click(slot);
            return true;
        });
        // The click is done in the tick after
        Thread.sleep(SOME_TICKS);
    }

    /** How many diamonds the window for selling shows. */
    private static int shown(BedrockPlayer player) throws Exception {
        return player.client().act(() -> TestPlayer.count(player.client().window(), ItemStack.of(Material.DIAMOND)));
    }
    // endregion
}
