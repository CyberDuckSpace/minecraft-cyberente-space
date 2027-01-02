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
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.freight.BoxDatabase;
import de.datenente.cyberente.space.freight.BoxDatabase.Result;
import de.datenente.cyberente.space.freight.BoxPlace;
import de.datenente.cyberente.space.freight.BoxSize;
import de.datenente.cyberente.space.freight.CargoBox;
import de.datenente.cyberente.space.gravity.HeavyObject;
import de.datenente.cyberente.space.gravity.HeavyObjects;
import de.datenente.cyberente.space.storage.StationBase;
import de.datenente.cyberente.space.storage.StationBases;
import de.datenente.cyberente.space.vehicles.ship.Ship;
import de.datenente.cyberente.space.vehicles.ship.ShipCargo;
import de.datenente.cyberente.space.vehicles.ship.animals.BeamPower;
import de.datenente.cyberente.space.vehicles.ship.cargo.CargoShips;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * The cargo boxes in the ships. A box is in a ship because the database says so, under the name of its cargo ({@link
 * Ship#cargoId}); the ship only knows how many there are. So nothing happens to them when a ship is packed, copied, lost or
 * goes to another server.
 */
final class CargoDecks implements ShipCargo {

    /** So close to the opening a box has to be held (blocks). */
    private static final double LOADING = 3.5;

    /** From inside or next to the ship (blocks). */
    private static final double REACH = 12;

    private static final int CHECK_TICKS = 20;
    private static final int ASK_AGAIN_TICKS = 100;

    /** Not more often than this a player hears that a box does not fit (ms). */
    private static final long TELL_PAUSE = 5000;

    /** Where boxes come out behind the ship: to the side and further back, the nearest first. */
    private static final List<double[]> EXITS =
            List.of(new double[] {0, 0.3}, new double[] {1.8, 0.8}, new double[] {-1.8, 0.8}, new double[] {0, 2.3});

    private static final int MAX_STEP = 2;

    /** Below a ship in the air a box comes out this far down (blocks). */
    private static final double BELOW = 2.5;

    /** What they need. */
    record Services(
            TaskScheduler scheduler,
            Messages messages,
            BoxDatabase database,
            BoxYard yard,
            HeavyObjects heavy,
            StationBases bases,
            CargoShips ships,
            BoxAccess access,
            BooleanSupplier enabled) {}

    private final Services services;
    private final BoxBeam beam;
    private final BoxMenu menu;

    /** By the root of the ship. */
    private final Map<UUID, CargoDeck> decks = new ConcurrentHashMap<>();

    /** Boxes that have just come out. */
    private final Set<UUID> fresh = ConcurrentHashMap.newKeySet();

    private final Map<UUID, Long> told = new ConcurrentHashMap<>();
    private final Consumer<UUID> carrierNews;

    /** @param carrierNews hears of carriers who have loaded the box of their order */
    CargoDecks(Services services, BoxMenu menu, Consumer<UUID> carrierNews) {
        this.services = services;
        this.menu = menu;
        this.carrierNews = carrierNews;
        this.beam = new BoxBeam(services.yard(), services.access(), this::loadByBeam);
    }

    void runOn(HeavyObject object, Runnable work) {
        this.services.scheduler().runOn(object.anchor(), work, null);
    }

    // region For the ships
    @Override
    public boolean isOn() {
        return this.services.enabled().getAsBoolean();
    }

    private CargoDeck deck(Ship ship) {
        return this.decks.compute(
                ship.root().getUniqueId(),
                (root, known) -> known != null && known.ship() == ship ? known : new CargoDeck(ship));
    }

    /** While the boxes are off nobody asks about ships that had none. */
    private boolean isIdle(Ship ship) {
        return !isOn() && ship.savedCargo() == 0;
    }

    @Override
    public int count(Ship ship) {
        return isIdle(ship) ? 0 : deck(ship).count();
    }

    @Override
    public void tick(Ship ship) {
        if (isIdle(ship)) return;
        CargoDeck deck = deck(ship);
        int tick = deck.ticks++;
        if (tick % ASK_AGAIN_TICKS == 0 && (!deck.isKnown() || deck.isOutdated(Instant.now()))) refresh(deck);
        if (tick % CHECK_TICKS != 0 || !deck.isKnown()) return;
        ship.saveCargo(deck.count());
        if (ship.isStanding()) bringHome(deck);
    }

    @Override
    public void gone(Ship ship) {
        this.decks.computeIfPresent(ship.root().getUniqueId(), (root, deck) -> deck.ship() == ship ? null : deck);
    }

    private void refresh(CargoDeck deck) {
        int asked = deck.ask();
        this.services.database().aboard(deck.cargo()).thenAccept(boxes -> deck.answer(asked, boxes));
    }

    /** Something has happened to a box. From any thread. */
    void changed(CargoBox box) {
        for (CargoDeck deck : this.decks.values()) {
            if (deck.has(box.id()) || box.isAboard(deck.cargo())) refresh(deck);
        }
    }

    CargoDeck of(Ship ship) {
        return deck(ship);
    }

    @Override
    public void show(Player player, Ship ship, List<MenuEntry> more, @Nullable Consumer<Player> back) {
        if (canReach(player, ship)) this.menu.showDeck(player, deck(ship), more, back);
    }

    /** Whether the player may use the ship and is at it; tells them if not. On the player's thread. */
    boolean canReach(Player player, Ship ship) {
        if (!isAt(player, ship)) {
            this.services.messages().send(player, "vehicle.menu.too-far");
            return false;
        }
        if (this.services.ships().mayUse(player, ship)) return true;
        this.services.ships().refuse(player, ship);
        return false;
    }

    static boolean isAt(Player player, Ship ship) {
        if (ship.isRemoved() || !Bukkit.isOwnedByCurrentRegion(ship.seat())) return false;
        Location place = ship.place();
        Location here = player.getLocation();
        return place.getWorld().equals(here.getWorld()) && place.distanceSquared(here) <= REACH * REACH;
    }
    // endregion

    // region Into the ship
    /** Whether somebody holds something at the opening of a ship they may load. On the region of the place. */
    boolean isAtShip(Location place, List<Player> holders) {
        return isOn() && this.services.ships().openAt(place, LOADING, holders).isPresent();
    }

    void loadFromBehind(Location place, CargoBox box, List<Player> holders) {
        this.services
                .ships()
                .openAt(place, LOADING, holders)
                .ifPresent(ship -> holders.stream()
                        .filter(holder -> this.services.ships().mayUse(holder, ship))
                        .filter(holder -> this.services.access().mayMove(holder.getUniqueId(), box))
                        .findFirst()
                        .ifPresent(holder -> load(ship, box, holder, true)));
    }

    private void loadByBeam(Ship ship, CargoBox box, Player pilot) {
        load(ship, box, pilot, false);
    }

    /** @param asks whether the player is asked where to: not while they fly */
    private void load(Ship ship, CargoBox box, Player player, boolean asks) {
        CargoDeck deck = deck(ship);
        BeamPower power = ship.beam();
        if (box.size() == BoxSize.LARGE && !power.takesLarge()) {
            tellNowAndThen(player, "cargo.too-large");
            return;
        }
        if (deck.isKnown() && deck.boxes().size() >= power.boxes()) {
            tellNowAndThen(player, "cargo.ship-full");
            return;
        }
        UUID carrier = player.getUniqueId();
        deck.startLoading();
        boolean isStarted = this.services
                .yard()
                .step(
                        box.id(),
                        () -> this.services.database().load(box.id(), deck.cargo(), power.boxes(), carrier),
                        result -> {
                            deck.endLoading();
                            refresh(deck);
                            loaded(deck, box, player, result, asks);
                        });
        if (!isStarted) {
            deck.endLoading();
            refresh(deck);
        }
    }

    private void loaded(CargoDeck deck, CargoBox box, Player player, @Nullable Result result, boolean asks) {
        if (result != Result.DONE) {
            tellNowAndThen(player, result == null ? "cargo.later" : BoxTexts.refusal(result));
            return;
        }
        if (box.isSealed()) {
            this.carrierNews.accept(player.getUniqueId());
            this.services.messages().send(player, "cargo.loaded-order");
            return;
        }
        this.services.messages().send(player, "cargo.loaded");
        if (asks) this.services.scheduler().runOn(player, () -> this.menu.askTarget(player, deck, box), null);
    }

    private void tellNowAndThen(Player player, String key) {
        long now = System.currentTimeMillis();
        this.told.values().removeIf(last -> now - last > TELL_PAUSE);
        if (this.told.putIfAbsent(player.getUniqueId(), now) == null)
            this.services.messages().send(player, key);
    }
    // endregion

    // region Out of the ship
    /** On the player's thread, at the ship. */
    void unload(Player player, CargoDeck deck, CargoBox box) {
        Ship ship = deck.ship();
        Optional<Location> place = canStandIn(ship) ? exit(ship, box.size()) : Optional.empty();
        if (!canStandIn(ship)) this.services.messages().send(player, "cargo.wrong-world");
        else if (place.isEmpty()) this.services.messages().send(player, "cargo.no-room");
        else unload(player, deck, box, place.get());
    }

    private void unload(Player player, CargoDeck deck, CargoBox box, Location place) {
        this.fresh.add(box.id());
        boolean isStarted = this.services
                .yard()
                .step(
                        box.id(),
                        () -> this.services.database().unload(box.id(), deck.cargo(), BoxPlace.of(place)),
                        result -> {
                            if (result != Result.DONE) this.fresh.remove(box.id());
                            String key = result == null
                                    ? "cargo.later"
                                    : result == Result.DONE ? "cargo.unloaded" : BoxTexts.refusal(result);
                            this.services.messages().send(player, key);
                        });
        if (!isStarted) this.services.messages().send(player, "cargo.busy");
    }

    /** Once: whether the box that appears now comes out of a ship. */
    boolean hasJustLeft(UUID box) {
        return this.fresh.remove(box);
    }

    /** Only where stations are: from other worlds nobody could bring it home. */
    private boolean canStandIn(Ship ship) {
        return this.services.bases().of(ship.place().getWorld()).isPresent();
    }

    private Optional<Location> exit(Ship ship, BoxSize size) {
        if (ship.gap() >= BELOW) return Optional.of(ship.place().subtract(0, BELOW, 0));
        Location stern = ship.stern();
        if (stern == null) return Optional.ofNullable(ship.exit(ship.seat())).filter(place -> hasRoom(place, size));
        for (double[] way : EXITS) {
            for (int up = 0; up <= MAX_STEP; up++) {
                Location place = stern.clone().add(aside(stern, way[0], way[1])).add(0, up, 0);
                if (hasRoom(place, size)) return Optional.of(place);
            }
        }
        return Optional.empty();
    }

    private boolean hasRoom(Location place, BoxSize size) {
        return this.services.heavy().hasRoom(place, BoxYard.kind(size));
    }

    private static Vector aside(Location stern, double side, double back) {
        Vector forward = stern.getDirection().setY(0).normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        return right.multiply(side).subtract(forward.multiply(back));
    }

    @Override
    public boolean letDownLast(Player pilot, Ship ship, Location place) {
        CargoDeck deck = deck(ship);
        CargoBox last = deck.boxes().stream()
                .filter(box -> !box.isSealed())
                .reduce((first, second) -> second)
                .orElse(null);
        String problem = null;
        if (last == null) problem = deck.boxes().isEmpty() ? "cargo.list.no-boxes" : "cargo.sealed";
        else if (!canStandIn(ship)) problem = "cargo.wrong-world";
        else if (!hasRoom(place, last.size())) problem = "cargo.no-room";
        if (problem != null) {
            this.services.messages().send(pilot, problem);
            return false;
        }
        unload(pilot, deck, last, place);
        return true;
    }
    // endregion

    // region At home
    /** What wants to go to this station goes into the storage of its owner. On the region of the ship. */
    private void bringHome(CargoDeck deck) {
        if (deck.boxes().stream().allMatch(box -> box.target() == null)) return;
        Block block = deck.ship().place().getBlock();
        if (!this.services.bases().isInStation(block)) return;
        StationBase here = this.services.bases().at(block).orElse(null);
        if (here == null) return;
        for (CargoBox box : deck.boxes()) {
            if (box.isSealed() || !here.id().equals(box.target())) continue;
            this.services.yard().step(box.id(), () -> this.services.database().bring(box.id(), here.id()), result -> {
                if (result == Result.DONE && box.stacks() > 0) tellOwner(box, here);
            });
        }
    }

    private void tellOwner(CargoBox box, StationBase base) {
        this.services.scheduler().runGlobal(() -> {
            Player owner = Bukkit.getPlayer(box.owner());
            if (owner != null) this.services.messages().send(owner, "cargo.brought", base.name());
        });
    }
    // endregion

    // region Beam
    @Override
    public int beam(Player pilot, Ship ship, boolean pulls) {
        return isOn() && canStandIn(ship) ? this.beam.tick(pilot, deck(ship), pulls) : 0;
    }

    @Override
    public void dropBeam(Ship ship) {
        if (!isIdle(ship)) deck(ship).caught.clear();
    }
    // endregion
}
