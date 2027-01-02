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

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;
import static de.datenente.cyberente.servertest.TradeWorld.is;

import de.datenente.cyberente.space.features.Feature;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The window for sellers and the way back from the search, with a player on Java. On Bedrock: {@link BedrockStorageChecks}. */
final class AuctionWindowChecks {

    private static final ItemStack DIAMOND = ItemStack.of(Material.DIAMOND);
    private static final ItemStack EMERALD = ItemStack.of(Material.EMERALD);
    private static final int DIAMONDS = 3;
    private static final int EMERALDS = 5;
    private static final int DIAMOND_SLOT = 0;
    private static final int EMERALD_SLOT = 20;

    private static final long MONEY = 1000;

    // See SellWindow
    private static final int SIZE = 36;
    private static final int PLACE = 9;
    private static final int TEN_LESS = 20;
    private static final int ONE_LESS = 21;
    private static final int ALL = 22;
    private static final int ONE_MORE = 23;
    private static final int REMOVE = 26;
    private static final int BACK = 27;
    private static final int PRICE = 30;
    private static final int OFFER = 32;

    private static final int SOME_TICKS = 300;

    private final SpaceServerTest server;
    private final BedrockStationChecks station;

    /** @param moon a world with a station */
    AuctionWindowChecks(SpaceServerTest server, String moon) {
        this.server = server;
        this.station = new BedrockStationChecks(server, moon);
    }

    private interface Scene {
        void play(BedrockPlayer seller) throws Exception;
    }

    void run() {
        if (!ServerTestPlugin.DATABASE) return;
        check("an item for the auction is chosen with a click and never taken", this::chooses);
        check("an item that has changed meanwhile is not offered", this::changes);
        check("an item is offered from the window and taken back", this::sells);
        check("a package with parts of two stacks is offered and changed", this::sellsPackages);
        check("the search of the auction has a way back", this::searches);
    }

    private void check(String name, Scene scene) {
        this.server.check(name, () -> {
            this.server.space("enable " + Feature.STORAGE.word());
            this.server.space("enable " + Feature.AUCTION.word());
            try (TestPlayer client = TestPlayer.joined(this.server, "AuctionSeller")) {
                BedrockStationChecks.pay(client, MONEY);
                BedrockPlayer seller = BedrockPlayer.onJava(client);
                this.station.goTo(seller, BedrockStationChecks.CHEST);
                client.act(() -> {
                    client.player().setGameMode(GameMode.SURVIVAL);
                    client.player().getInventory().clear();
                    client.player().getInventory().setItem(DIAMOND_SLOT, DIAMOND.asQuantity(DIAMONDS));
                    client.player().getInventory().setItem(EMERALD_SLOT, EMERALD.asQuantity(EMERALDS));
                    return true;
                });
                scene.play(seller);
            } finally {
                this.server.space("disable " + Feature.AUCTION.word());
                this.server.space("disable " + Feature.STORAGE.word());
            }
        });
    }

    // region Help
    private static BedrockForm dialog(BedrockPlayer seller, String text) throws Exception {
        BedrockForm[] last = new BedrockForm[1];
        eventually(
                () -> {
                    last[0] = seller.newest();
                    return last[0] != null && last[0].all("\n").contains(text);
                },
                "no dialog with \"" + text + "\"; chat: " + seller.chat());
        return last[0];
    }

    private static void openWindow(BedrockPlayer seller) throws Exception {
        seller.command("auction");
        dialog(seller, "Auktionshaus").press("Verkaufen");
        seesWindow(seller);
    }

    private static void seesWindow(BedrockPlayer seller) throws Exception {
        eventually(() -> seller.client().act(() -> seller.client().window().getSize() == SIZE), "no window");
    }

    /** @param kind see {@link TestPlayer#click(int, String)} */
    private static void click(BedrockPlayer seller, int slot, String kind) throws Exception {
        seller.forget();
        seller.client().act(() -> {
            seller.client().click(slot, kind);
            return true;
        });
        // The click is done in the tick after
        Thread.sleep(SOME_TICKS);
    }

    private static void click(BedrockPlayer seller, int slot) throws Exception {
        click(seller, slot, "PICKUP");
    }

    private static void choose(BedrockPlayer seller, int slot, String kind) throws Exception {
        click(seller, seller.client().act(() -> seller.client().ownSlot(slot)), kind);
    }

    private static void typePrice(BedrockPlayer seller, String price) throws Exception {
        click(seller, PRICE);
        dialog(seller, "Preis für alles").type("text", price).press("Weiter");
        seesWindow(seller);
    }

    private static void put(BedrockPlayer seller, int slot, @Nullable ItemStack item) throws Exception {
        seller.client().act(() -> {
            seller.player().getInventory().setItem(slot, item);
            return true;
        });
    }

    /** Exactly these, in this order. */
    private static void isChosen(BedrockPlayer seller, ItemStack... expected) throws Exception {
        for (int i = 0; i < expected.length; i++) {
            ItemStack shown = place(seller, i);
            isTrue(expected[i].equals(shown), shown + " is chosen instead of " + expected[i]);
        }
        ItemStack next = place(seller, expected.length);
        isTrue(next != null && next.getType() == Material.ITEM_FRAME, next + " is chosen, too");
    }

    private static @Nullable ItemStack place(BedrockPlayer seller, int place) throws Exception {
        return seller.client().act(() -> seller.client().window().getItem(PLACE + place));
    }

    private static void isNothingChosen(BedrockPlayer seller) throws Exception {
        isChosen(seller);
    }

    /** What he has of it, wherever it is. */
    private static void has(BedrockPlayer seller, ItemStack item, int amount) throws Exception {
        is(amount, seller.client().act(() -> seller.client().count(item)), item.getType() + " of the seller");
    }

    /** Where they were, and nothing at the mouse or on the ground. */
    private static void hasEverything(BedrockPlayer seller) throws Exception {
        seller.client().act(() -> {
            is(DIAMONDS, seller.client().count(DIAMOND), "diamonds");
            is(EMERALDS, seller.client().count(EMERALD), "emeralds");
            is(
                    DIAMONDS + EMERALDS,
                    List.of(DIAMOND_SLOT, EMERALD_SLOT).stream()
                            .map(seller.player().getInventory()::getItem)
                            .mapToInt(item -> item == null ? 0 : item.getAmount())
                            .sum(),
                    "in their slots");
            isTrue(seller.player().getItemOnCursor().isEmpty(), "something is at the mouse");
            isTrue(
                    seller.player().getNearbyEntities(4, 4, 4).stream().noneMatch(Item.class::isInstance),
                    "something is on the ground");
            return true;
        });
    }
    // endregion

    private void chooses(BedrockPlayer seller) throws Exception {
        openWindow(seller);
        isNothingChosen(seller);
        choose(seller, DIAMOND_SLOT, "PICKUP");
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS));
        choose(seller, EMERALD_SLOT, "QUICK_MOVE");
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS), EMERALD.asQuantity(EMERALDS));
        hasEverything(seller);
        click(seller, PLACE);
        click(seller, REMOVE);
        isChosen(seller, EMERALD.asQuantity(EMERALDS));
        click(seller, TEN_LESS);
        isChosen(seller, EMERALD);
        click(seller, ONE_MORE);
        isChosen(seller, EMERALD.asQuantity(2));
        // The same slot again only selects it
        choose(seller, EMERALD_SLOT, "PICKUP");
        isChosen(seller, EMERALD.asQuantity(2));
        click(seller, ALL);
        hasEverything(seller);
        // What the window shows is only a copy; SWAP is the key for the first slot of the hotbar
        for (String kind : List.of("PICKUP", "QUICK_MOVE", "SWAP", "THROW", "PICKUP_ALL")) {
            click(seller, PLACE, kind);
            click(seller, OFFER - 1, kind);
            hasEverything(seller);
            isChosen(seller, EMERALD.asQuantity(EMERALDS));
        }
        choose(seller, DIAMOND_SLOT, "THROW");
        hasEverything(seller);
        seller.client().act(() -> {
            seller.closeWindow();
            return true;
        });
        hasEverything(seller);
        openWindow(seller);
        click(seller, BACK);
        dialog(seller, "Meine Angebote");
        hasEverything(seller);
    }

    private void changes(BedrockPlayer seller) throws Exception {
        openWindow(seller);
        choose(seller, DIAMOND_SLOT, "PICKUP");
        typePrice(seller, "100");
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS));
        put(seller, DIAMOND_SLOT, DIAMOND.asQuantity(DIAMONDS - 1));
        click(seller, OFFER);
        seller.reads("nicht mehr da");
        isNothingChosen(seller);
        // The price is still there, and now it changes after the last question
        choose(seller, DIAMOND_SLOT, "PICKUP");
        click(seller, OFFER);
        BedrockForm sure = dialog(seller, "Anbieten");
        put(seller, DIAMOND_SLOT, DIAMOND.asQuantity(DIAMONDS));
        sure.press("Anbieten");
        seller.reads("nicht mehr da");
        hasEverything(seller);
    }

    private void sells(BedrockPlayer seller) throws Exception {
        openWindow(seller);
        choose(seller, EMERALD_SLOT, "PICKUP");
        click(seller, PRICE);
        dialog(seller, "Preis für alles").press("Zurück");
        seesWindow(seller);
        isChosen(seller, EMERALD.asQuantity(EMERALDS));
        typePrice(seller, "0");
        seller.reads("kein Betrag");
        typePrice(seller, "100");
        click(seller, OFFER);
        dialog(seller, "Anbieten").press("Zurück");
        seesWindow(seller);
        isChosen(seller, EMERALD.asQuantity(EMERALDS));
        hasEverything(seller);
        click(seller, OFFER);
        dialog(seller, "Anbieten").press("Anbieten");
        seller.reads("steht im Auktionshaus");
        seller.client().act(() -> {
            is(0, seller.client().count(EMERALD), "emeralds after the offer");
            is(DIAMONDS, seller.client().count(DIAMOND), "diamonds");
            return true;
        });
        seller.command("auction own");
        dialog(seller, "1 von").press("noch");
        dialog(seller, "Zurücknehmen").press("Zurücknehmen");
        seller.reads("zurückgenommen");
    }

    private void sellsPackages(BedrockPlayer seller) throws Exception {
        openWindow(seller);
        choose(seller, DIAMOND_SLOT, "PICKUP");
        click(seller, ONE_LESS);
        choose(seller, EMERALD_SLOT, "PICKUP");
        click(seller, ONE_LESS);
        click(seller, ONE_LESS);
        typePrice(seller, "200");
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS - 1), EMERALD.asQuantity(EMERALDS - 2));
        click(seller, OFFER);
        dialog(seller, "Anbieten").press("Anbieten");
        seller.reads("steht im Auktionshaus");
        // The rest stays where it was
        has(seller, DIAMOND, 1);
        has(seller, EMERALD, 2);
        seller.client().act(() -> {
            is(DIAMOND, seller.player().getInventory().getItem(DIAMOND_SLOT));
            is(EMERALD.asQuantity(2), seller.player().getInventory().getItem(EMERALD_SLOT));
            return true;
        });

        // A button works once, so there is one question for each press
        BedrockForm outdated = askChange(seller);
        BedrockForm sure = askChange(seller);
        BedrockForm again = askChange(seller);
        // Something else is there now: nothing at all happens
        put(seller, EMERALD_SLOT, EMERALD);
        sure.press("Angebot ändern");
        seller.reads("nicht mehr da");
        has(seller, EMERALD, 1);
        put(seller, EMERALD_SLOT, EMERALD.asQuantity(2));
        seller.forget();
        again.press("Angebot ändern");
        seller.reads("ist geändert");
        has(seller, DIAMOND, 1);
        has(seller, EMERALD, 0);
        // He has not seen what it is now
        put(seller, EMERALD_SLOT, EMERALD.asQuantity(2));
        seller.forget();
        outdated.press("Angebot ändern");
        seller.reads("Nicht geändert");
        has(seller, EMERALD, 0);

        openChange(seller);
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS - 2), EMERALD.asQuantity(EMERALDS - 2), EMERALD.asQuantity(2));
        click(seller, BACK);
        dialog(seller, "1 von").press("noch");
        dialog(seller, "Zurücknehmen").press("Zurücknehmen");
        seller.reads("zurückgenommen");
    }

    private BedrockForm askChange(BedrockPlayer seller) throws Exception {
        openChange(seller);
        isChosen(seller, DIAMOND.asQuantity(DIAMONDS - 1), EMERALD.asQuantity(EMERALDS - 2));
        click(seller, ONE_LESS);
        choose(seller, EMERALD_SLOT, "PICKUP");
        typePrice(seller, "150");
        click(seller, OFFER);
        return dialog(seller, "Was du herausnimmst");
    }

    private static void openChange(BedrockPlayer seller) throws Exception {
        seller.command("auction own");
        dialog(seller, "1 von").press("noch");
        dialog(seller, "Zurücknehmen").press("Ändern");
        seesWindow(seller);
    }

    private void searches(BedrockPlayer seller) throws Exception {
        seller.command("auction");
        dialog(seller, "Meine Angebote").press("Suchen");
        dialog(seller, "englischen Namen").press("Zurück");
        dialog(seller, "Meine Angebote").press("Suchen");
        dialog(seller, "englischen Namen").type("text", "gibtesnicht").press("Weiter");
        dialog(seller, "Es gibt nichts").press("Zurück");
        // Escape does the same as the button
        dialog(seller, "englischen Namen").close();
        dialog(seller, "Meine Angebote");
    }
}
