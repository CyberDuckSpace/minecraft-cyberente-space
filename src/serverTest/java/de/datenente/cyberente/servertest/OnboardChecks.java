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

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.menu.MenuArea;
import de.datenente.cyberente.space.compass.Needle;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The menu, the needle and the horns of the vehicles as far as they need no driver. */
final class OnboardChecks {

    private static final NamespacedKey HORN = new NamespacedKey("cyberente", "car_horn");

    private final SpaceServerTest server;

    OnboardChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static CyberEnteCore core() {
        return JavaPlugin.getPlugin(CyberEnteCore.class);
    }

    void run() {
        this.server.check("vehicles and destinations have their area in /settings", OnboardChecks::hasAreas);
        this.server.check("a picture in the bar can be a needle", this::hasNeedle);
        this.server.check("vehicles as items keep model, colour and horn", this::isCreated);
    }

    private static void hasAreas() {
        List<String> ids =
                core().getMenuAreas().all().stream().map(MenuArea::id).toList();
        isTrue(ids.containsAll(List.of("vehicles", "travel")), "only " + ids);
    }

    private void hasNeedle() throws Exception {
        World world =
                this.server.onServer(() -> this.server.getServer().getWorlds().getFirst());
        Location target = new Location(world, 1000, 0, -2000);
        // What Java drivers get
        ItemStack picture = ItemStack.of(Material.PAPER);
        Needle.point(picture, target);
        ItemStack read = ItemStack.deserializeBytes(picture.serializeAsBytes());
        LodestoneTracker tracker = read.getData(DataComponentTypes.LODESTONE_TRACKER);
        isTrue(tracker != null && target.equals(tracker.location()) && !tracker.tracked(), "it points to " + tracker);
    }

    private void isCreated() throws Exception {
        this.server.space("enable vehicle");
        this.server.space("enable cars");
        eventually(() -> vehicle(Map.of()).isPresent(), "still off");
        ItemStack bus = vehicle(Map.of("model", "van", "color", "blue", "horn", "door_chime"))
                .orElseThrow();
        String horn = bus.getPersistentDataContainer().get(HORN, PersistentDataType.STRING);
        isTrue("door_chime".equals(horn), "the horn is " + horn);
    }

    private static Optional<ItemStack> vehicle(Map<String, String> choices) {
        return core().getExtraItems().create("vehicle", choices);
    }
}
