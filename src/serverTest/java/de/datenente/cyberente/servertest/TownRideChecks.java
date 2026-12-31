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
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Real players in the gondola of {@link TownCableChecks}. Paper only, as Folia has no real players without a client. */
final class TownRideChecks {

    private final SpaceServerTest server;
    private final TownCableChecks pond;

    TownRideChecks(SpaceServerTest server, TownCableChecks pond) {
        this.server = server;
        this.pond = pond;
    }

    void run() throws Exception {
        try (TestPlayer first = TestPlayer.joined(this.server, "CableFirst");
                TestPlayer second = TestPlayer.joined(this.server, "CableSecond")) {
            ride(first, second);
            // It is in the east now
            seesCarts(first);
            changesTheirMind(first);
            getsOutOnTheWay(first);
            losesTheGondola(first);
            switchedOff(first);
            stops(first);
            isTeleported(first);
            quits(first);
            dies(first);
        }
        BaseChecks.patiently(this.pond::isThere, "no gondola after all this");
    }

    // region What they do
    /** Next to the gondola, wherever it waits. */
    private void goTo(TestPlayer guest) throws Exception {
        BaseChecks.patiently(this.pond::isThere, "no gondola to get in");
        CableStation station = this.pond.offset(this.pond.carrier()).getX() < 0 ? CableStation.WEST : CableStation.EAST;
        guest.teleport(this.pond.place(station.bell().up(0)).add(0.5, 0, -0.5));
    }

    private void board(TestPlayer guest) throws Exception {
        goTo(guest);
        Interaction box = this.pond.box();
        this.server.onServer(() -> {
            guest.rightClick(box);
            return null;
        });
        isTrue(isRiding(guest), "not in the gondola");
    }

    private boolean isRiding(TestPlayer guest) throws Exception {
        return this.server.onServer(() -> guest.player().getVehicle() instanceof Pig);
    }

    /** Over the middle of the pond. */
    private void boardAndGo(TestPlayer guest) throws Exception {
        board(guest);
        isOverThePond();
        isTrue(isRiding(guest), "lost on the way");
        // The seat takes the player along
        double away =
                this.pond.offset(this.server.onServer(guest::player)).distance(this.pond.offset(this.pond.carrier()));
        isTrue(away < 2.5, away + " from the gondola");
    }

    private void isOverThePond() throws Exception {
        Pig carrier = this.pond.carrier();
        BaseChecks.patiently(() -> Math.abs(this.pond.offset(carrier).getX()) < 4, "it does not go");
    }

    /** On the floor of one of the platforms, with nothing in the way. */
    private boolean isOnPlatform(TestPlayer guest) throws Exception {
        return this.server.onServer(() -> {
            Player player = guest.player();
            Location feet = player.getLocation();
            BlockPos west = CableStation.WEST.bell();
            Vector from = feet.toVector().subtract(this.pond.place(west).toVector());
            double toEast = CableStation.EAST.tower() - CableStation.WEST.tower();
            boolean isWest = from.getX() > -1 && from.getX() < 1;
            boolean isEast = from.getX() > toEast - 1 && from.getX() < toEast + 1;
            return player.getVehicle() == null
                    && (isWest || isEast)
                    && Math.abs(from.getY()) < 0.1
                    && from.getZ() > -1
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
            return this.server.onServer(() -> guest.player().getLocation().toVector() + " in "
                            + guest.player().getVehicle())
                    + ", middle " + this.pond.place(new BlockPos(0, 0, 0)).toVector();
        } catch (Exception e) {
            return e.toString();
        }
    }
    // endregion

    private void ride(TestPlayer first, TestPlayer second) throws Exception {
        goTo(first);
        goTo(second);
        Interaction box = this.pond.box();
        this.server.onServer(() -> {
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
        this.pond.waitsAt(TownCableChecks.EAST);
        boolean isEast = this.pond.offset(this.server.onServer(first::player)).getX() > 0;
        isTrue(isEast, "back where the ride began");
    }

    /** Bedrock shows no block displays: there everybody sits in a mine cart, but only there. */
    private void seesCarts(TestPlayer java) throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, TownCableChecks.ON_BEDROCK)) {
            goTo(guest);
            goTo(java);
            BaseChecks.patiently(() -> carts(guest) == 4, "not all mine carts");
            isTrue(carts(java) == 0, "mine carts on Java");
            board(guest);
            this.server.onServer(() -> {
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
        return this.server.onServer(() -> parts.stream()
                .filter(Minecart.class::isInstance)
                .filter(guest.player()::canSee)
                .count());
    }

    private void changesTheirMind(TestPlayer guest) throws Exception {
        board(guest);
        leave(guest);
        standsOnPlatform(guest, "before the ride");
        Thread.sleep(5000);
        this.pond.waitsAt(TownCableChecks.EAST);
    }

    private void leave(TestPlayer guest) throws Exception {
        this.server.onServer(() -> guest.player().leaveVehicle());
    }

    private void getsOutOnTheWay(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        leave(guest);
        standsOnPlatform(guest, "after getting out over the pond");
        this.pond.waitsAt(TownCableChecks.WEST);
    }

    private void losesTheGondola(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        Pig carrier = this.pond.carrier();
        this.server.onServer(() -> {
            carrier.remove();
            return null;
        });
        standsOnPlatform(guest, "after the gondola was removed");
        // Where it wanted to go
        this.pond.waitsAt(TownCableChecks.EAST);
        boardAndGo(guest);
        Entity seat = this.server.onServer(() -> guest.player().getVehicle());
        this.server.onServer(() -> {
            seat.remove();
            return null;
        });
        standsOnPlatform(guest, "after the seat was removed");
        this.pond.waitsAt(TownCableChecks.WEST);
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
        this.server.onServer(() -> {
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
        guest.teleport(away);
        Thread.sleep(1000);
        double height = this.pond.offset(this.server.onServer(guest::player)).getY();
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
        this.server.onServer(() -> {
            isTrue(
                    guest.player().getPersistentDataContainer().getKeys().stream()
                            .noneMatch(key -> key.getKey().equals("cable_car_exit")),
                    "the exit is still remembered");
            return null;
        });
    }

    private void dies(TestPlayer guest) throws Exception {
        boardAndGo(guest);
        this.server.onServer(() -> {
            guest.player().setInvulnerable(false);
            return null;
        });
        guest.die();
        isTrue(this.server.onServer(() -> guest.player().getVehicle()) == null, "the dead ride on");
        guest.respawn();
        Thread.sleep(1000);
        isTrue(!isOnPlatform(guest), "at the pond instead of the spawn");
        BaseChecks.patiently(
                () -> this.pond.seats().allMatch(seat -> seat.getPassengers().size() == 1), "seat taken");
    }
}
