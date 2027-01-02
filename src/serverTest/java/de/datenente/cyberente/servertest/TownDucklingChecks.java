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

import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.cable.CableStation;
import de.datenente.cyberente.space.town.inventions.Invention;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/** The gondola of the finished town, with a player who has a wind-up duckling. */
final class TownDucklingChecks {

    private final SpaceServerTest server;
    private final Location middle;

    /** @param middle of the town, on its ground */
    TownDucklingChecks(SpaceServerTest server, World earth, int[] middle) {
        this.server = server;
        this.middle = new Location(earth, middle[0], middle[1], middle[2]);
    }

    private Location ledge(CableStation station) {
        BlockPos gate = new BlockPos(station.alongLedge(2), CableStation.PLATFORM + 1, CableStation.MIDDLE - 3);
        return this.middle.clone().add(gate.x() + 0.5, gate.y(), gate.z() + 0.5);
    }

    void run() throws Exception {
        try (TestPlayer guest = TestPlayer.joined(this.server, "DuckRider")) {
            CableStation from = board(guest);
            eventually(() -> distance(guest) < 1.5, "the duckling does not get in");
            isTrue(guest.act(() -> !duckling(guest).hasGravity()), "it falls through the floor");
            double start = guest.act(() -> guest.player().getLocation().getX());
            BaseChecks.patiently(
                    () -> Math.abs(guest.act(() -> guest.player().getLocation().getX()) - start) > 6, "it waits");
            isTrue(distance(guest) < 2, "it stays behind");
            BaseChecks.patiently(() -> guest.act(() -> guest.player().getVehicle()) == null, "still in it");
            Location exit = ledge(from.other());
            eventually(
                    () -> guest.act(() -> guest.player().getLocation().distance(exit)) < 3,
                    "not on the ledge of the other side");
            eventually(() -> distance(guest) < 4, "the duckling does not get out");
            isTrue(guest.act(() -> duckling(guest).hasGravity()), "it floats");
        }
    }

    /** From the ledge, with a click over the gate. */
    private CableStation board(TestPlayer guest) throws Exception {
        guest.teleport(ledge(CableStation.WEST));
        guest.act(() -> {
            Player player = guest.player();
            player.getInventory().setItemInMainHand(BatteryChecks.give(Invention.WIND_UP_DUCKLING.id()));
            new PlayerInteractEvent(
                            player,
                            Action.RIGHT_CLICK_AIR,
                            player.getInventory().getItemInMainHand(),
                            null,
                            BlockFace.SELF,
                            EquipmentSlot.HAND)
                    .callEvent();
            return true;
        });
        eventually(() -> guest.act(() -> !ducklings(guest).isEmpty()), "no duckling");
        // It may hang on the other side from the checks before
        for (CableStation station : CableStation.values()) {
            guest.teleport(ledge(station));
            Thread.sleep(3000);
            List<Interaction> boxes = guest.act(() -> boxes(guest));
            if (boxes.isEmpty()) continue;
            guest.act(() -> {
                guest.rightClick(boxes.getFirst());
                return true;
            });
            eventually(() -> guest.act(() -> guest.player().getVehicle()) != null, "nobody gets in");
            return station;
        }
        throw new AssertionError("no gondola waits");
    }

    private static List<Interaction> boxes(TestPlayer guest) {
        return guest.player().getLocation().getNearbyEntitiesByType(Interaction.class, 4, 2).stream()
                .filter(box -> box.getPersistentDataContainer().has(TownFixtures.MARK))
                .toList();
    }

    /** He has no pack, so he sees a chick. The nearest comes first: families of the town walk below the cable. */
    private static List<Chicken> ducklings(TestPlayer guest) {
        Player player = guest.player();
        return player.getLocation().getNearbyEntitiesByType(Chicken.class, 16).stream()
                .filter(chick -> !chick.isAdult() && player.canSee(chick) && !chick.isInvisible())
                .sorted(Comparator.comparingDouble(
                        chick -> chick.getLocation().distanceSquared(player.getLocation())))
                .toList();
    }

    private static Chicken duckling(TestPlayer guest) {
        return ducklings(guest).getFirst();
    }

    private static double distance(TestPlayer guest) throws Exception {
        return guest.act(() -> {
            List<Chicken> near = ducklings(guest);
            return near.isEmpty()
                    ? Double.MAX_VALUE
                    : near.getFirst().getLocation().distance(guest.player().getLocation());
        });
    }
}
