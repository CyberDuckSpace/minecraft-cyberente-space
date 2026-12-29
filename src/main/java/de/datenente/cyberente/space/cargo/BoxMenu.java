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
package de.datenente.cyberente.space.cargo;

import de.datenente.cyberente.menu.MenuEntry;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.freight.FreightModule;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.menus.Windows;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.storage.StorageButton;
import de.datenente.cyberente.space.storage.StorageModule;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a click on a cargo box shows: at once what is in it, with buttons below; and the lists of boxes in a ship and of a
 * player. What a window shows can be old, so every click asks again and the database decides.
 */
final class BoxMenu {

    /** Whoever is further away cannot reach into it (blocks). */
    private static final double REACH = 8;

    /** After this long in a ship the owner gets a box back without it: the ship may be lost (hours). */
    static final Duration LOST = Duration.ofHours(24);

    private static final int POST = 3;
    private static final int STORE = 5;
    private static final int PACK = 7;

    /** What the windows work with. */
    record Services(
            Messages messages,
            Windows windows,
            BoxDatabase database,
            BoxYard yard,
            BoxAccess access,
            BoxTexts texts,
            StationBases bases,
            StorageModule storage,
            FreightModule freight,
            BooleanSupplier hasOrders,
            BooleanSupplier hasStorage,
            Function<BoxSize, byte[]> item,
            BiConsumer<Player, CargoBox> pack,
            Clock clock) {}

    private final Services services;
    private final Messages messages;
    private final Windows windows;
    private final BoxYard yard;

    /** Comes later: the ships need the menu as well. */
    private @Nullable CargoDecks decks;

    BoxMenu(Services services) {
        this.services = services;
        this.messages = services.messages();
        this.windows = services.windows();
        this.yard = services.yard();
    }

    void connect(CargoDecks found) {
        this.decks = found;
    }

    // region A box in the world
    /** On the player's thread, at the box. */
    void open(Player player, CargoBox box) {
        UUID uuid = player.getUniqueId();
        boolean isInvolved = box.isCarriedBy(uuid) || this.services.access().isTheirs(uuid, box);
        if (box.isSealed() && (isInvolved || BoxAccess.isAdmin(player))) {
            this.services.freight().show(player, box.order());
        } else if (this.services.access().mayOpen(uuid, box)) {
            openContent(player, box, reach(box.id()), buttons(player, box));
        } else if (BoxAccess.isAdmin(player)) {
            showForeign(player, box);
        } else {
            this.messages.send(player, box.isSealed() ? "cargo.sealed" : "cargo.foreign", box.ownerName());
        }
    }

    private void openContent(Player player, CargoBox box, Predicate<Player> reach, List<StorageButton> buttons) {
        if (!this.services.hasStorage().getAsBoolean()) {
            this.messages.send(player, "auction.disabled");
            return;
        }
        this.services
                .storage()
                .openBox(
                        player,
                        box.owner(),
                        box.id(),
                        this.services.texts().name(box.size()),
                        reach,
                        item -> BoxFilter.accepts(item, FreightModule::isCrate),
                        buttons);
    }

    private Predicate<Player> reach(UUID id) {
        return player -> {
            CargoBox box = this.yard.find(id);
            HeavyObject object = this.yard.object(id);
            if (box == null || object == null || player.isDead()) return false;
            Location place = object.location();
            return this.services.access().mayOpen(player.getUniqueId(), box)
                    && place.getWorld().equals(player.getWorld())
                    && place.distanceSquared(player.getLocation()) <= REACH * REACH;
        };
    }

    private List<StorageButton> buttons(Player player, CargoBox box) {
        List<StorageButton> buttons = new ArrayList<>();
        boolean isOwner = box.owner().equals(player.getUniqueId());
        if (isOwner && this.services.hasOrders().getAsBoolean()) {
            buttons.add(button(
                    POST,
                    Material.EMERALD,
                    "crate.menu.post",
                    clicker -> atBox(
                            clicker, box.id(), now -> this.services.freight().post(clicker, now))));
        }
        station(box.place())
                .ifPresent(base -> buttons.add(button(
                        STORE,
                        Material.CHEST,
                        "cargo.menu.store",
                        clicker -> atBox(clicker, box.id(), now -> store(clicker, now)))));
        buttons.add(button(
                PACK,
                Material.BUNDLE,
                "cargo.menu.pack",
                clicker -> atBox(clicker, box.id(), now -> this.services.pack().accept(clicker, now))));
        return buttons;
    }

    private StorageButton button(int place, Material icon, String key, Consumer<Player> onClick) {
        return new StorageButton(place, ItemStack.of(icon), this.messages.text(key), onClick);
    }

    /** The box as it is after the window was closed, if the player still can use it. */
    private void atBox(Player player, UUID id, Consumer<CargoBox> next) {
        this.windows.load(player, this.services.database().look(id), found -> {
            if (found.isPresent() && reach(id).test(player)) next.accept(found.get());
            else this.messages.send(player, "cargo.gone");
        });
    }

    /** The station it stands in. */
    private Optional<StationBase> station(BoxPlace place) {
        Location found = place.find();
        if (found == null) return Optional.empty();
        Block block = found.getBlock();
        return this.services.bases().isInStation(block) ? this.services.bases().at(block) : Optional.empty();
    }

    private void store(Player player, CargoBox box) {
        StationBase base = station(box.place()).orElse(null);
        if (base == null) this.messages.send(player, "cargo.gone");
        else
            step(
                    player,
                    box,
                    () -> this.services.database().bring(box.id(), base.id()),
                    () -> this.messages.send(player, "cargo.brought", base.name()));
    }

    private void step(Player player, CargoBox box, Supplier<CompletableFuture<BoxDatabase.Step>> work, Runnable done) {
        boolean isStarted = this.yard.step(box.id(), work, result -> {
            if (result == Result.DONE) done.run();
            else this.messages.send(player, result == null ? "cargo.later" : BoxTexts.refusal(result));
        });
        if (!isStarted) this.messages.send(player, "cargo.busy");
    }

    /** For admins: content and box go to the owner. */
    private void showForeign(Player player, CargoBox box) {
        Location place = box.place().find();
        StationBase base = place == null
                ? null
                : this.services.bases().of(place.getWorld()).orElse(null);
        List<MenuEntry> buttons = base == null
                ? List.of()
                : List.of(this.windows.button(
                        this.messages.text("cargo.menu.clear"),
                        Material.LAVA_BUCKET,
                        clicker -> clear(clicker, box, base, null)));
        this.windows.show(
                player,
                this.services.texts().name(box.size()),
                List.of(
                        this.messages.text("cargo.menu.owner", box.ownerName()),
                        this.services.texts().stacks(box)),
                buttons);
    }

    private void clear(Player player, CargoBox box, StationBase base, @Nullable Consumer<Player> then) {
        boolean isOwner = box.owner().equals(player.getUniqueId());
        if (!isOwner && !BoxAccess.isAdmin(player)) return;
        step(
                player,
                box,
                () -> this.services
                        .database()
                        .clear(
                                box.id(),
                                box.version(),
                                base.id(),
                                this.services.item().apply(box.size())),
                () -> {
                    this.messages.send(player, "cargo.cleared", base.name());
                    if (then != null) this.windows.load(player, CompletableFuture.completedFuture(player), then);
                });
    }
    // endregion

    // region Boxes in a ship
    /** On the player's thread. */
    void showDeck(Player player, CargoDeck deck, List<MenuEntry> more, @Nullable Consumer<Player> back) {
        this.windows.load(player, this.services.database().aboard(deck.cargo()), boxes -> {
            List<MenuEntry> buttons = new ArrayList<>();
            Consumer<Player> again = clicker -> this.decks.show(clicker, deck.ship(), more, back);
            for (CargoBox box : boxes) {
                buttons.add(this.windows.button(
                        this.services.texts().entry(box),
                        Material.BARREL,
                        clicker -> showAboard(clicker, deck, box, again)));
            }
            buttons.addAll(more);
            Component text = boxes.isEmpty()
                    ? this.messages.text("cargo.list.no-boxes")
                    : this.messages.text(
                            "cargo.list.used", boxes.size(), deck.ship().beam().boxes());
            this.windows.list(player, this.messages.text("ship.hold.title"), List.of(text), buttons, back);
        });
    }

    private void showAboard(Player player, CargoDeck deck, CargoBox box, Consumer<Player> back) {
        UUID uuid = player.getUniqueId();
        List<MenuEntry> buttons = new ArrayList<>();
        if (box.isSealed()) {
            buttons.add(this.windows.button(
                    this.messages.text("freight.order.title"),
                    Material.PAPER,
                    clicker -> this.services.freight().show(clicker, box.order())));
        } else {
            if (this.services.access().isTheirs(uuid, box)) {
                buttons.add(this.windows.button(
                        this.messages.text("crate.menu.open"),
                        Material.CHEST,
                        clicker -> openContent(clicker, box, reach(deck, box.id()), List.of())));
                buttons.add(this.windows.button(
                        this.messages.text("cargo.menu.target"),
                        Material.COMPASS,
                        clicker -> askTarget(clicker, deck, box)));
            }
            buttons.add(this.windows.button(this.messages.text("cargo.menu.unload"), Material.PISTON, clicker -> {
                if (this.decks.canReach(clicker, deck.ship())) this.decks.unload(clicker, deck, box);
            }));
        }
        this.windows.show(
                player,
                this.services.texts().name(box.size()),
                List.of(
                        this.messages.text("cargo.menu.owner", box.ownerName()),
                        this.services.texts().stacks(box)),
                buttons,
                back);
    }

    private Predicate<Player> reach(CargoDeck deck, UUID id) {
        return player -> !player.isDead()
                && CargoDecks.isAt(player, deck.ship())
                && this.decks.of(deck.ship()).boxes().stream()
                        .anyMatch(box ->
                                box.id().equals(id) && this.services.access().mayOpen(player.getUniqueId(), box));
    }

    /** Where the content should go; it goes into the storage of the owner as soon as the ship stands there. */
    void askTarget(Player player, CargoDeck deck, CargoBox box) {
        if (!this.services.access().isTheirs(player.getUniqueId(), box)) return;
        List<MenuEntry> buttons = new ArrayList<>();
        for (StationBase base : this.services.bases().all()) {
            buttons.add(
                    this.windows.button(base.name(), Material.COMPASS, clicker -> aim(clicker, deck, box, base.id())));
        }
        buttons.add(this.windows.button(
                this.messages.text("cargo.menu.no-target"),
                Material.BARRIER,
                clicker -> aim(clicker, deck, box, null)));
        this.windows.show(
                player,
                this.messages.text("cargo.menu.target"),
                List.of(this.messages.text("cargo.menu.target-hint")),
                buttons);
    }

    private void aim(Player player, CargoDeck deck, CargoBox box, @Nullable String base) {
        String key = base == null ? "cargo.aimed-nowhere" : "cargo.aimed";
        step(
                player,
                box,
                () -> this.services.database().aim(box.id(), deck.cargo(), base),
                () -> this.messages.send(
                        player,
                        key,
                        base == null
                                ? Component.empty()
                                : this.services.bases().find(base).name()));
    }
    // endregion

    // region All boxes of a player
    /** On the player's thread. */
    void showOwn(Player player) {
        this.windows.load(player, this.services.database().of(player.getUniqueId()), boxes -> {
            List<MenuEntry> buttons = boxes.stream()
                    .map(box -> this.windows
                            .button(this.services.texts().entry(box), Material.BARREL, clicker -> showOwn(clicker, box))
                            .withHint(this.services.texts().place(box)))
                    .toList();
            this.windows.list(
                    player,
                    this.messages.text("cargo.list.own"),
                    List.of(this.messages.text(boxes.isEmpty() ? "cargo.list.none" : "cargo.list.hint")),
                    buttons);
        });
    }

    private void showOwn(Player player, CargoBox box) {
        if (box.isSealed()) {
            this.services.freight().show(player, box.order());
            return;
        }
        boolean isLost = isLost(box);
        List<MenuEntry> buttons = !isLost
                ? List.of()
                : this.services.bases().all().stream()
                        .map(base -> this.windows.button(
                                this.messages.text("crate.rescue.button", base.name()),
                                Material.CHEST,
                                clicker -> clear(clicker, box, base, this::showOwn)))
                        .toList();
        this.windows.show(
                player,
                this.services.texts().name(box.size()),
                List.of(
                        this.services.texts().place(box),
                        this.services.texts().stacks(box),
                        this.messages.text(isLost ? "cargo.menu.lost" : "cargo.menu.not-lost", LOST.toHours())),
                buttons,
                this::showOwn);
    }

    /** Whether nobody can get at it any more: its world is gone, or it is in a ship nobody has touched for long. */
    private boolean isLost(CargoBox box) {
        if (box.isStanding())
            return this.services.database().isHere(box) && box.place().find() == null;
        return box.moved().plus(LOST).isBefore(this.services.clock().instant());
    }
    // endregion
}
