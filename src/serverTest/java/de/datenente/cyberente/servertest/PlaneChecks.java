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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** The planes as far as they need no pilot. */
final class PlaneChecks {

    private static final String SPORT = "plane_sport";
    private static final List<String> PLANES = List.of(SPORT, "plane_travel", "plane_cargo", "plane_combat");

    private final SpaceServerTest server;

    PlaneChecks(SpaceServerTest server) {
        this.server = server;
    }

    private static Optional<ItemStack> item(String plane, Map<String, String> choices) {
        return JavaPlugin.getPlugin(CyberEnteCore.class).getExtraItems().create(plane, choices);
    }

    private static boolean isThere(String plane) {
        return item(plane, Map.of()).isPresent();
    }

    private static List<String> looks(ItemStack item) {
        return item.getItemMeta().getCustomModelDataComponent().getStrings();
    }

    void run() {
        this.server.check("planes are off until an admin switches them on", this::isOff);
        this.server.check("planes are given in their colours and crafted", this::isOn);
        this.server.check("planes are switched off again, the ships stay", this::isOffAgain);
    }

    private void isOff() throws Exception {
        this.server.space("enable vehicle");
        this.server.space("enable ships");
        eventually(() -> isThere("ship_scout"), "no ships");
        isTrue(PLANES.stream().noneMatch(PlaneChecks::isThere), "there are planes already");
    }

    private void isOn() throws Exception {
        this.server.space("enable planes");
        eventually(() -> PLANES.stream().allMatch(PlaneChecks::isThere), "still off");
        for (String plane : PLANES) {
            List<String> looks = looks(item(plane, Map.of("color", "pink")).orElseThrow());
            isTrue(looks.equals(List.of("cyberente:" + plane + "_pink")), plane + " looks like " + looks);
        }
        List<String> crafted = looks(craftSport());
        isTrue(crafted.equals(List.of("cyberente:plane_sport_yellow")), "crafted " + crafted);
    }

    private void isOffAgain() throws Exception {
        this.server.space("disable planes");
        eventually(() -> PLANES.stream().noneMatch(PlaneChecks::isThere), "still on");
        isTrue(isThere("ship_scout"), "the ships are gone");
    }

    private ItemStack craftSport() throws Exception {
        ItemStack[] grid = new ItemStack[9];
        grid[1] = ItemStack.of(Material.GLASS);
        grid[3] = ItemStack.of(Material.PHANTOM_MEMBRANE);
        grid[4] = ItemStack.of(Material.IRON_BLOCK);
        grid[5] = ItemStack.of(Material.PHANTOM_MEMBRANE);
        grid[7] = ItemStack.of(Material.BLAST_FURNACE);
        return this.server.onServer(() -> this.server
                .getServer()
                .craftItem(grid, this.server.getServer().getWorlds().getFirst()));
    }
}
