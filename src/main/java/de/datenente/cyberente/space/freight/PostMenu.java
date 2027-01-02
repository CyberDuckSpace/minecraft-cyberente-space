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
package de.datenente.cyberente.space.freight;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.auction.AuctionAccess;
import de.datenente.cyberente.space.auction.AuctionConfig;
import de.datenente.cyberente.space.auction.AuctionConfig.TimeLimit;
import de.datenente.cyberente.space.freight.FreightDatabase.Contents;
import de.datenente.cyberente.space.freight.FreightDatabase.PostResult;
import de.datenente.cyberente.space.freight.FreightDesk.Posted;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Posting an order for a loading crate or a cargo box: where to, how fast, for how much. The time decides the lowest wage;
 * more can be offered. After that time the goods arrive by themselves, and a part of the wage comes back.
 */
final class PostMenu {

    /** What counts for a station in another world, where a ship does not fly the way (blocks). */
    static final long OTHER_WORLD = 2000;

    private final Messages messages;
    private final Windows windows;
    private final AuctionAccess access;
    private final FreightDesk desk;
    private final StationBases bases;
    private final OrderTexts texts;
    private final AuctionConfig.Orders limits;

    PostMenu(OrderMenu.Parts parts, AuctionConfig.Orders limits) {
        this.messages = parts.messages();
        this.windows = parts.windows();
        this.access = parts.access();
        this.desk = parts.desk();
        this.bases = parts.bases();
        this.texts = parts.texts();
        this.limits = limits;
    }

    /** What the owner has chosen. */
    private record Draft(Contents contents, StationBase base, TimeLimit time, long wage) {

        Draft with(long other) {
            return new Draft(this.contents, this.base, this.time, other);
        }
    }

    // region Choosing
    /** One button for each station the goods can go to. */
    void open(Player player, Contents contents) {
        this.access.visit(player, visit -> {
            List<MenuEntry> buttons = this.bases.all().stream()
                    .filter(base -> !stands(contents.crate(), base))
                    .map(base -> this.windows.button(
                            base.name(), Material.COMPASS, clicker -> askForTime(clicker, contents, base)))
                    .toList();
            this.windows.show(
                    player,
                    this.messages.text("crate.menu.post"),
                    List.of(
                            this.messages.text("freight.post.stacks", contents.stacks()),
                            this.messages.text("freight.post.target")),
                    buttons);
        });
    }

    /** Goods that are there already need nobody who brings them. */
    private boolean stands(Crate crate, StationBase base) {
        World world = crate.findWorld();
        if (world == null) return false;
        Block block = world.getBlockAt(crate.x(), crate.y(), crate.z());
        return this.bases.isInStation(block)
                && this.bases.at(block).filter(base::equals).isPresent();
    }

    private void askForTime(Player player, Contents contents, StationBase base) {
        this.access.visit(player, visit -> {
            long blocks = this.bases
                    .place(base)
                    .map(place -> distance(contents.crate(), place))
                    .orElse(OTHER_WORLD);
            List<MenuEntry> buttons = new ArrayList<>();
            for (TimeLimit time : this.limits.times()) {
                Draft draft = new Draft(contents, base, time, this.limits.lowestWage(time, blocks));
                Component label = this.messages.text(
                        time.isExpress() ? "freight.post.time-express" : "freight.post.time-normal",
                        this.texts.hours(time.duration()),
                        visit.service().text(draft.wage()));
                buttons.add(
                        this.windows.button(label, Material.CLOCK, clicker -> confirm(clicker, draft, draft.wage())));
            }
            this.windows.show(
                    player,
                    this.messages.text("crate.menu.post"),
                    List.of(
                            this.messages.text("freight.order.to", base.name()),
                            this.messages.text("freight.post.arrival-hint")),
                    buttons,
                    clicker -> open(clicker, contents));
        });
    }

    /** How far it is on the ground, for the lowest wage. */
    static long distance(Crate crate, Location station) {
        if (!station.getWorld().getKey().asString().equals(crate.world())) return OTHER_WORLD;
        return Math.round(Math.hypot(station.getX() - crate.x(), station.getZ() - crate.z()));
    }

    /** @param lowest wage for what was chosen */
    private void confirm(Player player, Draft draft, long lowest) {
        this.access.visit(player, visit -> {
            List<MenuEntry> buttons = new ArrayList<>();
            buttons.add(this.windows.button(
                    this.messages.text("freight.post.send"), Material.EMERALD, clicker -> post(clicker, draft)));
            if (lowest < this.limits.maxWage()) {
                buttons.add(this.windows.button(
                        this.messages.text("freight.post.more"),
                        Material.GOLD_INGOT,
                        clicker -> askForWage(clicker, draft, lowest)));
            }
            this.windows.show(
                    player,
                    this.messages.text("crate.menu.post"),
                    List.of(
                            this.messages.text("freight.order.to", draft.base().name()),
                            this.messages.text(
                                    draft.time().isExpress() ? "freight.post.express" : "freight.post.normal",
                                    this.texts.hours(draft.time().duration())),
                            this.messages.text(
                                    "freight.order.wage", visit.service().text(draft.wage())),
                            this.messages.text("auction.menu.balance", visit.money()),
                            this.messages.text("freight.post.paid-now"),
                            this.messages.text(
                                    "freight.post.refund",
                                    visit.service()
                                            .text(this.limits.refund(
                                                    draft.time().hours(), draft.wage())))),
                    buttons,
                    clicker -> askForTime(clicker, draft.contents(), draft.base()));
        });
    }

    private void askForWage(Player player, Draft draft, long lowest) {
        this.access.visit(player, visit -> {
            MoneyService service = visit.service();
            Component range =
                    this.messages.text("auction.sell.range", service.text(lowest), service.text(this.limits.maxWage()));
            this.windows.askForMoney(
                    player,
                    this.messages.text("freight.post.more"),
                    List.of(range),
                    this.messages.text("freight.post.wage"),
                    wage -> {
                        boolean isAllowed = wage >= lowest && wage <= this.limits.maxWage();
                        if (!isAllowed) player.sendMessage(this.messages.shownTo(player, range));
                        confirm(player, isAllowed ? draft.with(wage) : draft, lowest);
                    },
                    clicker -> confirm(clicker, draft, lowest));
        });
    }
    // endregion

    // region Paying
    private void post(Player player, Draft draft) {
        this.access.visit(player, visit -> {
            Posting posting = new Posting(
                    UUID.randomUUID(),
                    draft.contents().crate().id(),
                    player.getUniqueId(),
                    draft.base().id(),
                    draft.wage(),
                    draft.time().hours());
            this.windows.load(
                    player,
                    this.desk.post(posting),
                    posted -> player.sendMessage(
                            this.messages.shownTo(player, result(visit.service(), draft.wage(), posted))));
        });
    }

    private Component result(MoneyService service, long wage, Posted posted) {
        if (posted.result() == PostResult.EMPTY) return this.messages.text("freight.post.nothing");
        if (posted.result() == PostResult.IN_USE) return this.messages.text("freight.post.in-use");
        return switch (posted.receipt().outcome()) {
            case PAID ->
                this.messages.text(
                        "freight.posted",
                        service.text(wage),
                        service.textShort(posted.receipt().balance()));
            case NOT_ENOUGH ->
                this.messages.text(
                        "auction.not-enough",
                        service.text(wage),
                        service.textBoth(posted.receipt().balance()));
            case GONE -> this.messages.text("freight.gone");
            case LATER -> this.messages.text("auction.later");
        };
    }
    // endregion
}
