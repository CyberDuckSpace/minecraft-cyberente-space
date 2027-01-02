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
package de.datenente.cyberente.space.auction;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.menu.SlotPictures;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * How players put something up: they choose it in the {@link SellWindow}, type the price and say where it goes if nobody
 * buys it. Only then the {@link ConsignmentDesk} takes it. An offer is changed in the same way. On the player's thread.
 */
final class SellCounter {

    private final Messages messages;
    private final Windows windows;
    private final SlotPictures pictures;
    private final ItemFacts facts;
    private final SellTexts texts;
    private final AuctionDatabase database;
    private final ConsignmentDesk desk;
    private final AuctionConfig.Offers limits;
    private final AuctionAccess access;

    /** For the end of the plugin. */
    private final Map<UUID, SellWindow> open = new ConcurrentHashMap<>();

    SellCounter(
            SellTexts texts,
            ItemFacts facts,
            Windows windows,
            SlotPictures pictures,
            AuctionDatabase database,
            ConsignmentDesk desk,
            AuctionAccess access) {
        this.messages = texts.messages();
        this.windows = windows;
        this.pictures = pictures;
        this.facts = facts;
        this.texts = texts;
        this.database = database;
        this.desk = desk;
        this.limits = texts.limits();
        this.access = access;
    }

    // region Window
    void open(Player player, Consumer<Player> back) {
        open(player, SellDraft.empty(back));
    }

    /** Opens the window with what is in one of his offers now. */
    void change(Player player, Offer offer, Consumer<Player> back) {
        this.windows.load(player, this.database.find(offer.id()), now -> {
            if (now.filter(found -> found.seller().equals(player.getUniqueId())).isPresent()) {
                open(player, SellDraft.of(now.get(), back));
                return;
            }
            this.messages.send(player, "auction.gone");
            back.accept(player);
        });
    }

    private void open(Player player, SellDraft draft) {
        this.access.visit(player, visit -> {
            if (tell(player, draft.offer() == null ? this.desk.problem(player) : this.desk.waiting(player))) return;
            SellWindow window = new SellWindow(player, this.texts, visit.service(), checked(player, draft));
            this.pictures.open(player, window.getInventory(), window.pictures());
            if (window.isShown()) this.open.put(player.getUniqueId(), window);
        });
    }

    /** Without what is not there any more. */
    private SellDraft checked(Player player, SellDraft draft) {
        SellDraft there = draft.withoutMissing(player);
        if (there != draft) this.messages.send(player, "auction.sell.one-missing");
        return there;
    }

    void closed(Player player, SellWindow window) {
        this.open.remove(player.getUniqueId(), window);
    }

    /** At the end of the plugin, before nobody listens to the clicks any more. */
    void close() {
        this.open.forEach((uuid, window) -> {
            window.empty();
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && Bukkit.isOwnedByCurrentRegion(player)) player.closeInventory();
        });
        this.open.clear();
    }

    /** A click on a slot of his own inventory: this is what he wants to sell, too. */
    void choose(Player player, SellWindow window, int slot) {
        if (!window.isShown() || !Choice.isPossible(slot)) return;
        Choice choice = Choice.of(player, slot);
        if (choice.item().isEmpty()) return;
        SellDraft draft = window.draft();
        if (!draft.hasPlaceFor(slot)) {
            this.messages.send(player, "auction.sell.full", Goods.MAX_STACKS);
            return;
        }
        if (tell(player, this.desk.problem(player, draft.offer(), choice.item()))) return;
        SellDraft more = draft.with(choice);
        if (!tell(player, this.desk.problem(more.items()))) window.show(more);
    }

    /** A click on a slot of the window. */
    void click(Player player, SellWindow window, int slot) {
        if (!window.isShown()) return;
        SellDraft draft = window.draft();
        int place = slot - SellWindow.PLACES;
        if (place >= 0 && place < Goods.MAX_STACKS) {
            window.show(draft.select(place));
            return;
        }
        Integer step = SellWindow.STEPS.get(slot);
        if (step != null) {
            window.show(draft.add(step));
            return;
        }
        switch (slot) {
            case SellWindow.ALL -> window.show(draft.add(Integer.MAX_VALUE));
            case SellWindow.REMOVE -> window.show(draft.remove());
            case SellWindow.PRICE -> askForPrice(player, window);
            case SellWindow.OFFER -> offer(player, window);
            case SellWindow.BACK -> {
                player.closeInventory();
                draft.back().accept(player);
            }
            default -> {}
        }
    }

    private void askForPrice(Player player, SellWindow window) {
        this.access.visit(player, visit -> {
            if (!window.isShown()) return;
            SellDraft draft = window.draft();
            List<Component> text = new ArrayList<>();
            if (!draft.isEmpty()) text.add(this.facts.label(draft.items()));
            text.add(this.texts.range(visit.service()));
            // Bedrock shows no form in front of a chest
            player.closeInventory();
            this.windows.askForMoney(
                    player,
                    this.messages.text("auction.sell.title"),
                    text,
                    this.messages.text("auction.sell.price"),
                    price -> open(player, isPrice(player, price, visit.service()) ? draft.withPrice(price) : draft),
                    clicker -> open(clicker, draft));
        });
    }

    private void offer(Player player, SellWindow window) {
        SellDraft draft = window.draft();
        if (draft.isEmpty() || !draft.isChanged()) return;
        if (!draft.hasPrice()) {
            askForPrice(player, window);
            return;
        }
        SellDraft now = checked(player, draft);
        if (now == draft) offer(player, draft, clicker -> open(clicker, draft));
        else window.show(now);
    }
    // endregion

    // region Question
    /** What he has in the hand, without the window. */
    void offerHand(Player player, long price, Consumer<Player> back) {
        offer(player, SellDraft.empty(back).with(Choice.ofHand(player)).withPrice(price), back);
    }

    /** Asks before it is put up or changed. */
    private void offer(Player player, SellDraft draft, Consumer<Player> back) {
        this.access.visit(player, visit -> {
            if (tell(player, this.desk.problem(player, draft))) return;
            if (!isPrice(player, draft.price(), visit.service())) return;
            if (draft.offer() != null) {
                confirm(player, draft, visit.service(), changeButtons(draft, draft.offer()), back);
                return;
            }
            this.windows.load(player, this.database.of(player.getUniqueId()), own -> {
                if (own.size() < this.limits.maxPerPlayer())
                    confirm(player, draft, visit.service(), offerButtons(player, draft), back);
                else this.messages.send(player, "auction.sell.too-many", this.limits.maxPerPlayer());
            });
        });
    }

    private void confirm(
            Player player, SellDraft draft, MoneyService service, List<MenuEntry> buttons, Consumer<Player> back) {
        Offer offer = draft.offer();
        List<Component> text = new ArrayList<>(this.facts.overview(draft.items()));
        text.add(this.texts.price(service, draft.price()));
        this.texts.fee(service, draft.price()).ifPresent(text::add);
        if (offer == null) text.add(this.texts.duration());
        else if (draft.takesOut()) text.add(this.texts.text("auction.change.takes-out", this.desk.name(offer.base())));
        player.closeInventory();
        this.windows.show(
                player,
                this.messages.text(offer == null ? "auction.sell.title" : "auction.change.title"),
                text,
                buttons,
                back);
    }

    /** One for each station where the items can go if nobody buys them. */
    private List<MenuEntry> offerButtons(Player player, SellDraft draft) {
        return this.desk.basesFor(player).stream()
                .map(base -> this.windows.button(
                        this.messages.text("auction.sell.confirm", base.name()),
                        Material.EMERALD,
                        clicker -> put(clicker, draft, base)))
                .toList();
    }

    private void put(Player player, SellDraft draft, StationBase base) {
        if (this.access.isAllowed(player)) this.desk.sell(player, draft, base);
    }

    private List<MenuEntry> changeButtons(SellDraft draft, Offer offer) {
        return List.of(this.windows.button(this.messages.text("auction.change.save"), Material.EMERALD, clicker -> {
            if (this.access.isAllowed(clicker)) this.desk.change(clicker, draft, offer);
        }));
    }
    // endregion

    /** Tells the player if it is none. */
    private boolean isPrice(Player player, long price, MoneyService service) {
        if (this.limits.isPrice(price)) return true;
        player.sendMessage(this.messages.shownTo(player, this.texts.range(service)));
        return false;
    }

    /** @return whether there is a problem */
    private boolean tell(Player player, Optional<String> problem) {
        problem.ifPresent(key -> this.messages.send(player, key));
        return problem.isPresent();
    }
}
