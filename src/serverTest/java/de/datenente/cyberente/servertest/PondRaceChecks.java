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

import static de.datenente.cyberente.servertest.ServerTestPlugin.await;
import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.race.room.WaitingRoom;
import de.datenente.cyberente.space.race.track.Gate;
import de.datenente.cyberente.space.race.track.Point;
import de.datenente.cyberente.space.race.track.Spot;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.town.build.TownBlueprint;
import de.datenente.cyberente.space.town.pond.PondPlace;
import de.datenente.cyberente.space.town.pond.PondSettings;
import io.papermc.paper.entity.TeleportFlag;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Pig;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;

/** The duck boats on the pond: the one a mission lends, and a race of two players. */
final class PondRaceChecks {

    private static final String COMMAND = "/bases quakenburg race";

    private final SpaceServerTest server;
    private final World earth;
    private final PondPlace pond;

    /** @param middle of the town, on its ground */
    PondRaceChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.earth = earth;
        this.pond = PondPlace.of(new TownPlace(
                        earth.getUID(),
                        new BlockPos(middle[0], middle[1], middle[2]),
                        TownBlueprint.create().layout()))
                .orElseThrow();
    }

    // region Mission
    /** Gets into the boat that appears beside the jetty and drives one lap. */
    void lap(TestPlayer guest, Location jetty) throws Exception {
        eventually(() -> !hitboxes(jetty).isEmpty(), "no boat");
        // Long enough to reach the ground if it sinks
        Thread.sleep(2000);
        double surface = jetty.getY() - 1;
        guest.forgetPackets();
        Interaction box = hitboxes(jetty).getFirst();
        guest.act(() -> {
            guest.rightClick(box);
            return true;
        });
        eventually(() -> guest.act(() -> seat(guest)) instanceof Pig, "nobody gets in");
        Entity boat = guest.act(() -> seat(guest));
        isTrue(guest.act(() -> boat.getLocation().getY()) > surface, "it sinks");
        isTrue(guest.act(() -> !boat.isPersistent()), "it is saved");
        eventually(() -> guest.act(() -> arrows(guest)) == 1, "no arrow in front of the eyes");
        drive(guest);
        eventually(() -> guest.act(guest::titles).contains("Geschafft"), "no title");
        eventually(() -> guest.act(() -> seat(guest)) == null, "still in it");
        eventually(() -> guest.act(() -> guest.player().getLocation().distance(jetty)) < 3, "not back at the jetty");
        eventually(() -> hitboxes(jetty).isEmpty(), "the boat stays");
    }

    private List<Interaction> hitboxes(Location place) throws Exception {
        return this.server.at(
                place,
                () -> place.getNearbyEntitiesByType(Interaction.class, 5, 3, 5).stream()
                        // The biscuit is there as well
                        .filter(box -> !box.getPersistentDataContainer().has(TownFixtures.MARK))
                        .toList());
    }

    private static Entity seat(TestPlayer guest) {
        return guest.player().getVehicle();
    }

    private static long arrows(TestPlayer guest) {
        return Objects.requireNonNull(seat(guest)).getPassengers().stream()
                .filter(rider -> rider instanceof TextDisplay && guest.player().canSee(rider))
                .count();
    }

    /** Through all gates in one go: faster than any boat, but the way is the same. */
    private void drive(TestPlayer guest) throws Exception {
        List<Gate> gates = new ArrayList<>(this.pond.course().track().gates());
        gates.add(gates.getFirst());
        for (Gate gate : gates) {
            for (double side : new double[] {-1.5, 1.5}) move(guest, gate.spot(), side);
        }
    }

    private void move(TestPlayer guest, Spot gate, double ahead) throws Exception {
        Point point = gate.at().ahead(gate.heading(), ahead, 0);
        Location place = this.pond.place(this.earth, new Spot(point, gate.y(), gate.heading()));
        Entity boat = guest.act(() -> seat(guest));
        // After the finish they are on the jetty
        if (boat == null) return;
        isTrue(
                await(guest.act(() ->
                        boat.teleportAsync(place, TeleportCause.PLUGIN, TeleportFlag.EntityState.RETAIN_PASSENGERS))),
                "stuck at " + place.toVector());
        // It looks where it is on every tick
        Thread.sleep(200);
    }
    // endregion

    // region Race
    void race() throws Exception {
        Location street = this.pond.place(this.earth, new Spot(new Point(0, 9), 1, 0));
        WaitingRoom<PondSettings> waiting = waitingRoom();
        try (TestPlayer host = TestPlayer.joined(this.server, "PondHost");
                TestPlayer guest = TestPlayer.joined(this.server, "PondGuest")) {
            host.teleport(street);
            guest.teleport(street);
            PondSettings settings = new PondSettings(this.pond, 1, 0, true);
            host.act(() -> {
                waiting.open(host.player(), settings);
                return true;
            });
            guest.act(() -> guest.player().performCommand(COMMAND.substring(1) + " join PondHost"));
            eventually(
                    () -> waiting.rooms().of(host.id()).orElseThrow().members().size() == 2, "nobody comes along");
            host.forgetPackets();
            guest.forgetPackets();
            host.act(() -> {
                waiting.start(host.player());
                return true;
            });
            for (TestPlayer player : List.of(host, guest)) {
                BaseChecks.patiently(() -> player.act(() -> seat(player)) instanceof Pig, "no boat for the race");
            }
            BaseChecks.patiently(() -> host.act(host::titles).contains("LOS!"), "no start");
            drive(host);
            eventually(() -> host.act(host::titles).contains("Gewonnen!"), "nobody has won");
            guest.act(() -> guest.player().performCommand(COMMAND.substring(1) + " leave"));
            for (TestPlayer player : List.of(guest, host)) {
                BaseChecks.patiently(
                        () -> player.act(() -> seat(player) == null
                                && player.player().getLocation().distance(street) < 3),
                        "not back where they were");
            }
            eventually(() -> host.act(host::chat).contains("1. PondHost"), "no result");
        }
    }

    /** The one of the pond: there is another for the cars. */
    @SuppressWarnings("unchecked")
    private static WaitingRoom<PondSettings> waitingRoom() throws Exception {
        Field command = WaitingRoom.class.getDeclaredField("command");
        command.setAccessible(true);
        for (RegisteredListener registered :
                HandlerList.getRegisteredListeners(JavaPlugin.getPlugin(CyberEnteSpace.class))) {
            if (registered.getListener() instanceof WaitingRoom<?> room && COMMAND.equals(command.get(room))) {
                return (WaitingRoom<PondSettings>) room;
            }
        }
        throw new AssertionError("no waiting room for the pond");
    }
    // endregion
}
