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

import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.cable.CableStation;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.util.Vector;

/** Real players in the gondolas of {@link TownCableChecks}: wherever they get out, they always stand on a platform. */
final class TownRideChecks {

    private final SpaceServerTest server;
    private final CablePond pond;

    private TownRideChecks(SpaceServerTest server, CablePond pond) {
        this.server = server;
        this.pond = pond;
    }

    @FunctionalInterface
    private interface Trip {
        void make(TestPlayer guest) throws Exception;
    }

    @FunctionalInterface
    private interface TripOfTwo {
        void make(TestPlayer first, TestPlayer second) throws Exception;
    }

    /** What may happen at the same time, each at a pond of its own. */
    static List<Consumer<CablePond>> rows(SpaceServerTest server) {
        return Stream.<Consumer<TownRideChecks>>of(
                        TownRideChecks::rideTogether,
                        TownRideChecks::waiting,
                        TownRideChecks::getOut,
                        TownRideChecks::loseIt,
                        TownRideChecks::goAway)
                .<Consumer<CablePond>>map(row -> pond -> row.accept(new TownRideChecks(server, pond)))
                .toList();
    }

    private void rideTogether() {
        checkTwo("ride together", this::ride);
        check("see mine carts only on Bedrock", this::seesCarts);
        checkTwo("click on the mine carts", this::hitsCarts);
    }

    private void waiting() {
        check("are invisible and do not give themselves away", this::isHidden);
        check("get out before it goes", this::changesTheirMind);
        check("are on the way when the town is switched off and on", this::isSwitchedQuickly);
    }

    private void getOut() {
        check("get out on the way", this::getsOutOnTheWay);
        check("are teleported on the way", this::isTeleported);
        check("leave the server on the way and come back", this::quits);
    }

    private void loseIt() {
        check("are on the way when the gondola goes", this::losesTheGondola);
        check("are on the way when their seat goes", this::losesTheSeat);
    }

    private void goAway() {
        check("are on the way when the town is switched off", this::switchedOff);
        if (SpaceServerTest.FOLIA) {
            this.server.skip(
                    "people ride: they are on the way when the server stops",
                    "Folia brings them back at the next join");
        } else {
            check("are on the way when the server stops", this::stops);
        }
        check("die on the way", this::dies);
    }

    private void check(String what, Trip trip) {
        this.server.check("people ride: they " + what, () -> {
            try (TestPlayer guest = joined("First")) {
                trip.make(guest);
            }
            BaseChecks.patiently(this.pond::isThere, "no gondola after this");
        });
    }

    private void checkTwo(String what, TripOfTwo trip) {
        check(what, first -> {
            try (TestPlayer second = joined("Second")) {
                trip.make(first, second);
            }
        });
    }

    private TestPlayer joined(String name) throws Exception {
        return TestPlayer.joined(this.server, "Cable" + name + this.pond.number());
    }

    /** From the bell along the ledge beside the gondola. */
    private static final double LEDGE = 1.0 + CableStation.LEDGE;

    // region What they do
    /** Next to the gondola, wherever it waits. */
    private void goTo(TestPlayer guest) throws Exception {
        BaseChecks.patiently(this.pond::isThere, "no gondola to get in");
        guest.teleport(this.pond.place(side().bell().up(0)).add(0.5, 0, -0.5));
    }

    /** Where the gondola is. */
    private CableStation side() throws Exception {
        return this.pond.offset(this.pond.carrier()).getX() < 0 ? CableStation.WEST : CableStation.EAST;
    }

    private void board(TestPlayer guest) throws Exception {
        goTo(guest);
        Interaction box = this.pond.box();
        guest.act(() -> {
            guest.rightClick(box);
            return null;
        });
        isTrue(isRiding(guest), "not in the gondola");
    }

    private boolean isRiding(TestPlayer guest) throws Exception {
        return guest.act(() -> guest.player().getVehicle() instanceof Pig);
    }

    /** Over the middle of the pond. */
    private void boardAndGo(TestPlayer guest) throws Exception {
        board(guest);
        isOverThePond();
        isTrue(isRiding(guest), "lost on the way");
        // The seat takes the player along
        double away = this.pond.offset(guest.act(guest::player)).distance(this.pond.offset(this.pond.carrier()));
        isTrue(away < 2.5, away + " from the gondola");
    }

    private void isOverThePond() throws Exception {
        Pig carrier = this.pond.carrier();
        BaseChecks.patiently(() -> Math.abs(this.pond.offset(carrier).getX()) < 4, "it does not go");
    }

    /** On the floor of one of the platforms, with nothing in the way. */
    private boolean isOnPlatform(TestPlayer guest) throws Exception {
        return guest.act(() -> {
            Player player = guest.player();
            Location feet = player.getLocation();
            BlockPos west = CableStation.WEST.bell();
            Vector from = feet.toVector().subtract(this.pond.place(west).toVector());
            double toEast = CableStation.EAST.tower() - CableStation.WEST.tower();
            boolean isWest = from.getX() > -1 && from.getX() < 1 + LEDGE;
            boolean isEast = from.getX() > toEast - LEDGE && from.getX() < toEast + 1;
            return player.getVehicle() == null
                    && (isWest || isEast)
                    && Math.abs(from.getY()) < 0.1
                    && from.getZ() > -5
                    && from.getZ() < 2
                    && feet.getBlock().isPassable();
        });
    }

    private void standsOnPlatform(TestPlayer guest, String when) throws Exception {
        try {
            BaseChecks.patiently(() -> isOnPlatform(guest), "");
        } catch (AssertionError late) {
            throw new AssertionError("not on a platform " + when + ": " + describe(guest), late);
        }
        Thread.sleep(500);
        isTrue(isOnPlatform(guest), "no longer on a platform " + when + ": " + describe(guest));
    }

    private String describe(TestPlayer guest) {
        try {
            return guest.act(() -> guest.player().getLocation().toVector() + " in "
                            + guest.player().getVehicle())
                    + ", middle " + this.pond.place(new BlockPos(0, 0, 0)).toVector();
        } catch (Exception e) {
            return e.toString();
        }
    }
    // endregion

    private void ride(TestPlayer first, TestPlayer second) throws Exception {
        CableStation from = side();
        goTo(first);
        goTo(second);
        Interaction box = this.pond.box();
        first.act(() -> {
            second.player().setGameMode(GameMode.SPECTATOR);
            second.rightClick(box);
            isTrue(second.player().getVehicle() == null, "a spectator sits in it");
            second.player().setGameMode(GameMode.SURVIVAL);
            first.rightClick(box);
            // On a phone
            new PrePlayerAttackEntityEvent(second.player(), box, true).callEvent();
            Entity seat = first.player().getVehicle();
            Entity other = second.player().getVehicle();
            isTrue(seat != null && other != null && !seat.equals(other), "they sit on " + seat + " and " + other);
            for (Entity cart : seat.getPassengers()) {
                isTrue(!(cart instanceof Minecart) || !first.player().canSee(cart), "a mine cart on Java");
            }
            return null;
        });
        isOverThePond();
        isTrue(isRiding(first) && isRiding(second), "somebody is lost");
        standsOnPlatform(first, "after the ride");
        standsOnPlatform(second, "after the ride");
        this.pond.waitsAt(from.other());
        boolean isEast = this.pond.offset(first.act(first::player)).getX() > 0;
        isTrue(isEast == (from == CableStation.WEST), "back where the ride began");
    }

    /** Bedrock shows no block displays: there everybody sits in a mine cart, but only there. */
    private void seesCarts(TestPlayer java) throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, CablePond.ON_BEDROCK)) {
            goTo(guest);
            goTo(java);
            BaseChecks.patiently(() -> carts(guest) == 4, "not all mine carts");
            isTrue(carts(java) == 0, "mine carts on Java");
            board(guest);
            java.act(() -> {
                Entity seat = guest.player().getVehicle();
                isTrue(
                        seat.getPassengers().stream().anyMatch(Minecart.class::isInstance),
                        "a seat without a mine cart");
                return null;
            });
            leave(guest);
            standsOnPlatform(guest, "on Bedrock");
        }
    }

    private long carts(TestPlayer guest) throws Exception {
        List<Entity> parts = this.pond.parts();
        return guest.act(() -> parts.stream()
                .filter(Minecart.class::isInstance)
                .filter(guest.player()::canSee)
                .count());
    }

    /** A tap on a phone may hit the cart instead of the box around the gondola. */
    private void hitsCarts(TestPlayer first, TestPlayer second) throws Exception {
        goTo(first);
        goTo(second);
        List<Minecart> carts = this.pond.parts().stream()
                .filter(Minecart.class::isInstance)
                .map(Minecart.class::cast)
                .toList();
        first.act(() -> {
            // As on Bedrock: a click on what one does not see does not count since Paper 26.3
            for (Minecart cart : carts) {
                first.player().showEntity(this.server, cart);
                second.player().showEntity(this.server, cart);
            }
            Location here = first.player().getLocation();
            first.rightClick(Collections.min(
                    carts,
                    Comparator.comparingDouble(cart -> cart.getLocation().distanceSquared(here))));
            isTrue(
                    first.player().getVehicle() instanceof Pig,
                    "waiting: in " + first.player().getVehicle());
            isTrue(!carts.getLast().addPassenger(second.player()), "waiting: a cart takes somebody");
            return null;
        });
        isOverThePond();
        Minecart cart = first.act(() -> {
            second.player().setGameMode(GameMode.CREATIVE);
            return carts.stream()
                    .filter(free -> free.getVehicle().getPassengers().size() == 1)
                    .findFirst()
                    .orElseThrow();
        });
        Location beside = first.act(cart::getLocation);
        second.teleport(beside);
        first.act(() -> {
            second.rightClick(cart);
            isTrue(
                    second.player().getVehicle() == null,
                    "moving: in " + second.player().getVehicle());
            isTrue(!cart.addPassenger(second.player()), "moving: a cart takes somebody");
            second.player().attack(cart);
            DamageSource arrow = DamageSource.builder(DamageType.ARROW).build();
            isTrue(!new VehicleDamageEvent(cart, arrow, null, 100).callEvent(), "a cart can be damaged");
            isTrue(cart.isValid() && second.player().getVehicle() == null, "moving: hit the cart");
            second.player().setGameMode(GameMode.SURVIVAL);
            return null;
        });
        standsOnPlatform(first, "after a click on a cart");
    }

    /** The gondola would give them away. */
    private void isHidden(TestPlayer guest) throws Exception {
        CableStation from = side();
        goTo(guest);
        Interaction box = this.pond.box();
        this.pond.hide(guest.act(() -> guest.player().getName()));
        guest.act(() -> {
            guest.rightClick(box);
            return null;
        });
        isTrue(!isRiding(guest), "an invisible player rides");
        guest.act(() -> {
            guest.rightClick(this.pond.place(from.other().bell()).getBlock());
            return null;
        });
        Thread.sleep(3000);
        this.pond.waitsAt(from);
        this.pond.hide("");
    }

    /** Off and on again at once: the town tells of itself once more. */
    private void isSwitchedQuickly(TestPlayer guest) throws Exception {
        CableStation from = side();
        boardAndGo(guest);
        guest.act(() -> {
            this.pond.enable(false);
            this.pond.enable(true);
            this.pond.cars().open(this.pond.town());
            return null;
        });
        Thread.sleep(500);
        isTrue(isRiding(guest), "thrown out");
        standsOnPlatform(guest, "after switching the town off and on");
        // It still comes when somebody calls
        this.pond.call(from.bell());
        this.pond.waitsAt(from);
    }

    private void changesTheirMind(TestPlayer guest) throws Exception {
        CableStation from = side();
        board(guest);
        leave(guest);
        standsOnPlatform(guest, "before the ride");
        Thread.sleep(5000);
        this.pond.waitsAt(from);
    }

    private void leave(TestPlayer guest) throws Exception {
        guest.act(() -> guest.player().leaveVehicle());
    }

    private void getsOutOnTheWay(TestPlayer guest) throws Exception {
        CableStation from = side();
        boardAndGo(guest);
        leave(guest);
        standsOnPlatform(guest, "after getting out over the pond");
        this.pond.waitsAt(from.other());
    }

    private void losesTheGondola(TestPlayer guest) throws Exception {
        CableStation from = side();
        boardAndGo(guest);
        Pig carrier = this.pond.carrier();
        guest.act(() -> {
            carrier.remove();
            return null;
        });
        standsOnPlatform(guest, "after the gondola was removed");
        // Where it wanted to go
        this.pond.waitsAt(from.other());
    }

    private void losesTheSeat(TestPlayer guest) throws Exception {
        CableStation from = side();
        boardAndGo(guest);
        Entity seat = guest.act(() -> guest.player().getVehicle());
        guest.act(() -> {
            seat.remove();
            return null;
        });
        standsOnPlatform(guest, "after the seat was removed");
        this.pond.waitsAt(from.other());
    }

    private void switchedOff(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        this.pond.enable(false);
        standsOnPlatform(guest, "after switching the town off");
        BaseChecks.patiently(() -> this.pond.parts().isEmpty(), "something stays");
        this.pond.enable(true);
        BaseChecks.patiently(this.pond::isThere, "it does not come again");
    }

    /** What the plugin does when the server stops. */
    private void stops(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        guest.act(() -> {
            this.pond.cars().close();
            isTrue(guest.player().getVehicle() == null, "still in it");
            return null;
        });
        isTrue(isOnPlatform(guest), "not on a platform at the stop: " + describe(guest));
        BaseChecks.patiently(this.pond::isThere, "it does not come again");
    }

    private void isTeleported(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        Location away = this.pond.place(new BlockPos(0, 100, 0));
        // As our plugins do it: Folia moves nobody who rides something
        CompletableFuture<Boolean> arrived = guest.act(() -> {
            guest.player().leaveVehicle();
            return guest.player().teleportAsync(away);
        });
        isTrue(ServerTestPlugin.await(arrived), "no teleport out of the gondola");
        Thread.sleep(1000);
        double height = this.pond.offset(guest.act(guest::player)).getY();
        isTrue(height > 50, "taken back from a teleport, at " + height);
        BaseChecks.patiently(this.pond::isThere, "it does not arrive");
    }

    private void quits(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        guest.quit();
        isTrue(this.pond.parts().size() > 10, "the gondola left with the player");
        this.pond.load(true);
        guest.join();
        standsOnPlatform(guest, "after coming back");
        guest.act(() -> {
            isTrue(
                    guest.player().getPersistentDataContainer().getKeys().stream()
                            .noneMatch(key -> key.getKey().equals("cable_car_exit")),
                    "the exit is still remembered");
            return null;
        });
    }

    private void dies(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        guest.act(() -> {
            guest.player().setInvulnerable(false);
            return null;
        });
        guest.die();
        isTrue(guest.act(() -> guest.player().getVehicle()) == null, "the dead ride on");
        guest.respawn();
        Thread.sleep(1000);
        isTrue(!isOnPlatform(guest), "at the pond instead of the spawn");
        BaseChecks.patiently(
                () -> {
                    List<Pig> seats = this.pond.seats().toList();
                    return this.server.at(
                            this.pond.carrier().getLocation(),
                            () -> seats.stream()
                                    .allMatch(seat -> seat.getPassengers().size() == 1));
                },
                "seat taken");
    }
}
