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
import de.datenente.cyberente.space.missions.Mission;
import de.datenente.cyberente.space.missions.MissionResult;
import de.datenente.cyberente.space.missions.Missions;
import java.util.concurrent.Callable;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Somebody new learns of the duck town through a mission: he brings bread and finds it. */
final class TownDiscoveryChecks {

    private static final String SWITCH = "base_discovery";
    private static final String TOWN = "quakenburg";
    private static final int BREAD = 8;

    private final SpaceServerTest server;
    private final Callable<World> earth;
    private final BaseMenuChecks.Place arrival;
    private final Missions missions = JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions();

    /** @param arrival in the town */
    TownDiscoveryChecks(SpaceServerTest server, Callable<World> earth, BaseMenuChecks.Place arrival) {
        this.server = server;
        this.earth = earth;
        this.arrival = arrival;
    }

    void run() {
        this.server.check("a mission with bread leads somebody new to the town", () -> {
            if (!ServerTestPlugin.DATABASE) return;
            this.server.space("enable " + SWITCH);
            this.server.space("enable missions");
            try {
                begins();
                try (TestPlayer guest = TestPlayer.joined(this.server, "DuckNew")) {
                    guest.teleport(this.earth.call());
                    brings(guest);
                }
            } finally {
                this.server.space("disable missions");
                this.server.space("disable " + SWITCH);
            }
            try (TestPlayer guest = TestPlayer.joined(this.server, "DuckOff")) {
                eventually(() -> knows(guest), "still hidden although it is switched off");
            }
        });
    }

    private void brings(TestPlayer guest) throws Exception {
        guest.act(() -> {
            guest.player().setGameMode(GameMode.SURVIVAL);
            return true;
        });
        isTrue(!knows(guest), "he knows the town already");
        DiscoveryChecks.says(guest, "town", "kennt niemand");
        Mission mission = this.missions.find("explore_" + TOWN).orElseThrow();
        eventually(() -> mission.task().isOpen(), "the mission is closed");
        eventually(
                () -> await(this.missions.give(guest.id(), mission)) == MissionResult.DONE
                        || this.missions.tracked(guest.id()).isPresent(),
                "it is not accepted");
        eventually(() -> this.missions.tracked(guest.id()).isPresent(), "it is not tracked");

        guest.teleport(this.arrival.find());
        eventually(() -> knows(guest), "he does not find the town");
        // The mission has looked at him in the meantime
        Thread.sleep(3000);
        isTrue(missing(guest, mission) == 1, "it counts without bread");
        ItemStack bread = ItemStack.of(Material.BREAD, BREAD + 1);
        guest.act(() -> guest.player().getInventory().addItem(bread));
        eventually(() -> missing(guest, mission) == 0, "it does not count with bread");
        int left = guest.act(() -> guest.count(ItemStack.of(Material.BREAD)));
        isTrue(left == 1, "bread left: " + left);
    }

    /** What he still has to do; nothing if he has done it. */
    private int missing(TestPlayer guest, Mission mission) {
        return this.missions.accepted(guest.id()).stream()
                .filter(now -> now.mission().id().equals(mission.id()))
                .mapToInt(now -> now.missing())
                .sum();
    }

    /** From then on somebody new does not know the town. */
    private void begins() throws Exception {
        for (int i = 0; i < 20; i++) {
            try (TestPlayer stranger = TestPlayer.joined(this.server, "DuckWait" + i)) {
                Thread.sleep(3000);
                if (!knows(stranger)) return;
            }
        }
        throw new AssertionError("everybody still knows the town");
    }

    private static boolean knows(TestPlayer guest) throws Exception {
        return DiscoveryChecks.suggested(guest, "bases ").contains(TOWN);
    }
}
