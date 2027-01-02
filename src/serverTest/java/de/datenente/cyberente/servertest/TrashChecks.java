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

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.trash.TrashCan;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The trash cans in the stations. */
final class TrashChecks {

    private static final NamespacedKey IN_LOBBY = new NamespacedKey("cyberente", "lobby_trash_can");

    /** See StationBench: where there is room for it, from the middle of the moon station. */
    private static final List<int[]> MOON = List.of(new int[] {29, 7}, new int[] {33, 7}, new int[] {31, 7});

    private static final int WINDOW = 54;

    private final SpaceServerTest server;

    TrashChecks(SpaceServerTest server) {
        this.server = server;
    }

    void run(String moon, String lobby) {
        this.server.check("a finished station and the space station get one trash can", () -> {
            isTrue(cans(moon).isEmpty(), "there is one already");
            this.server.space("enable " + Feature.TRASH_CANS.word());
            eventually(() -> cans(moon).size() == 1, "none in the station");
            World station = SpaceServerTest.world(lobby);
            eventually(
                    () -> this.server.onServer(() -> Boolean.TRUE.equals(
                            station.getPersistentDataContainer().get(IN_LOBBY, PersistentDataType.BOOLEAN))),
                    "none in the space station");
            this.server.space("disable " + Feature.TRASH_CANS.word());
            this.server.space("enable " + Feature.TRASH_CANS.word());
            Thread.sleep(1000);
            isTrue(cans(moon).size() == 1, "another one");
        });
        this.server.check("a big trash can from before becomes a small one", () -> {
            Block can = cans(moon).getFirst();
            this.server.at(can.getLocation(), () -> {
                can.setType(Material.CAULDRON, false);
                isTrue(TrashCan.isCan(can), "it is none any more");
                return new ChunkLoadEvent(can.getChunk(), false).callEvent();
            });
            eventually(
                    () -> this.server.at(can.getLocation(), () -> can.getType() == Material.FLOWER_POT),
                    "it stays big");
            isTrue(cans(moon).size() == 1, "it has lost its mark");
        });
        this.server.check("a click on a trash can opens it, whatever is in the hand", () -> {
            Block can = cans(moon).getFirst();
            try (TestPlayer guest = TestPlayer.joined(this.server, "Putzfrau")) {
                guest.teleport(can.getLocation().add(0.5, 0, -1));
                eventually(
                        () -> SpaceServerTest.labels(this.server, can.getLocation(), "M\u00FClleimer") == 1, "no text");
                guest.act(() -> {
                    guest.player().getInventory().setItemInMainHand(ItemStack.of(Material.WATER_BUCKET));
                    guest.rightClick(can);
                    return true;
                });
                eventually(() -> guest.act(() -> guest.window().getSize() == WINDOW), "no window");
                String title = guest.act(() -> PlainTextComponentSerializer.plainText()
                        .serialize(guest.player().getOpenInventory().title()));
                isTrue(guest.act(() -> can.getType() == Material.FLOWER_POT), "another block");
                isTrue(!title.isBlank(), "a window without a title");
                this.server.space("disable " + Feature.TRASH_CANS.word());
                eventually(
                        () -> SpaceServerTest.labels(this.server, can.getLocation(), "M\u00FClleimer") == 0,
                        "the text stays");
            }
        });
    }

    private List<Block> cans(String moon) throws Exception {
        World world = SpaceServerTest.world(moon);
        int[] station = this.server.onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
        Location first = new Location(world, station[0] + MOON.getFirst()[0], station[1] + 1, station[2] + 7);
        return this.server.at(
                first,
                () -> MOON.stream()
                        .map(place -> world.getBlockAt(station[0] + place[0], station[1] + 1, station[2] + place[1]))
                        .filter(TrashCan::isCan)
                        .toList());
    }
}
