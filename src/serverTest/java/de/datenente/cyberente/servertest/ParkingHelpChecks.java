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

import de.datenente.cyberente.space.lobby.LobbyGenerator;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Marker;
import org.bukkit.persistence.PersistentDataType;

/** Somebody flies a ship by hand, is offered a free place and lands there with one key. */
final class ParkingHelpChecks {

    private static final NamespacedKey SHIP = new NamespacedKey("cyberente", "ship");
    private static final String SCOUT = "ship_scout";

    private static final String ACTION_BAR = "ClientboundSetActionBarTextPacket";
    private static final String TO_PAD = "zum Landeplatz";
    private static final String TO_GROUND = "hier landen";
    private static final String LANDING = "Landet von selbst";

    /** The key for the last picture in the bar. */
    private static final int OFFER = 7;

    /** Until there has to be an offer: a while after the start, and then it looks once a second. */
    private static final long OFFER_MILLIS = 7000;

    /** Half the width of the ground that is laid out. */
    private static final int FLOOR = 14;

    private enum Key {
        NONE,
        FORWARD,
        UP
    }

    /** What the pilot does high above the place where the ship stood. */
    private interface Flight {

        void fly(TestPlayer pilot) throws Exception;
    }

    private final SpaceServerTest server;

    ParkingHelpChecks(SpaceServerTest server) {
        this.server = server;
    }

    /** @param lobby a station with nothing on its docks */
    void run(World lobby) {
        Location dock = LobbyGenerator.docks(lobby).getFirst();
        World main = this.server.getServer().getWorlds().getFirst();
        this.server.check(
                "a pilot is offered a free landing pad, and lands there only after the key",
                () -> flies(false, dock, pilot -> landsOnPad(pilot, dock)));
        this.server.check(
                "on Bedrock a tap on the picture lands the ship",
                () -> flies(true, dock, pilot -> {
                    isOffered(pilot, TO_PAD);
                    isTrue(bar(pilot).contains("Bild 8 antippen"), "the hint names a key of Java: " + bar(pilot));
                    takesOffer(pilot);
                    landed(pilot, List.of(dock));
                }));
        this.server.check(
                "a pad that was just taken leads to the next one",
                () -> flies(false, dock, pilot -> {
                    isOffered(pilot, TO_PAD);
                    pilot.act(() -> spawnShip(dock));
                    takesOffer(pilot);
                    List<Location> docks = LobbyGenerator.docks(lobby);
                    landed(pilot, docks.subList(1, docks.size()));
                }));
        this.server.check(
                "a flight key gives the ship and the pad back at once",
                () -> flies(false, dock, pilot -> {
                    isOffered(pilot, TO_PAD);
                    breaksOff(pilot);
                }));
        Location meadow = new Location(main, 1688.5, 200, 1688.5);
        this.server.check(
                "without a pad the ship lands on the ground below",
                () -> flies(false, meadow, pilot -> {
                    isOffered(pilot, TO_GROUND);
                    takesOffer(pilot);
                    landed(pilot, List.of(meadow));
                }));
        this.server.check("nobody is offered ground where nobody may build", () -> {
            isTrue(Bukkit.getSpawnRadius() > 0, "the spawn is not protected");
            Location spawn = this.server.onServer(main::getSpawnLocation);
            Location place = new Location(main, spawn.getBlockX() + 0.5, 240, spawn.getBlockZ() + 0.5);
            flies(false, place, pilot -> isNotOffered(pilot));
        });
    }

    // region Flights
    private void flies(boolean bedrock, Location start, Flight flight) throws Exception {
        boolean onDock = LobbyGenerator.isLobby(start.getWorld());
        try (TestPlayer pilot = bedrock
                ? TestPlayer.onBedrock(this.server, "ParkBedrock")
                : TestPlayer.joined(this.server, "ParkJava")) {
            pilot.teleport(start);
            this.server.space("disable ships");
            pilot.act(() -> {
                if (!onDock) layFloor(start, Material.STONE);
                return spawnShip(start);
            });
            this.server.space("enable ships");
            eventually(() -> this.server.seats(start) == 1, "no ship");
            try {
                takesOff(pilot, start);
                flight.fly(pilot);
            } finally {
                pilot.act(() -> {
                    press(pilot, Key.NONE);
                    pilot.player().leaveVehicle();
                    removeShips(pilot.player().getLocation());
                    return true;
                });
                this.server.at(start, () -> {
                    removeShips(start);
                    if (!onDock) layFloor(start, Material.AIR);
                    return true;
                });
            }
        }
    }

    private void takesOff(TestPlayer pilot, Location start) throws Exception {
        // It can be clicked as soon as it has stood still for a moment
        eventually(
                () -> this.server.at(
                        start,
                        () -> !start.getNearbyEntitiesByType(Interaction.class, 4)
                                .isEmpty()),
                "nothing to click");
        pilot.act(() -> {
            pilot.rightClick(BedrockTapChecks.hitbox(start));
            return true;
        });
        eventually(() -> pilot.act(() -> pilot.player().isInsideVehicle()), "he is not in the ship");
        holds(pilot, Key.UP, () -> place(pilot).getY() > start.getY() + 10, "it does not rise");
    }

    private void landsOnPad(TestPlayer pilot, Location dock) throws Exception {
        holds(pilot, Key.FORWARD, () -> aside(place(pilot), dock) > 3, "it does not fly");
        isOffered(pilot, TO_PAD);
        forget(pilot);
        double height = place(pilot).getY();
        Thread.sleep(3000);
        List<String> lines = bars(pilot);
        isTrue(lines.size() > 5 && lines.stream().allMatch(line -> line.contains(TO_PAD)), "it flickers: " + lines);
        isTrue(Math.abs(place(pilot).getY() - height) < 0.1, "it sinks although nobody confirmed it");
        takesOffer(pilot);
        landed(pilot, List.of(dock));
    }

    private void breaksOff(TestPlayer pilot) throws Exception {
        takesOffer(pilot);
        eventually(() -> bar(pilot).contains(LANDING), "it does not land");
        double low = place(pilot).getY();
        forget(pilot);
        holds(pilot, Key.UP, () -> place(pilot).getY() > low + 3, "the ship does not listen");
        eventually(() -> bar(pilot).contains("km/h"), "no speed");
        Thread.sleep(3000);
        isTrue(place(pilot).getY() > low + 2, "it lands nevertheless");
        isTrue(!bar(pilot).contains(LANDING), "it still says that it lands");
    }

    private void isNotOffered(TestPlayer pilot) throws Exception {
        Thread.sleep(OFFER_MILLIS);
        isTrue(bar(pilot).contains("km/h"), "no speed and height");
        isTrue(!bar(pilot).contains(TO_GROUND), "ground is offered");
        double height = place(pilot).getY();
        press(pilot);
        Thread.sleep(2000);
        isTrue(Math.abs(place(pilot).getY() - height) < 0.1, "it lands there");
    }
    // endregion

    // region What he sees and does
    private void isOffered(TestPlayer pilot, String hint) throws Exception {
        forget(pilot);
        try {
            eventually(() -> bar(pilot).contains(hint), "");
        } catch (AssertionError missing) {
            List<String> last = bars(pilot).reversed();
            throw new AssertionError("no \"" + hint + "\" at " + place(pilot) + " but "
                    + last.stream().limit(2).toList());
        }
    }

    private void takesOffer(TestPlayer pilot) throws Exception {
        forget(pilot);
        press(pilot);
    }

    private static void press(TestPlayer pilot) throws Exception {
        pilot.act(() -> {
            TestPlayer.call(
                    pilot.listener(),
                    "handleSetCarriedItem",
                    TestPlayer.create("net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket", OFFER));
            return true;
        });
    }

    /** Stands on one of these, with him in it, and says so. */
    private static void landed(TestPlayer pilot, List<Location> places) throws Exception {
        try {
            eventually(() -> pilot.act(() -> pilot.chat()).contains("Gelandet"), "");
        } catch (AssertionError late) {
            throw new AssertionError("not landed but at " + place(pilot) + ", the bar says " + bar(pilot));
        }
        Location place = place(pilot);
        isTrue(
                places.stream()
                        .anyMatch(spot -> aside(place, spot) < 0.5 && Math.abs(place.getY() - spot.getY()) < 0.5),
                "landed at " + place);
        isTrue(pilot.act(() -> pilot.player().isInsideVehicle()), "he was thrown out");
    }

    private interface Goal {

        boolean isReached() throws Exception;
    }

    private static void holds(TestPlayer pilot, Key key, Goal goal, String otherwise) throws Exception {
        pilot.act(() -> press(pilot, key));
        try {
            eventually(goal::isReached, otherwise);
        } finally {
            pilot.act(() -> press(pilot, Key.NONE));
        }
        // It still slows down
        Thread.sleep(1000);
    }

    /** On his thread. */
    private static boolean press(TestPlayer pilot, Key key) throws ReflectiveOperationException {
        Object keys = TestPlayer.create(
                "net.minecraft.world.entity.player.Input",
                key == Key.FORWARD,
                false,
                false,
                false,
                key == Key.UP,
                false,
                false);
        TestPlayer.call(
                pilot.listener(),
                "handlePlayerInput",
                TestPlayer.create("net.minecraft.network.protocol.game.ServerboundPlayerInputPacket", keys));
        return true;
    }

    /** Holds the key up, or lets go of all. On his thread. */
    static boolean rises(TestPlayer pilot, boolean isHeld) throws ReflectiveOperationException {
        return press(pilot, isHeld ? Key.UP : Key.NONE);
    }

    private static void forget(TestPlayer pilot) throws Exception {
        pilot.act(() -> {
            pilot.forgetPackets();
            return true;
        });
    }

    /** Everything above his hotbar since then, a line each. */
    private static String bar(TestPlayer pilot) throws Exception {
        return String.join("\n", bars(pilot));
    }

    private static List<String> bars(TestPlayer pilot) throws Exception {
        return pilot.act(() -> {
            List<String> lines = new ArrayList<>();
            for (Object sent : pilot.packets().toList()) {
                if (!sent.getClass().getSimpleName().equals(ACTION_BAR)) continue;
                lines.add((String) TestPlayer.call(TestPlayer.call(sent, "text"), "getString"));
            }
            return lines;
        });
    }
    // endregion

    // region Ships and ground
    /** Where his ship is. */
    private static Location place(TestPlayer pilot) throws Exception {
        return pilot.act(() -> {
            Entity seat = pilot.player().getVehicle();
            if (seat == null) throw new AssertionError("he is not in the ship any more");
            return seat.getLocation();
        });
    }

    private static double aside(Location one, Location other) {
        return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
    }

    private static Marker spawnShip(Location place) {
        return place.getWorld()
                .spawn(
                        place,
                        Marker.class,
                        marker -> marker.getPersistentDataContainer().set(SHIP, PersistentDataType.STRING, SCOUT));
    }

    private static void removeShips(Location place) {
        List<Marker> roots = new ArrayList<>(place.getNearbyEntitiesByType(Marker.class, 20));
        roots.removeIf(root -> !root.getPersistentDataContainer().has(SHIP));
        roots.forEach(Entity::remove);
    }

    private static void layFloor(Location place, Material type) {
        for (int x = -FLOOR; x <= FLOOR; x++) {
            for (int z = -FLOOR; z <= FLOOR; z++) {
                place.getBlock().getRelative(x, -1, z).setType(type);
            }
        }
    }
    // endregion
}
