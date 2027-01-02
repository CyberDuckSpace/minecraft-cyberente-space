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

import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.clicker.QuackClicker;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Location;
import org.bukkit.entity.Interaction;
import org.bukkit.event.HandlerList;

/** The biscuit one hits at the pond of a {@link CablePond}. */
final class TownClickerChecks {

    /** From the middle of the pond to the biscuit. */
    private static final double[] BISCUIT = {4.5, 2, 8};

    private static final double NEAR = 2;

    private final SpaceServerTest server;
    private final CablePond pond;

    TownClickerChecks(SpaceServerTest server, CablePond pond) {
        this.server = server;
        this.pond = pond;
    }

    void run(PaperFoliaTaskScheduler scheduler) throws Exception {
        AtomicBoolean isOn = new AtomicBoolean(true);
        QuackClicker clicker = new QuackClicker(
                this.server,
                scheduler,
                this.server.texts(),
                new TownFixtures(scheduler),
                new NpcViewers(player -> false, player -> false, player -> false),
                isOn::get);
        this.server.getServer().getPluginManager().registerEvents(clicker, this.server);
        try (TestPlayer guest = TestPlayer.joined(this.server, "Klicker")) {
            this.server.onServer(() -> {
                clicker.start();
                clicker.putInto(this.pond.town());
                return null;
            });
            BaseChecks.patiently(() -> targets() == 1, "no biscuit");
            hit(guest);
            // It is looked after every five seconds
            Thread.sleep(6000);
            isTrue(targets() == 1, targets() + " biscuits");
            isOn.set(false);
            BaseChecks.patiently(() -> targets() == 0, "the biscuit stays");
        } finally {
            isOn.set(false);
            HandlerList.unregisterAll(clicker);
        }
    }

    private void hit(TestPlayer guest) throws Exception {
        guest.teleport(place().add(-2.5, -0.5, 0));
        Interaction target = this.server.at(
                place(),
                () -> place().getNearbyEntitiesByType(Interaction.class, NEAR)
                        .iterator()
                        .next());
        guest.act(() -> {
            guest.player().getInventory().clear();
            guest.forgetPackets();
            guest.hit(target);
            guest.hit(target);
            return true;
        });
        BaseChecks.patiently(() -> guest.act(guest::actionBar).contains("2 Teichkekse"), "nobody counts");
        isTrue(guest.act(() -> guest.player().getInventory().isEmpty()), "there is something in the inventory");
    }

    private Location place() {
        return this.pond.middle().clone().add(BISCUIT[0], BISCUIT[1], BISCUIT[2]);
    }

    private int targets() throws Exception {
        return this.server.at(
                place(),
                () -> place().getNearbyEntitiesByType(Interaction.class, NEAR).size());
    }
}
